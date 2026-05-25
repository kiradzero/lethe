# 08. Spell data binding — мост UI ↔ Spell ↔ persistence

> **Тут собираем мост:** дерево `SpellBlockComponent`'ов на canvas ↔ data-class [`Spell`](../../src/main/kotlin/com/dzero/lethe/spell/Spell.kt) ↔ JSON / NBT / DataComponent. Цель: сериализовать UI в `Spell`, десериализовать обратно, прикрепить к ItemStack как DataComponent, синхронизировать с сервером.

## Оглавление

1. [Что у нас на проекте уже есть](#1-что-у-нас-на-проекте-уже-есть)
2. [Архитектура моста](#2-архитектура-моста)
3. [Сериализация: UI → Spell](#3-сериализация-ui--spell)
4. [Десериализация: Spell → UI](#4-десериализация-spell--ui)
5. [JSON через `Spell.CODEC`](#5-json-через-spellcodec)
6. [Persistence option A: DataComponent на ItemStack](#6-persistence-option-a-datacomponent)
7. [Persistence option B: world save / per-player](#7-persistence-option-b-world-save)
8. [Network sync](#8-network-sync)
9. [Двусторонний flow редактора](#9-двусторонний-flow-редактора)
10. [Пример: как выглядит сериализованный Spell в JSON](#10-пример-сериализованного-spell-в-json)

---

## 1. Что у нас на проекте уже есть

[`Spell.kt`](../../src/main/kotlin/com/dzero/lethe/spell/Spell.kt):

```kotlin
data class SpellNode(
    val id: String,                            // уникален в пределах spell
    val type: String,                          // "lethe:attack", "lethe:fire_damage", ...
    val params: Map<String, Int> = emptyMap(),
    val inputs: List<String> = emptyList(),    // id'ы upstream-нод
)

data class Spell(
    val name: String,
    val nodes: List<SpellNode>,
) {
    companion object {
        val NODE_CODEC: Codec<SpellNode>
        val CODEC: Codec<Spell>
    }
}
```

[`NodeType.kt`](../../src/main/kotlin/com/dzero/lethe/spell/NodeType.kt):

```kotlin
class NodeType(val phase: NodePhase, val id: String, val description: String = "")

object ModNodeTypes {
    fun getById(id: String): NodeType?
    fun getByPhase(phase: NodePhase): List<NodeType>
}
```

`Spell.CODEC` уже готов — это `Codec<Spell>` от Mojang DFU. Он умеет:
- сериализовать `Spell` в любой формат через `JsonOps.INSTANCE`, `NbtOps.INSTANCE`, etc.
- десериализовать обратно
- работать в `DataComponentType` (vanilla 1.20.5+ pattern)

**Что ещё нужно сделать:** написать функции `serializeFromCanvas(canvas) → Spell` и `deserializeToCanvas(spell, canvas)`.

---

## 2. Архитектура моста

```
       ┌──────────────────────────────────────────┐
       │            UI (canvas FlowLayout)         │
       │                                          │
       │   ┌─SpellBlockComponent─┐                │
       │   │ nodeType=ATTACK      │                │
       │   │ blockUuid=abc-123    │                │
       │   │ params={amount:5}    │                │
       │   │ attachedBelow ───────┼─┐              │
       │   └──────────────────────┘ │              │
       │                            ▼              │
       │   ┌─SpellBlockComponent─┐                │
       │   │ nodeType=FIRE_DAMAGE │                │
       │   │ blockUuid=def-456    │                │
       │   │ ...                  │                │
       │   └──────────────────────┘                │
       └──────────────────────────────────────────┘
                          ↕  serialize/deserialize
       ┌──────────────────────────────────────────┐
       │            Spell (data class)             │
       │                                          │
       │   nodes = [                               │
       │     SpellNode(id="abc-123",               │
       │               type="lethe:attack",        │
       │               params={"amount":5}),       │
       │     SpellNode(id="def-456",               │
       │               type="lethe:fire_damage",   │
       │               inputs=["abc-123"]),        │
       │   ]                                       │
       └──────────────────────────────────────────┘
                          ↕  Spell.CODEC
       ┌──────────────────────────────────────────┐
       │   JSON / NBT / DataComponent на ItemStack │
       └──────────────────────────────────────────┘
```

**Ключевой инвариант:** `SpellBlockComponent.blockUuid` — стабильный идентификатор. Он попадает в `SpellNode.id`. При десериализации обратно в UI — UUID восстанавливается из ноды, чтобы сохранить ссылочную целостность (`inputs=["abc-123"]` должны указывать на восстановленный блок с тем же id).

---

## 3. Сериализация: UI → Spell

### 3.1. Простая модель «цепочка вниз»

Каждый блок имеет `attachedAbove` и `attachedBelow` (см. [07. Drag and drop §7](07-drag-and-drop.md#7-реализация-spellblockcomponent)). Цепочка читается сверху вниз. Связь «ниже-выше» = `inputs` ребёнка содержит id родителя.

```kotlin
package com.dzero.lethe.client.gui

import com.dzero.lethe.spell.Spell
import com.dzero.lethe.spell.SpellNode
import io.wispforest.owo.ui.container.FlowLayout

object SpellSerializer {

    fun fromCanvas(canvas: FlowLayout, name: String): Spell {
        val allBlocks = canvas.descendantsOfType<SpellBlockComponent>()

        val nodes = allBlocks.map { block ->
            val parentId = block.attachedAbove?.blockUuid?.toString()
            SpellNode(
                id = block.blockUuid.toString(),
                type = block.nodeType.id,
                params = block.params.toMap(),
                inputs = listOfNotNull(parentId),
            )
        }

        return Spell(name = name, nodes = nodes)
    }
}
```

`block.params` — здесь предполагается, что в `SpellBlockComponent` хранится `val params: MutableMap<String, Int>`, обновляемый из inspector'а (см. [09. Walkthrough](09-spell-editor-walkthrough.md)).

### 3.2. Если canvas позволяет несколько корней

Когда у тебя несколько независимых TRIGGER-блоков → отдельные деревья. Алгоритм тот же — `inputs` пуст у TRIGGER (нет `attachedAbove`).

### 3.3. Если поддерживаются «inline-аргументы» (несколько inputs у одной ноды)

Расширение: храни в блоке список «slot-привязок», где slot[i] — другой `SpellBlockComponent`.

```kotlin
class SpellBlockComponent(...) : DraggableContainer<FlowLayout>(...) {
    val inputSlots: MutableList<SpellBlockComponent?> = mutableListOf()
    // ...
}

// в сериализации:
inputs = block.inputSlots.mapNotNull { it?.blockUuid?.toString() }
```

---

## 4. Десериализация: Spell → UI

Обратная задача: дано `Spell` → надо построить дерево `SpellBlockComponent`'ов на canvas.

### 4.1. Базовый алгоритм

```kotlin
object SpellDeserializer {

    fun toCanvas(spell: Spell, canvas: FlowLayout, screen: SpellEditorScreen) {
        canvas.clearChildren()

        // Map: id → новосозданный block
        val blocks = mutableMapOf<String, SpellBlockComponent>()

        // 1. Создать все блоки
        spell.nodes.forEach { node ->
            val nt = ModNodeTypes.getById(node.type)
                ?: error("Unknown node type: ${node.type}")
            val block = SpellBlockComponent(
                nodeType = nt,
                canvas = canvas,
                onSnap = screen::onSpellBlockSnapped,
            ).also {
                it.blockUuid = UUID.fromString(node.id)
                it.params.putAll(node.params)
            }
            blocks[node.id] = block
            canvas.child(block)
        }

        // 2. Восстановить связи attachedAbove / attachedBelow
        spell.nodes.forEach { node ->
            val block = blocks[node.id]!!
            val parentId = node.inputs.firstOrNull()
            val parent = parentId?.let { blocks[it] }

            if (parent != null) {
                block.attachedAbove = parent
                parent.attachedBelow = block
            }
        }

        // 3. Раскладка: TRIGGER'ы (без inputs) — корни цепочек
        var nextX = 10
        val nextY = 10
        blocks.values.filter { it.attachedAbove == null }.forEach { root ->
            layoutChainFrom(root, nextX, nextY)
            nextX += root.width() + 30
        }
    }

    private fun layoutChainFrom(start: SpellBlockComponent, baseX: Int, baseY: Int) {
        var current: SpellBlockComponent? = start
        var y = baseY
        while (current != null) {
            current.positioning(Positioning.absolute(baseX, y))
            y += current.height() + 2
            current = current.attachedBelow
        }
    }
}
```

### 4.2. Замечания

- `blockUuid` нужно сделать `var` (не `val`) в `SpellBlockComponent` — для восстановления из спелла. Альтернатива — конструктор с опциональным `existingUuid: UUID? = null`.
- `params` — `MutableMap<String, Int>`, чтобы можно было `putAll(node.params)`.
- Если `node.type` неизвестен (например, удалён из мода между версиями) — лучше **скипать** ноду и логировать, чем падать. Вопрос дизайна: либо строгая валидация, либо forward-compatible behavior.

---

## 5. JSON через `Spell.CODEC`

Mojang DFU `Codec<T>` универсален: можно гонять `Spell` через любой `DynamicOps`.

### 5.1. В JSON и обратно

```kotlin
import com.google.gson.JsonElement
import com.mojang.serialization.JsonOps

fun spellToJson(spell: Spell): JsonElement {
    val result = Spell.CODEC.encodeStart(JsonOps.INSTANCE, spell)
    return result.getOrThrow(false) { msg -> RuntimeException("Encode failed: $msg") }
}

fun spellFromJson(json: JsonElement): Spell {
    val result = Spell.CODEC.parse(JsonOps.INSTANCE, json)
    return result.getOrThrow(false) { msg -> RuntimeException("Parse failed: $msg") }
}
```

`getOrThrow(allowPartial, errorFn)` — стандартный helper DFU. В Kotlin удобнее:

```kotlin
val json = Spell.CODEC.encodeStart(JsonOps.INSTANCE, spell).result()
    .orElseThrow { RuntimeException("encode failed") }
```

### 5.2. В NBT и обратно

```kotlin
import com.mojang.serialization.NbtOps     // на самом деле net.minecraft.nbt.NbtOps
import net.minecraft.nbt.Tag

fun spellToNbt(spell: Spell): Tag {
    return Spell.CODEC.encodeStart(NbtOps.INSTANCE, spell).orThrow
}

fun spellFromNbt(tag: Tag): Spell {
    return Spell.CODEC.parse(NbtOps.INSTANCE, tag).orThrow
}
```

(`.orThrow` — kotlin extension часто пишут сами; если нет — используй `.result().orElseThrow()`)

---

## 6. Persistence option A: DataComponent

Vanilla 1.20.5+ pattern — `DataComponentType` хранит произвольные данные на `ItemStack` через `Codec`. Это **рекомендуемый** способ хранить spell на `SpellFocus`-предмете (см. [ROADMAP Phase 1 → Step B](../../ROADMAP.md)).

### 6.1. Объявление компонента

```kotlin
package com.dzero.lethe.item

import com.dzero.lethe.Lethe
import com.dzero.lethe.spell.Spell
import net.minecraft.core.Registry
import net.minecraft.core.component.DataComponentType
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.ResourceLocation

object SpellDataComponents {

    val SPELL: DataComponentType<Spell> = DataComponentType.builder<Spell>()
        .persistent(Spell.CODEC)             // CODEC автоматически даёт сериализацию NBT
        // .networkSynchronized(...)         // можно дать stream codec для пакетов
        .build()

    fun register() {
        Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE,
            ResourceLocation.fromNamespaceAndPath(Lethe.MOD_ID, "spell"),
            SPELL
        )
    }
}
```

Вызови `SpellDataComponents.register()` из `Lethe.onInitialize()`.

### 6.2. Чтение/запись на ItemStack

```kotlin
// записать
itemStack.set(SpellDataComponents.SPELL, currentSpell)

// прочитать
val storedSpell: Spell? = itemStack.get(SpellDataComponents.SPELL)

// удалить
itemStack.remove(SpellDataComponents.SPELL)
```

### 6.3. Открыть редактор «нагруженный» текущим spell'ом

```kotlin
class SpellFocusItem(properties: Properties) : Item(properties) {
    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResultHolder<ItemStack> {
        val stack = player.getItemInHand(hand)
        if (level.isClientSide) {
            val existing = stack.get(SpellDataComponents.SPELL)
            Minecraft.getInstance().setScreen(SpellEditorScreen(initialSpell = existing, hand = hand))
        }
        return InteractionResultHolder.success(stack)
    }
}
```

### 6.4. Сохранить отредактированный spell обратно

`Item` живёт на сервере. После редактирования на клиенте нужно **отправить пакет**, который применит изменения серверной копии стэка (см. [§8](#8-network-sync)).

---

## 7. Persistence option B: world save

Если spell — не предмет, а сущность мира (территория, портал, обелиск): хранить как файл в save'е через `LevelResource`.

```kotlin
import net.minecraft.world.level.storage.LevelResource

val SPELL_LIBRARY = LevelResource("lethe_spells")
val path = level.server.getWorldPath(SPELL_LIBRARY).resolve("library.json")
```

Прочитать/записать — стандартными `Files.readString` / `Files.writeString` с использованием [§5](#5-json-через-spellcodec).

Альтернатива — `SavedData`:

```kotlin
class SpellLibrarySavedData : SavedData() {
    val spells: MutableMap<String, Spell> = mutableMapOf()

    override fun save(tag: CompoundTag, registries: HolderLookup.Provider): CompoundTag {
        val list = ListTag()
        spells.values.forEach { spell ->
            list.add(Spell.CODEC.encodeStart(NbtOps.INSTANCE, spell).orThrow)
        }
        tag.put("spells", list)
        return tag
    }

    companion object {
        fun load(tag: CompoundTag, registries: HolderLookup.Provider): SpellLibrarySavedData {
            val data = SpellLibrarySavedData()
            tag.getList("spells", Tag.TAG_COMPOUND.toInt()).forEach { item ->
                val spell = Spell.CODEC.parse(NbtOps.INSTANCE, item).orThrow
                data.spells[spell.name] = spell
            }
            return data
        }
    }
}
```

Загружается через `level.dataStorage.computeIfAbsent(SpellLibrarySavedData::load, ::SpellLibrarySavedData, "lethe_spells")`.

### 7.1. Per-player spells через AttachmentType (Fabric)

Если каждый игрок имеет «личную библиотеку», используй `AttachmentRegistry.create(...)` из Fabric API:

```kotlin
val SPELL_LIBRARY = AttachmentRegistry.builder<List<Spell>>()
    .persistent(Codec.list(Spell.CODEC))
    .initializer { emptyList() }
    .buildAndRegister(Identifier.of(Lethe.MOD_ID, "spell_library"))

// доступ
val playerSpells: List<Spell> = player.getAttached(SPELL_LIBRARY) ?: emptyList()
player.setAttached(SPELL_LIBRARY, playerSpells + newSpell)
```

---

## 8. Network sync

UI на клиенте; авторитет — на сервере. Когда пользователь сохраняет spell — клиент **отправляет** его серверу.

### 8.1. С2S-пакет

```kotlin
package com.dzero.lethe.network

import com.dzero.lethe.spell.Spell
import net.minecraft.core.UUIDUtil
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.InteractionHand

data class SaveSpellPacket(val spell: Spell, val hand: InteractionHand) : CustomPacketPayload {
    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

    companion object {
        val TYPE = CustomPacketPayload.Type<SaveSpellPacket>(
            ResourceLocation.fromNamespaceAndPath(Lethe.MOD_ID, "save_spell")
        )

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, SaveSpellPacket> =
            StreamCodec.composite(
                ByteBufCodecs.fromCodec(Spell.CODEC), SaveSpellPacket::spell,
                ByteBufCodecs.idMapper(InteractionHand.values().asList()::get, InteractionHand::ordinal),
                    SaveSpellPacket::hand,
                ::SaveSpellPacket
            )
    }
}
```

Регистрация (Fabric):

```kotlin
PayloadTypeRegistry.playC2S().register(SaveSpellPacket.TYPE, SaveSpellPacket.STREAM_CODEC)
```

### 8.2. Отправить с клиента

```kotlin
ClientPlayNetworking.send(SaveSpellPacket(currentSpell, hand))
```

### 8.3. Принять на сервере

```kotlin
ServerPlayNetworking.registerGlobalReceiver(SaveSpellPacket.TYPE) { payload, context ->
    val player = context.player()
    val stack = player.getItemInHand(payload.hand)
    if (stack.item is SpellFocusItem) {
        stack.set(SpellDataComponents.SPELL, payload.spell)
    }
}
```

---

## 9. Двусторонний flow редактора

Полный жизненный цикл «пользователь редактирует спелл на предмете»:

```
1. RIGHT-CLICK с SpellFocus в руке
   └→ Item.use() (client-side)
      └→ читает stack.get(SpellDataComponents.SPELL)
      └→ Minecraft.setScreen(SpellEditorScreen(initialSpell = ..., hand = ...))

2. SpellEditorScreen.init() → BaseUIModelScreen.init() → build()
   └→ build():
      └→ если initialSpell != null:
         SpellDeserializer.toCanvas(initialSpell, canvas, this)

3. Пользователь редактирует
   └→ drag/snap → onSnap callback → rebuildSpellFromCanvas()

4. Пользователь нажимает [Save] (или закрывает Esc)
   └→ saveSpell() → SpellSerializer.fromCanvas(canvas, name) → Spell
   └→ ClientPlayNetworking.send(SaveSpellPacket(spell, hand))

5. Server получает пакет
   └→ stack.set(SpellDataComponents.SPELL, spell)
   └→ vanilla автоматически синхронизирует stack обратно клиенту через PlayerInventory
```

### 9.1. Ключевой код в screen

```kotlin
class SpellEditorScreen(
    private val initialSpell: Spell? = null,
    private val hand: InteractionHand = InteractionHand.MAIN_HAND,
) : BaseUIModelScreen<FlowLayout>(
    FlowLayout::class.java,
    DataSource.asset(Identifier.fromNamespaceAndPath("lethe", "spell_editor_model"))
) {
    private lateinit var canvas: FlowLayout

    override fun build(root: FlowLayout) {
        canvas = root.childById(FlowLayout::class.java, "canvas")
        // ... wiring палитры, inspector'а
        if (initialSpell != null) {
            SpellDeserializer.toCanvas(initialSpell, canvas, this)
        }
    }

    fun onSpellBlockSnapped(block: SpellBlockComponent, target: SpellBlockComponent?) {
        // (опц.) можно сразу пересчитывать модель, или собирать только при сохранении
    }

    override fun removed() {
        super.removed()
        val name = root.childById(TextBoxComponent::class.java, "spell-name").text
        val spell = SpellSerializer.fromCanvas(canvas, name)
        ClientPlayNetworking.send(SaveSpellPacket(spell, hand))
    }
}
```

---

## 10. Пример сериализованного Spell в JSON

После того как пользователь собрал такую цепочку:

```
ATTACK ──► IF_ENEMY ──► FIRE_DAMAGE ──► HIT_ENTITY ──► ONCE
```

`SpellSerializer.fromCanvas(canvas, "fire_strike")` вернёт:

```kotlin
Spell(
    name = "fire_strike",
    nodes = listOf(
        SpellNode(id="a1", type="lethe:attack",      inputs=emptyList()),
        SpellNode(id="b2", type="lethe:if_enemy",    inputs=listOf("a1")),
        SpellNode(id="c3", type="lethe:fire_damage", params=mapOf("amount" to 5),
                  inputs=listOf("b2")),
        SpellNode(id="d4", type="lethe:hit_entity",  inputs=listOf("c3")),
        SpellNode(id="e5", type="lethe:once",        inputs=listOf("d4")),
    )
)
```

Через `Spell.CODEC.encodeStart(JsonOps.INSTANCE, spell)`:

```json
{
  "name": "fire_strike",
  "nodes": [
    { "id": "a1", "type": "lethe:attack" },
    { "id": "b2", "type": "lethe:if_enemy",    "inputs": ["a1"] },
    { "id": "c3", "type": "lethe:fire_damage", "params": { "amount": 5 }, "inputs": ["b2"] },
    { "id": "d4", "type": "lethe:hit_entity",  "inputs": ["c3"] },
    { "id": "e5", "type": "lethe:once",        "inputs": ["d4"] }
  ]
}
```

(Обрати внимание: пустые `params` и `inputs` опускаются благодаря `optionalFieldOf` в [Spell.kt:31-32](../../src/main/kotlin/com/dzero/lethe/spell/Spell.kt).)

В NBT это выглядит как `CompoundTag` с теми же ключами — чтение через `stack.get(SpellDataComponents.SPELL)` восстанавливает структуру в исходный `Spell`-инстанс.

---

## Cross-links

- [03. Code API](03-code-api.md) — Kotlin-методы для `childById`, обхода дерева
- [07. Drag and drop](07-drag-and-drop.md) — где вживляется `attachedAbove`/`attachedBelow`, на которых строится сериализация
- [09. Spell editor walkthrough](09-spell-editor-walkthrough.md) — конкретные шаги интеграции `SpellSerializer`/`SpellDeserializer` в screen
- [ROADMAP.md](../../ROADMAP.md) — Phase 2 Step B: создание `SpellDataComponents`

→ Следующий: [09. Spell editor walkthrough](09-spell-editor-walkthrough.md).
