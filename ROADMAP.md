# Lethe Mod — Development Roadmap & Guide

## ✅ Completed (Phase 1)
| File | Purpose |
|---|---|
| `src/main/kotlin/com/dzero/lethe/Lethe.kt` | Mod initializer with `MOD_ID = "lethe"` |
| `src/main/kotlin/com/dzero/lethe/item/ModItems.kt` | Item registry (minimal, ready for expansion) |
| `src/main/kotlin/com/dzero/lethe/spell/NodePhase.kt` | 5-phase DAG structure (TRIGGER → CONDITION → EFFECT → TARGET → TERMINATION) |
| `src/main/kotlin/com/dzero/lethe/spell/Spell.kt` | Spell data class with node graph, serializable via Codec |
| `src/main/kotlin/com/dzero/lethe/spell/NodeType.kt` | Node type registry with all spell building blocks |
| `src/main/kotlin/com/dzero/lethe/spell/SpellRuntime.kt` | Core execution engine (traverses DAG, applies nodes) |

## 🚧 In Progress
- [ ] **SpellFocus item** — holds a spell and triggers execution on right-click/attack
- [ ] **Data component** — stores spell in item via `DataComponentType`
- [ ] **Trigger bindings** — `AttackEntityCallback` etc. to activate spells
- [ ] **UI** — Scratch-style visual editor (Phase 3)
- [ ] **Language system** — word discovery, scroll generation
- [ ] **Mana system** — multiple resource types with attachments

---

## How to Build & Run
```bash
# Compile
./gradlew build

# Run data generation (when ready)
./gradlew runDatagen

# Launch client
./gradlew runClient
```

---

## Step-by-Step Implementation Guide

### Step A: SpellFocus Item (1–2 hours)
**File:** `src/main/kotlin/com/dzero/lethe/item/SpellFocusItem.kt`
```kotlin
class SpellFocusItem(settings: Item.Properties) : Item(settings) {
  override fun useOn(context: UseOnContext): InteractionResult {
    val player = context.player ?: return InteractionResult.PASS
    val level = context.level
    val hand = context.hand
    return activate(player, level, hand)
  }

  override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResult {
    return activate(player, level, hand)
  }

  private fun activate(player: Player, level: Level, hand: InteractionHand): InteractionResult {
    val stack = player.getItemInHand(hand)
    // Look up spell from data component
    val spell = stack.get(SpellDataComponents.SPELL_COMPONENT)?.spell
    spell?.let { execute(it, player, level) }
    return InteractionResult.SUCCESS
  }
}
```
Register in `ModItems.kt`:
```kotlin
val SPELL_FOCUS = registerItem("spell_focus") { SpellFocusItem(it) }
```

### Step B: Data Component (1–2 hours)
**File:** `src/main/kotlin/com/dzero/lethe/item/SpellDataComponents.kt`
```kotlin
object SpellDataComponents {
  val SPELL_COMPONENT: DataComponentType<SpellComponent>
    get() = DataComponents.registerSimple(
      "lethe:spell",
      SpellComponent.CODEC
    )
}

data class SpellComponent(val spell: Spell) {
  companion object {
    val CODEC: Codec<SpellComponent> = Codec.record(
      { SpellComponent(Spell.CODEC.fieldOf("spell").forGetter { it.spell }) },
      { it.spell }
    )
  }
}
```
Use in `SpellFocusItem` to read/write spells via `stack.set(SpellDataComponents.SPELL_COMPONENT, SpellComponent(spell))`.

### Step C: Trigger Hooks (2–4 hours)
**File:** `src/main/kotlin/com/dzero/lethe/event/SpellEvents.kt`
```kotlin
object SpellEvents {
  fun register() {
    // Melee attack trigger
    LivingAttackCallback.EVENT.register { source, attacker, _ ->
      attacker as? Player ?: return@register
      val level = source.level()
      val stack = attacker.getItemBySlot(EquipmentSlot.MAINHAND)
      stack.get(SpellDataComponents.SPELL_COMPONENT)?.let { comp ->
        SpellRuntime.execute(comp.spell, attacker, level)
      }
    }

    // Item use trigger (right-click)
    UseItemCallback.EVENT.register { player, level, hand ->
      val stack = player.getItemInHand(hand)
      stack.get(SpellDataComponents.SPELL_COMPONENT)?.let { comp ->
        SpellRuntime.execute(comp.spell, player, level)
        return@register InteractionResult.SUCCESS
      }
      InteractionResult.PASS
    }
  }
}
```
Register in `Lethe.onInitialize()`:
```kotlin
override fun onInitialize() {
  SpellEvents.register()
}
```

### Step D: Mana System (2–4 hours)
**File:** `src/main/kotlin/com/dzero/lethe/mana/ManaSystem.kt`
```kotlin
object ManaTypes {
  val ARCANE = ManaType("arcane")
  val VITAL = ManaType("vital")
}

class ManaAttachment(private val type: ManaType) {
  fun get(player: LivingEntity): Int { ... }
  fun set(player: LivingEntity, value: Int) { ... }
}
```
Attach to players/items as needed. Modify spell cost to consume specific mana types.

### Step E: Spell Editor UI (4–8 hours)
Build a custom `Screen` with a grid of node blocks. Drag-and-drop to connect nodes, validate graph structure, then save as a `Spell` JSON via `Spell.CODEC`.

---

## Immediate Next Action
Tell me which step to start with (A, B, C, D, or E) and I'll create the file immediately.