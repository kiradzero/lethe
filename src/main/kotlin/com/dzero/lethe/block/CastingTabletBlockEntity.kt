package com.dzero.lethe.block

import com.dzero.lethe.block.altar.AltarTier
import com.dzero.lethe.block.altar.TabletCastSource
import com.dzero.lethe.item.ModDataComponents
import com.dzero.lethe.spell.compiler.CompiledSigil
import com.dzero.lethe.spell.compiler.SigilCompiler
import com.dzero.lethe.spell.lexicon.Lexicon
import com.dzero.lethe.spell.runtime.SigilRuntime
import com.dzero.lethe.spell.runtime.SpellContext
import com.dzero.lethe.spell.runtime.SpellScheduler
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput
import net.minecraft.world.phys.Vec3

/**
 * A standing production-spell caster (altar-structure §2.7, subtask 4b). Slots one inscribed focus,
 * is tuned to a [channel], and — while it has a redstone signal > 0 — auto-fires the inscribed spell on
 * an interval, drawing mana from the governing altar core's shared subsystem reserve via
 * [TabletCastSource]. No HP, no blood: an unaffordable charge stalls (the spell just doesn't fire that
 * interval) rather than killing anything.
 *
 * Casting is server-authoritative like every other path. The per-tick loop here is self-driven and
 * each tablet competes only through the shared reserve's depletion; subtask 4c moves the loop onto the
 * core for a fair shared per-tick budget + a subsystem cache.
 */
