package com.dzero.lethe.block

import com.dzero.lethe.item.ModDataComponents
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityTicker
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.storage.loot.LootParams
import net.minecraft.world.level.storage.loot.parameters.LootContextParams
import net.minecraft.world.phys.BlockHitResult

/**
 * The casting tablet block (subtask 4b). Carries a [CastingTabletBlockEntity]; implements [EntityBlock]
 * directly (not BaseEntityBlock) like [AltarCoreBlock] so it renders as a normal model. RMB with an
 * inscribed focus slots it; RMB empty-handed retrieves it; the slotted focus is dropped on break.
 */
class CastingTabletBlock(properties: BlockBehaviour.Properties) : Block(properties), EntityBlock {

  override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity =
      CastingTabletBlockEntity(pos, state)

  // Aim the tablet where the placer was looking, so get_entity_view_direction(self) points that way.
  // Visually it stays a cube (facing lives on the BE, not a blockstate property) — only spells read it.
  override fun setPlacedBy(
      level: Level,
      pos: BlockPos,
      state: BlockState,
      placer: net.minecraft.world.entity.LivingEntity?,
      stack: ItemStack,
  ) {
    super.setPlacedBy(level, pos, state, placer, stack)
    val look = placer?.lookAngle ?: return
    val dir =
        Direction.getNearest(
            (look.x * 4096).toInt(), (look.y * 4096).toInt(), (look.z * 4096).toInt(), Direction.NORTH)
            ?: Direction.NORTH
    (level.getBlockEntity(pos) as? CastingTabletBlockEntity)?.facing = dir
  }

  @Suppress("UNCHECKED_CAST")
  override fun <T : BlockEntity> getTicker(
      level: Level,
      state: BlockState,
      type: BlockEntityType<T>,
  ): BlockEntityTicker<T>? {
    if (level.isClientSide) return null // server-authoritative casting only
    if (type != ModBlocks.CASTING_TABLET_BE) return null
    return BlockEntityTicker<CastingTabletBlockEntity> { l, p, _, be ->
      if (l is net.minecraft.server.level.ServerLevel) be.serverTick(l, p)
    } as BlockEntityTicker<T>
  }

  // RMB holding an item: slot an inscribed focus into an empty tablet. Anything else falls through.
  override fun useItemOn(
      stack: ItemStack,
      state: BlockState,
      level: Level,
      pos: BlockPos,
      player: Player,
      hand: InteractionHand,
      hit: BlockHitResult,
  ): InteractionResult {
    if (stack.get(ModDataComponents.SIGIL) == null) return InteractionResult.TRY_WITH_EMPTY_HAND
    val be = level.getBlockEntity(pos) as? CastingTabletBlockEntity ?: return InteractionResult.PASS
    if (!be.slotted.isEmpty) return InteractionResult.PASS
    if (level.isClientSide) return InteractionResult.SUCCESS
    be.setSlotted(stack.copyWithCount(1))
    if (!player.hasInfiniteMaterials()) stack.shrink(1)
    return InteractionResult.SUCCESS
  }

  // RMB empty-handed: retrieve the slotted focus.
  override fun useWithoutItem(
      state: BlockState,
      level: Level,
      pos: BlockPos,
      player: Player,
      hit: BlockHitResult,
  ): InteractionResult {
    val be = level.getBlockEntity(pos) as? CastingTabletBlockEntity ?: return InteractionResult.PASS
    if (be.slotted.isEmpty) return InteractionResult.PASS
    if (level.isClientSide) return InteractionResult.SUCCESS
    val taken = be.takeSlotted()
    if (!player.addItem(taken)) player.drop(taken, false)
    return InteractionResult.SUCCESS
  }

  // Drop the slotted focus with the block (read from the loot context's still-live BE).
  override fun getDrops(state: BlockState, params: LootParams.Builder): List<ItemStack> {
    val drops = super.getDrops(state, params).toMutableList()
    val be = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) as? CastingTabletBlockEntity
    be?.slotted?.takeIf { !it.isEmpty }?.let { drops.add(it.copy()) }
    return drops
  }
}