class CastingTabletBlockEntity(pos: BlockPos, state: BlockState) :
    BlockEntity(ModBlocks.CASTING_TABLET_BE, pos, state) {

  /** The slotted focus (an item carrying a [ModDataComponents.SIGIL]); empty when nothing is slotted. */
  var slotted: ItemStack = ItemStack.EMPTY
    private set

  /** Frequency channel this tablet casts on; it draws from a same-channel core within that core's
   *  radius. The RMB tuning item (decision 14) is a later subtask; the field exists now (default 0). */
  var channel: Int = 0
    set(value) {
      field = value
      cachedCorePos = null // a retuned tablet must re-resolve its governing core
      cancelParked() // and its in-flight cast terminates — the old core no longer drives it (R2)
      setChanged()
    }

  /** The way the tablet points (set from the placer's look at placement); the aim vector
   *  get_entity_view_direction(self) yields for ray/projectile tablet spells. */
  var facing: Direction = Direction.NORTH
    set(value) {
      field = value
      setChanged()
    }

  // Lazily (re)compiled from the slotted focus's sigil; null = no/invalid spell (don't cast). Cleared
  // whenever the slot changes so a re-slot recompiles.
  private var compiled: CompiledSigil? = null
  private var compiledDirty = true

  // Cached governing core position (transient): resolved by the O(r³) sweep only on a cache miss, then
  // revalidated in O(1) each fire (still loaded, same channel, still in range). Invalidated on retune /
  // re-slot is unnecessary (the core binding is independent of the spell), but a channel change clears
  // it above. See docs/cast-performance.md §L2.
  private var cachedCorePos: BlockPos? = null

  // Cached lexicon gate (transient): firstLocked is re-walked only when the spell recompiles
  // (gateDirty) or the lexicon changed (epoch moved), not every fire. gateLocked = the first locked
  // glyph id, or null when the spell is fully unlocked.
  private var gateDirty = true
  private var gateEpoch = -1
  private var gateLocked: String? = null

  // Reused [TabletCastSource] (transient): the source wraps only stable data (level, the tablet's own
  // center, the view vector) plus the governing core *reference* — its mana caps are read live off the
  // core, so a tier/capacity change needs no rebuild. Rebuilt only when the resolved core object or the
  // facing actually changes (the identity/equality check below catches both — no setter invalidation
  // needed). See docs/cast-performance.md §L3.
  private var castSource: TabletCastSource? = null
  private var castSourceCore: AltarCoreBlockEntity? = null
  private var castSourceFacing: Direction? = null

  // Reused run context (transient): built once with the slotted spell's bindings/loopLocal, then reset
  // per fire instead of allocating a fresh SpellContext (+ its maps/meter) each interval. Rebuilt when
  // the source object or the compiled spell changes. See docs/cast-performance.md §L3.
  private var runCtx: SpellContext? = null
  private var runCtxSpell: CompiledSigil? = null

  /** Inserts [stack] (a copy of one focus) and invalidates the compiled cache. */
  fun setSlotted(stack: ItemStack) {
    slotted = stack
    compiledDirty = true
    gateDirty = true
    setChanged()
  }

  /** Removes and returns the slotted focus, leaving the tablet empty. */
  fun takeSlotted(): ItemStack {
    val out = slotted
    slotted = ItemStack.EMPTY
    compiled = null
    compiledDirty = true
    gateDirty = true
    cancelParked() // a removed focus terminates the in-flight cast (R2)
    setChanged()
    return out
  }

  /** (Re)compiles from the slotted focus on demand; caches success/failure so a bad spell doesn't
   *  recompile every interval. */
  private fun compiledSpell(): CompiledSigil? {
    if (compiledDirty) {
      compiledDirty = false
      val root = slotted.get(ModDataComponents.SIGIL)?.root
      compiled =
          if (root == null) null
          else (SigilCompiler.compile(root) as? SigilCompiler.Result.Ok)?.sigil
    }
    return compiled
  }

  // Transient (not persisted) record of the last cast attempt, surfaced by `/lethe altar` for debug.
  var lastOutcome: String = "idle"
    private set

  /**
   * **Stages** this tablet's THIS-TICK cast for [core]'s per-tick overdraw budget (subtask 4c / A3): runs
   * the redstone + governing-core-dedup + lexicon gates, then stages either its due parked segment or a
   * fresh cast — **planned, not committed**. Returns null when the tablet shouldn't cast this tick (no
   * signal, not my governing core, locked/absent spell, or a parked segment that isn't due yet). The core
   * sums every member's [SigilRuntime.StagedCast.throughput], decides the budget, then [commit]s the
   * survivors or [discard]s them on halt. Only the GOVERNING core may stage it, so overlapping same-channel
   * cores don't double-cast it.
   */
  fun stageFor(
      core: AltarCoreBlockEntity,
      level: ServerLevel,
      pos: BlockPos,
  ): SigilRuntime.StagedCast? {
    if (!level.hasNeighborSignal(pos)) {
      lastOutcome = "idle (no redstone)"
      return null
    }
    if (governingCore(level, pos)?.blockPos != core.blockPos) return null // not my core → my own stages me
    val spell = compiledSpell() ?: run { lastOutcome = "no/invalid spell"; return null }
    // The lexicon may have changed since inscribing — re-gate, but only re-walk the spell tree when the
    // spell recompiled or the lexicon actually moved (epoch); otherwise reuse the cached result.
    val lexicon = Lexicon.of(level.server)
    if (gateDirty || gateEpoch != lexicon.epoch) {
      gateLocked = slotted.get(ModDataComponents.SIGIL)?.root?.let { lexicon.firstLocked(it) }
      gateEpoch = lexicon.epoch
      gateDirty = false
    }
    if (gateLocked != null) {
      lastOutcome = "glyph locked"
      return null
    }
    val src = castSourceFor(level, pos, core)
    // Reuse the run context across fires. A context whose source + spell are unchanged is reset and
    // recast; but if its previous (time-spread) cast is still parked, stage its DUE segment instead so its
    // μ enters the budget (a not-yet-due one is still in its gap → don't cast this tick). A changed
    // source/spell builds a fresh context (the old one, if still parked, is dropped by newRunContext).
    val reusable = runCtx?.takeIf { it.source === src && runCtxSpell === spell }
    if (reusable != null && SpellScheduler.hasPending(reusable)) {
      val staged = SpellScheduler.takeDueStaged(reusable)
      if (staged == null) lastOutcome = "casting (draining)"
      return staged
    }
    val rc = reusable?.also { it.resetForReuse() } ?: newRunContext(src, spell)
    return SigilRuntime.stageFresh(spell, rc)
  }

  /** Records the readout after the core committed this tablet's staged cast (A3). */
  fun afterCommit(spent: Double, producedTargets: Boolean) {
    lastOutcome =
        if (!producedTargets && spent < 1e-6) "STALLED — reserve dry / no targets"
        else "cast %.1f μ".format(spent)
  }

  /** Records the readout when the subsystem halted on overdraw and this tablet was the heaviest (A3). */
  fun afterHalt() {
    lastOutcome = "HALTED (subsystem overdraw)"
  }

  // ── Overdraw penalty level (A3) ──────────────────────────────────────────────
  // A graded near-halt marker (0..overdrawMaxLevel) the core raises on the heaviest tablet when the
  // subsystem runs over rated throughput, and on a halt's culprit. Transient + debug-only for now (shown
  // in /lethe altar); a VFX / AoE consequence keyed off this lands later. Decays toward 0 when calm.
  var overdrawLevel: Int = 0
    private set

  /** Raise the level toward [proximity] (0..1 closeness to halt) × [maxLevel]; never below the current. */
  fun raiseOverdraw(proximity: Double, maxLevel: Int) {
    val target = Math.round(proximity * maxLevel).toInt().coerceIn(0, maxLevel)
    if (target > overdrawLevel) overdrawLevel = target
  }

  /** Decay the level by one each calm tick. */
  fun decayOverdraw() {
    if (overdrawLevel > 0) overdrawLevel--
  }

  /** A fresh run context carrying the spell's gambit bindings, cached for reuse across fires. */
  private fun newRunContext(src: TabletCastSource, spell: CompiledSigil): SpellContext {
    // Replacing the run context (source/spell changed): drop any parked segment of the old one. Its core
    // won't drive it any more, and core-driven segments don't auto-resume (R2), so it would freeze.
    runCtx?.let { SpellScheduler.cancel(it) }
    return SpellContext(src, bindings = spell.bindings, loopLocal = spell.loopLocal).also {
      runCtx = it
      runCtxSpell = spell
    }
  }

  /** Terminates this tablet's in-flight time-spread cast (if any) by dropping its parked continuation —
   *  for when the tablet stops being driven (focus removed, retuned, broken, or its core disabled).
   *  Core-driven segments don't auto-resume, so without this they would freeze in the scheduler (R2). */
  fun cancelParked() {
    runCtx?.let { SpellScheduler.cancel(it) }
  }

  override fun setRemoved() {
    cancelParked()
    super.setRemoved()
  }

  /** The reusable [TabletCastSource] for [core], rebuilt only when the core reference or facing changes
   *  (caps are read live off the core, so capacity/tier shifts need no rebuild). */
  private fun castSourceFor(
      level: ServerLevel,
      pos: BlockPos,
      core: AltarCoreBlockEntity,
  ): TabletCastSource {
    castSource?.let { if (castSourceCore === core && castSourceFacing == facing) return it }
    return TabletCastSource(level, Vec3.atCenterOf(pos), facing, core).also {
      castSource = it
      castSourceCore = core
      castSourceFacing = facing
    }
  }

  /** The same-channel [AltarCoreBlockEntity] governing this tablet, or null. A cached binding is
   *  revalidated in O(1) (still loaded, same channel, still in range); only a miss runs the O(r³)
   *  sweep. Stays bound to its current core while valid rather than greedily switching to a newly-placed
   *  nearer one — the registration model in 4c (§L4) replaces the sweep outright. */
  private fun governingCore(level: Level, pos: BlockPos): AltarCoreBlockEntity? {
    cachedCorePos?.let { cp ->
      val be = level.getBlockEntity(cp) as? AltarCoreBlockEntity
      if (be != null && coreGoverns(be, cp, pos)) return be
      cachedCorePos = null // stale: removed, retuned, or out of range
    }
    return resolveGoverningCore(level, pos)?.also { cachedCorePos = it.blockPos }
  }

  /** Whether [core] at [corePos] still governs a tablet at [pos]: same channel and within its reach. */
  private fun coreGoverns(core: AltarCoreBlockEntity, corePos: BlockPos, pos: BlockPos): Boolean {
    if (core.channel != channel) return false
    val coreR = AltarTier.of(core.tier).radius
    return corePos.distSqr(pos) <= (coreR * coreR).toDouble()
  }

  /** The nearest same-channel core whose tier radius covers this tablet — the O(r³) cache-miss path. */
  private fun resolveGoverningCore(level: Level, pos: BlockPos): AltarCoreBlockEntity? {
    val r = AltarTier.maxRadius
    var best: AltarCoreBlockEntity? = null
    var bestDistSq = Int.MAX_VALUE
    for (dx in -r..r) for (dy in -r..r) for (dz in -r..r) {
      val d2 = dx * dx + dy * dy + dz * dz
      if (d2 >= bestDistSq) continue
      val be = level.getBlockEntity(pos.offset(dx, dy, dz)) as? AltarCoreBlockEntity ?: continue
      if (be.channel != channel) continue
      val coreR = AltarTier.of(be.tier).radius
      if (d2 > coreR * coreR) continue // tablet must lie within THIS core's reach
      best = be
      bestDistSq = d2
    }
    return best
  }

  /** A snapshot of why the tablet is (not) casting — surfaced by `/lethe altar` for in-world debug. */
  data class Diag(
      val hasSpell: Boolean,
      val channel: Int,
      val facing: Direction,
      val powered: Boolean,
      val coreFound: Boolean,
      val reserveCurrent: Double,
      val reserveMax: Double,
      val reserveRate: Double,
      val overdrawLevel: Int,
      val lastOutcome: String,
  )

  fun diagnostics(level: ServerLevel): Diag {
    val core = governingCore(level, blockPos)
    val now = level.server.tickCount
    return Diag(
        hasSpell = compiledSpell() != null,
        channel = channel,
        facing = facing,
        powered = level.hasNeighborSignal(blockPos),
        coreFound = core != null,
        reserveCurrent = core?.currentReserve(now) ?: 0.0,
        reserveMax = core?.reserveCaps()?.first ?: 0.0,
        reserveRate = core?.reserveCaps()?.second ?: 0.0,
        overdrawLevel = overdrawLevel,
        lastOutcome = lastOutcome,
    )
  }

  override fun saveAdditional(output: ValueOutput) {
    super.saveAdditional(output)
    output.putInt("channel", channel)
    output.putInt("facing", facing.get3DDataValue())
    if (!slotted.isEmpty) output.store("slotted", ItemStack.CODEC, slotted)
  }

  override fun loadAdditional(input: ValueInput) {
    super.loadAdditional(input)
    channel = input.getIntOr("channel", 0)
    facing = Direction.from3DDataValue(input.getIntOr("facing", Direction.NORTH.get3DDataValue()))
    slotted = input.read("slotted", ItemStack.CODEC).orElse(ItemStack.EMPTY)
    compiledDirty = true
    gateDirty = true
  }
}
