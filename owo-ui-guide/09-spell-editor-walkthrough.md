# 09. Spell editor walkthrough — пошаговая сборка редактора

> **Главный практический раздел.** Пошагово собираем `SpellEditorScreen` от текущего состояния проекта до полностью рабочего Scratch-style редактора с palette / canvas / inspector, drag-snap, сохранением в DataComponent. Каждый шаг — что меняем, что создаём, какой код, ASCII-превью результата.

## Шаги

- [Шаг 0 — что у нас уже есть](#шаг-0--что-у-нас-уже-есть)
- [Шаг 1 — создать `SpellEditorScreen`](#шаг-1--создать-spelleditorscreen)
- [Шаг 2 — расширить `spell_editor_model.xml` до 3-column скелета](#шаг-2--3-column-скелет)
- [Шаг 3 — переключить клавишу на `SpellEditorScreen`](#шаг-3--переключить-клавишу)
- [Шаг 4 — `SpellBlockComponent` (базовый блок)](#шаг-4--spellblockcomponent)
- [Шаг 5 — заполнить палитру](#шаг-5--заполнить-палитру)
- [Шаг 6 — drag из палитры → клон на canvas](#шаг-6--drag-из-палитры--клон)
- [Шаг 7 — snap/auto-attach в canvas](#шаг-7--snapauto-attach)
- [Шаг 8 — inspector справа](#шаг-8--inspector)
- [Шаг 9 — сериализация при закрытии](#шаг-9--сериализация-при-закрытии)
- [Шаг 10 — end-to-end тест](#шаг-10--end-to-end-тест)

---

## Шаг 0 — что у нас уже есть

| Файл | Состояние |
|---|---|
| [`LetheClient.kt`](../../src/client/kotlin/com/dzero/lethe/client/LetheClient.kt) | регистрирует клавишу **G** → открывает `ExampleScreen()` |
| [`ExampleScreen.kt`](../../src/client/kotlin/com/dzero/lethe/client/gui/ExampleScreen.kt) | `BaseUIModelScreen<FlowLayout>` с XML `lethe:my_ui_model`; cвязывает кнопку `the-button` → `println("click!")` |
| [`my_ui_model.xml`](../../src/main/resources/assets/lethe/owo_ui/my_ui_model.xml) | пример с кнопкой и blur-фоном |
| [`spell_editor_model.xml`](../../src/main/resources/assets/lethe/owo_ui/spell_editor_model.xml) | заглушка (горизонтальный scroll) |
| [`Spell.kt`](../../src/main/kotlin/com/dzero/lethe/spell/Spell.kt), [`NodeType.kt`](../../src/main/kotlin/com/dzero/lethe/spell/NodeType.kt), [`NodePhase.kt`](../../src/main/kotlin/com/dzero/lethe/spell/NodePhase.kt) | модель + `Spell.CODEC` |

> Цель — оставить `ExampleScreen` нетронутым (как demo для чистой owo-ui), а редактор сделать рядом. Клавишу `G` либо переназначить на редактор, либо добавить вторую клавишу для `ExampleScreen`. Дальше используем G для редактора.

---

## Шаг 1 — создать `SpellEditorScreen`

**Создаём файл:** `src/client/kotlin/com/dzero/lethe/client/gui/SpellEditorScreen.kt`

```kotlin
package com.dzero.lethe.client.gui

import com.dzero.lethe.spell.Spell
import io.wispforest.owo.ui.base.BaseUIModelScreen
import io.wispforest.owo.ui.container.FlowLayout
import net.minecraft.resources.Identifier
import net.minecraft.world.InteractionHand

class SpellEditorScreen(
    private val initialSpell: Spell? = null,
    private val hand: InteractionHand = InteractionHand.MAIN_HAND,
) : BaseUIModelScreen<FlowLayout>(
    FlowLayout::class.java,
    DataSource.asset(Identifier.fromNamespaceAndPath("lethe", "spell_editor_model"))
) {
    override fun build(rootComponent: FlowLayout) {
        // wiring добавим в шагах 5-9
    }
}
```

Сейчас screen открывается, но XML пока пустой. На экране будет тонкая полоска (горизонтальный scroll из заглушки).

---

## Шаг 2 — 3-column скелет

**Меняем:** `src/main/resources/assets/lethe/owo_ui/spell_editor_model.xml`

```xml
<owo-ui xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
        xsi:noNamespaceSchemaLocation="https://raw.githubusercontent.com/wisp-forest/owo-lib/1.20/owo-ui.xsd">
    <components>
        <flow-layout direction="vertical" id="root">
            <children>

                <flow-layout direction="horizontal" id="header-bar">
                    <children>
                        <label><text>Spell editor</text><shadow>true</shadow></label>
                        <spacer percent="100"/>
                        <text-box id="spell-name">
                            <text>untitled</text>
                            <max-length>32</max-length>
                            <sizing>
                                <horizontal method="fixed">120</horizontal>
                                <vertical method="fixed">12</vertical>
                            </sizing>
                        </text-box>
                        <button id="save-btn"><text>Save</text></button>
                    </children>
                    <gap>5</gap>
                    <padding><horizontal>5</horizontal><vertical>3</vertical></padding>
                    <vertical-alignment>center</vertical-alignment>
                    <surface><panel/></surface>
                    <sizing>
                        <horizontal method="fill">100</horizontal>
                        <vertical method="fixed">22</vertical>
                    </sizing>
                </flow-layout>

                <flow-layout direction="horizontal" id="main-area">
                    <children>

                        <scroll direction="vertical" id="palette-scroll">
                            <flow-layout direction="vertical" id="palette-column">
                                <children/>
                                <gap>3</gap>
                                <padding><all>4</all></padding>
                            </flow-layout>
                            <scrollbar-thiccness>4</scrollbar-thiccness>
                            <sizing>
                                <horizontal method="fill">22</horizontal>
                                <vertical method="fill">100</vertical>
                            </sizing>
                            <surface><panel/></surface>
                        </scroll>

                        <flow-layout direction="vertical" id="canvas-wrapper">
                            <children>
                                <flow-layout direction="vertical" id="canvas">
                                    <children/>
                                    <padding><all>10</all></padding>
                                    <allow-overflow>true</allow-overflow>
                                    <sizing>
                                        <horizontal method="fill">100</horizontal>
                                        <vertical method="fill">100</vertical>
                                    </sizing>
                                </flow-layout>
                            </children>
                            <surface><panel dark="true"/></surface>
                            <sizing>
                                <horizontal method="expand">100</horizontal>
                                <vertical method="fill">100</vertical>
                            </sizing>
                        </flow-layout>

                        <flow-layout direction="vertical" id="inspector-column">
                            <children/>
                            <gap>4</gap>
                            <padding><all>5</all></padding>
                            <surface><panel/></surface>
                            <sizing>
                                <horizontal method="fill">26</horizontal>
                                <vertical method="fill">100</vertical>
                            </sizing>
                        </flow-layout>

                    </children>
                    <sizing>
                        <horizontal method="fill">100</horizontal>
                        <vertical method="expand">100</vertical>
                    </sizing>
                </flow-layout>

            </children>

            <surface><vanilla-translucent/></surface>
            <sizing>
                <horizontal method="fill">100</horizontal>
                <vertical method="fill">100</vertical>
            </sizing>
        </flow-layout>
    </components>
</owo-ui>
```

### ASCII

```
┌──────────────────────────────────────────────────────────┐
│ Spell editor                  [untitled    ]  [Save]     │
├─────────────┬────────────────────────────┬───────────────┤
│             │                            │               │
│  PALETTE    │     CANVAS (dark panel)    │  INSPECTOR    │
│  scroll     │   allow-overflow=true      │               │
│             │                            │               │
│             │                            │               │
│             │                            │               │
└─────────────┴────────────────────────────┴───────────────┘
```

> `<allow-overflow>true</allow-overflow>` на canvas обязательно — иначе drag'аемые блоки будут «обрезаться» при выходе за границы.

---

## Шаг 3 — переключить клавишу

**Меняем:** [`LetheClient.kt`](../../src/client/kotlin/com/dzero/lethe/client/LetheClient.kt) строка 30:

```kotlin
client.setScreen(SpellEditorScreen())
```

Импортировать:

```kotlin
import com.dzero.lethe.client.gui.SpellEditorScreen
```

Теперь G открывает редактор. `ExampleScreen` остаётся в проекте, но можно его открыть только программно (или повесить на другую клавишу).

> Если хочется оставить G на ExampleScreen для отладки, добавь вторую клавишу:
> ```kotlin
> private val openSpellEditorKey = KeyMappingHelper.registerKeyMapping(
>     KeyMapping("key.lethe.open_spell_editor", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, CATEGORY)
> )
> ```

---

## Шаг 4 — `SpellBlockComponent`

**Создаём:** `src/client/kotlin/com/dzero/lethe/client/gui/SpellBlockComponent.kt`

```kotlin
package com.dzero.lethe.client.gui

import com.dzero.lethe.spell.NodePhase
import com.dzero.lethe.spell.NodeType
import io.wispforest.owo.ui.component.Components
import io.wispforest.owo.ui.container.Containers
import io.wispforest.owo.ui.container.DraggableContainer
import io.wispforest.owo.ui.container.FlowLayout
import io.wispforest.owo.ui.core.*
import io.wispforest.owo.ui.event.MouseDown
import io.wispforest.owo.ui.event.MouseDrag
import io.wispforest.owo.ui.event.MouseUp
import net.minecraft.network.chat.Component as TextComponent
import java.util.UUID

class SpellBlockComponent(
    val nodeType: NodeType,
    private val canvas: FlowLayout,
    private val onSelected: (SpellBlockComponent) -> Unit,
    private val onChanged: () -> Unit,
) : DraggableContainer<FlowLayout>(
    Sizing.content(),
    Sizing.content(),
    buildContent(nodeType)
) {

    var blockUuid: UUID = UUID.randomUUID()
    val params: MutableMap<String, Int> = mutableMapOf()
    var attachedAbove: SpellBlockComponent? = null
    var attachedBelow: SpellBlockComponent? = null

    init {
        foreheadSize(0)
        surface(NORMAL_SURFACE)
        padding(Insets.of(3))
        cursorStyle(CursorStyle.MOVE)

        mouseDown().subscribe(MouseDown { click, _ ->
            if (click.button() == 0) {
                onSelected(this@SpellBlockComponent)
            }
            false
        })

        mouseDrag().subscribe(MouseDrag { _, _, _ ->
            updateHighlightForSnapTarget()
            false
        })

        mouseUp().subscribe(MouseUp { click ->
            clearAllHighlights()
            handleDrop(click.x().toInt(), click.y().toInt())
            true
        })
    }

    private fun handleDrop(mouseX: Int, mouseY: Int) {
        if (!canvas.isInBoundingBox(mouseX, mouseY)) {
            removeFromCanvas()
            onChanged()
            return
        }

        val target = findNearestSnapTarget()
        if (target != null) {
            performSnap(target)
        }
        onChanged()
    }

    private fun removeFromCanvas() {
        attachedAbove?.attachedBelow = null
        attachedBelow?.attachedAbove = null
        attachedAbove = null
        attachedBelow = null
        canvas.queue { canvas.removeChild(this) }
    }

    private fun findNearestSnapTarget(): SpellBlockComponent? {
        val myCx = this.x() + this.width() / 2
        val myTopY = this.y()

        var best: SpellBlockComponent? = null
        var bestDist = SNAP_THRESHOLD.toDouble() + 1

        canvas.descendantsOfType<SpellBlockComponent>().forEach { other ->
            if (other === this) return@forEach
            if (other === this.attachedBelow) return@forEach
            if (other.attachedBelow != null) return@forEach
            if (!phasesCompatible(other.nodeType.phase, this.nodeType.phase)) return@forEach

            val targetCx = other.x() + other.width() / 2
            val targetBottomY = other.y() + other.height()

            val dist = Math.hypot(
                (myCx - targetCx).toDouble(),
                (myTopY - targetBottomY).toDouble()
            )
            if (dist < bestDist) {
                best = other
                bestDist = dist
            }
        }
        return best
    }

    private fun performSnap(target: SpellBlockComponent) {
        attachedAbove?.attachedBelow = null
        this.attachedAbove = target
        target.attachedBelow = this

        xOffset = 0.0
        yOffset = 0.0
        positioning(Positioning.absolute(
            target.x() - canvas.x() + (target.width() - this.width()) / 2,
            target.y() - canvas.y() + target.height() + 2
        ))
    }

    private fun updateHighlightForSnapTarget() {
        val target = findNearestSnapTarget()
        canvas.descendantsOfType<SpellBlockComponent>().forEach { other ->
            if (other === this) return@forEach
            other.surface(if (other === target) HIGHLIGHT_SURFACE else NORMAL_SURFACE)
        }
    }

    private fun clearAllHighlights() {
        canvas.descendantsOfType<SpellBlockComponent>().forEach { other ->
            if (other === this) return@forEach
            other.surface(NORMAL_SURFACE)
        }
    }

    fun setSelectedSurface(selected: Boolean) {
        surface(if (selected) SELECTED_SURFACE else NORMAL_SURFACE)
    }

    companion object {
        const val SNAP_THRESHOLD = 18

        val NORMAL_SURFACE: Surface = Surface.PANEL
        val HIGHLIGHT_SURFACE: Surface = Surface.PANEL.and(Surface.outline(0xffffaa00.toInt()))
        val SELECTED_SURFACE: Surface = Surface.PANEL.and(Surface.outline(0xff44aaff.toInt()))

        private fun buildContent(nt: NodeType): FlowLayout {
            // apply { } сохраняет тип FlowLayout: padding/verticalAlignment возвращают
            // ParentUIComponent (BaseParentUIComponent), что сужает chain. Через apply
            // тип receiver'а сохраняется до конца блока.
            return UIContainers.horizontalFlow(Sizing.content(), Sizing.content()).apply {
                gap(5)
                padding(Insets.of(2))
                verticalAlignment(VerticalAlignment.CENTER)
                child(UIComponents.box(Sizing.fixed(4), Sizing.fixed(14))
                    .color(Color.ofRgb(phaseColor(nt.phase)))
                    .fill(true))
                child(UIComponents.label(TextComponent.literal(nt.id.removePrefix("lethe:")))
                    .shadow(true))
            }
        }

        fun phaseColor(phase: NodePhase): Int = when (phase) {
            NodePhase.TRIGGER     -> 0xff4477
            NodePhase.CONDITION   -> 0x4477ff
            NodePhase.EFFECT      -> 0xff8844
            NodePhase.TARGET      -> 0x44ff77
            NodePhase.TERMINATION -> 0xaaaaaa
        }

        fun phasesCompatible(targetPhase: NodePhase, droppedPhase: NodePhase): Boolean {
            val t = targetPhase.ordinal
            val d = droppedPhase.ordinal
            return d == t || d == t + 1
        }
    }
}
```

### Что это даёт

- Перетаскиваемая карточка с цветной полоской фазы и текстом.
- При drag'е — подсвечивает желтым ближайший snap-target.
- При отпускании — снапится (если близко) или остаётся на свободной позиции.
- При drag за пределы canvas — удаляется.
- При клике (без drag'а) — вызывает `onSelected` (для inspector'а).

---

## Шаг 5 — заполнить палитру

**Расширяем `SpellEditorScreen.build()`:**

```kotlin
import com.dzero.lethe.spell.ModNodeTypes
import com.dzero.lethe.spell.NodePhase
import com.dzero.lethe.spell.NodeType
import io.wispforest.owo.ui.component.ButtonComponent
import io.wispforest.owo.ui.component.Components
import io.wispforest.owo.ui.component.LabelComponent
import io.wispforest.owo.ui.component.TextBoxComponent
import io.wispforest.owo.ui.container.Containers
import io.wispforest.owo.ui.core.*
import io.wispforest.owo.ui.event.MouseDown
import net.minecraft.network.chat.Component as TextComponent

class SpellEditorScreen(
    private val initialSpell: Spell? = null,
    private val hand: InteractionHand = InteractionHand.MAIN_HAND,
) : BaseUIModelScreen<FlowLayout>(...) {

    private lateinit var palette: FlowLayout
    private lateinit var canvas: FlowLayout
    private lateinit var inspector: FlowLayout
    private lateinit var spellNameField: TextBoxComponent

    private var selectedBlock: SpellBlockComponent? = null

    override fun build(root: FlowLayout) {
        palette  = root.childById(FlowLayout::class.java, "palette-column")
        canvas   = root.childById(FlowLayout::class.java, "canvas")
        inspector = root.childById(FlowLayout::class.java, "inspector-column")
        spellNameField = root.childById(TextBoxComponent::class.java, "spell-name")

        populatePalette()
        bindInspectorDefault()

        root.childById(ButtonComponent::class.java, "save-btn").onPress { saveSpell() }

        // если открыт предмет с уже сохранённым spell'ом — деseрialize
        initialSpell?.let { loadSpell(it) }
    }

    private fun populatePalette() {
        NodePhase.entries.forEach { phase ->
            palette.child(buildPhaseHeader(phase))
            ModNodeTypes.getByPhase(phase).forEach { nt ->
                palette.child(buildPaletteEntry(nt))
            }
        }
    }

    private fun buildPhaseHeader(phase: NodePhase): Component {
        return UIComponents.label(TextComponent.literal(phase.name))
            .color(Color.ofRgb(SpellBlockComponent.phaseColor(phase)))
            .shadow(true)
            .margins(Insets.of(4, 1, 0, 0))
    }

    private fun buildPaletteEntry(nt: NodeType): Component {
        val card = UIContainers.horizontalFlow(Sizing.fill(100), Sizing.content())
            .child(UIComponents.box(Sizing.fixed(4), Sizing.fixed(12))
                .color(Color.ofRgb(SpellBlockComponent.phaseColor(nt.phase)))
                .fill(true))
            .child(UIComponents.label(TextComponent.literal(nt.id.removePrefix("lethe:"))))
            .gap(5)
            .padding(Insets.of(2))
            .verticalAlignment(VerticalAlignment.CENTER)
            .surface(Surface.PANEL_INSET)
            .cursorStyle(CursorStyle.HAND)
            .tooltip(TextComponent.literal(nt.description))

        card.mouseDown().subscribe(MouseDown { click, _ ->
            if (click.button() != 0) return@MouseDown false
            spawnBlockOnCanvas(nt, click.x().toInt() - canvas.x() - 8, click.y().toInt() - canvas.y() - 4)
            true
        })

        return card
    }
}
```

### Что получилось

- В палитре — все 5 фаз с заголовками + полным списком node-type'ов под ними.
- Каждая карточка кликабельна (cursor: HAND).
- Hover показывает description как tooltip.

---

## Шаг 6 — drag из палитры → клон

`spawnBlockOnCanvas` (метод screen'а):

```kotlin
private fun spawnBlockOnCanvas(nt: NodeType, x: Int, y: Int) {
    val block = SpellBlockComponent(
        nodeType = nt,
        canvas = canvas,
        onSelected = ::selectBlock,
        onChanged = ::onCanvasChanged,
    )
    block.positioning(Positioning.absolute(x.coerceAtLeast(4), y.coerceAtLeast(4)))
    canvas.child(block)
}

private fun onCanvasChanged() {
    // (опц.) можно сериализовать на каждое изменение и логировать,
    // но обычно достаточно сохранять при saveSpell()
}
```

### Поведение

После Шага 6 — кликнул в палитре, блок появился на canvas в позиции курсора. Можно подцепить и таскать (через DraggableContainer).

> **Важный нюанс:** клик-spawn вызывает blockComponent сразу под курсором, но drag не «продолжается» автоматически — owo-ui не знает, что курсор уже в drag-state. Пользователь должен **повторно нажать** ЛКМ на новом блоке и потащить. Чтобы handoff drag'а сработал «как в Scratch» — нужен более глубокий patch (см. [07. Drag and drop §5.3](07-drag-and-drop.md#5-drag-из-палитры--клон-на-canvas)). На данном шаге — двух-клик схема приемлема.

---

## Шаг 7 — snap/auto-attach

Уже встроен в `SpellBlockComponent` (Шаг 4). Когда пользователь отпускает блок — автоматически:
- ищется ближайший snap-target в радиусе 18 px
- проверяется совместимость фаз
- блок прилипает под target'ом

Дополнительно: при drag'е выше уже подсвечивается оранжевой обводкой ближайший target. Это даёт визуальный фидбэк.

### ASCII после нескольких snap'ов

```
canvas:
   ┌─[trigger:attack]─┐
   └───────────────────┘
              │ snap
   ┌─[condition:if_enemy]─┐
   └────────────────────────┘
              │ snap
   ┌─[effect:fire_damage]─┐
   └───────────────────────┘
              │ snap
   ┌─[target:hit_entity]─┐
   └──────────────────────┘
```

---

## Шаг 8 — inspector

```kotlin
private fun bindInspectorDefault() {
    inspector.clearChildren()
    inspector.child(UIComponents.label(TextComponent.literal("Inspector"))
        .shadow(true))
    inspector.child(UIComponents.label(TextComponent.literal("Click a block to edit it"))
        .color(Color.ofRgb(0xaaaaaa)))
}

private fun selectBlock(block: SpellBlockComponent) {
    // снять выделение с предыдущего
    selectedBlock?.setSelectedSurface(false)

    selectedBlock = block
    block.setSelectedSurface(true)

    inspector.clearChildren()
    inspector.child(UIComponents.label(TextComponent.literal(block.nodeType.id.removePrefix("lethe:")))
        .shadow(true)
        .color(Color.ofRgb(SpellBlockComponent.phaseColor(block.nodeType.phase))))
    inspector.child(UIComponents.label(TextComponent.literal("Phase: ${block.nodeType.phase}"))
        .color(Color.ofRgb(0xaaaaaa)))
    inspector.child(UIComponents.label(TextComponent.literal(block.nodeType.description)))

    // для нод с известными параметрами — рисуем slider'ы
    knownParametersFor(block.nodeType).forEach { (paramKey, paramRange) ->
        inspector.child(buildParamRow(block, paramKey, paramRange))
    }

    inspector.child(UIComponents.button(TextComponent.literal("Delete")) {
        canvas.queue { canvas.removeChild(block) }
        block.attachedAbove?.attachedBelow = null
        block.attachedBelow?.attachedAbove = null
        bindInspectorDefault()
        selectedBlock = null
    })
}

private fun buildParamRow(
    block: SpellBlockComponent,
    paramKey: String,
    range: IntRange,
): Component {
    val current = block.params[paramKey] ?: range.first
    val slider = UIComponents.discreteSlider(
        Sizing.fill(100),
        range.first.toDouble(),
        range.last.toDouble()
    ).apply {
        decimalPlaces(0)
        setFromDiscreteValue(current.toDouble())
        onChanged().subscribe { value ->
            block.params[paramKey] = value.toInt()
        }
    }
    return UIContainers.verticalFlow(Sizing.fill(100), Sizing.content())
        .child(UIComponents.label(TextComponent.literal(paramKey)))
        .child(slider)
}

// Простейшая «таблица параметров» — потом можно вынести в NodeType
private fun knownParametersFor(nt: NodeType): Map<String, IntRange> = when (nt.id) {
    "lethe:fire_damage" -> mapOf("amount" to 1..20)
    "lethe:slow"        -> mapOf("strength" to 1..5, "duration" to 20..400)
    "lethe:heal"        -> mapOf("amount" to 1..10)
    "lethe:area"        -> mapOf("radius" to 1..16)
    else                -> emptyMap()
}
```

> Точные API discrete-slider'а (`setFromDiscreteValue`, `decimalPlaces`, `onChanged`) — в твоей версии lib могут немного отличаться. Если imports не соберутся — открой `DiscreteSliderComponent.java` в `thirdparty` и подсмотри методы.

### ASCII

```
inspector:
┌──────────────────────────────┐
│ fire_damage                  │
│ Phase: EFFECT                │
│ Deal fire damage to target   │
│                              │
│ amount                       │
│ ──────●──────  (5)           │
│                              │
│ [Delete]                     │
└──────────────────────────────┘
```

---

## Шаг 9 — сериализация при закрытии

```kotlin
private fun saveSpell() {
    val spell = serializeFromCanvas(spellNameField.text)
    com.dzero.lethe.network.ClientNetworking.sendSaveSpell(spell, hand)
    onClose()
}

override fun removed() {
    super.removed()
    // Опционально: автосохранение при закрытии (Esc) без явного [Save]
    if (selectedBlock != null || canvas.children().isNotEmpty()) {
        val spell = serializeFromCanvas(spellNameField.text)
        com.dzero.lethe.network.ClientNetworking.sendSaveSpell(spell, hand)
    }
}

private fun serializeFromCanvas(name: String): Spell {
    val blocks = canvas.descendantsOfType<SpellBlockComponent>()
    val nodes = blocks.map { block ->
        SpellNode(
            id = block.blockUuid.toString(),
            type = block.nodeType.id,
            params = block.params.toMap(),
            inputs = listOfNotNull(block.attachedAbove?.blockUuid?.toString()),
        )
    }
    return Spell(name = name, nodes = nodes)
}

private fun loadSpell(spell: Spell) {
    canvas.clearChildren()
    val blocks = mutableMapOf<String, SpellBlockComponent>()

    spell.nodes.forEach { node ->
        val nt = ModNodeTypes.getById(node.type) ?: return@forEach
        val block = SpellBlockComponent(nt, canvas, ::selectBlock, ::onCanvasChanged).apply {
            blockUuid = UUID.fromString(node.id)
            params.putAll(node.params)
        }
        blocks[node.id] = block
        canvas.child(block)
    }

    spell.nodes.forEach { node ->
        val block = blocks[node.id] ?: return@forEach
        val parent = node.inputs.firstOrNull()?.let { blocks[it] }
        if (parent != null) {
            block.attachedAbove = parent
            parent.attachedBelow = block
        }
    }

    var rootX = 10
    blocks.values.filter { it.attachedAbove == null }.forEach { root ->
        var current: SpellBlockComponent? = root
        var y = 10
        while (current != null) {
            current.positioning(Positioning.absolute(rootX, y))
            y += 24
            current = current.attachedBelow
        }
        rootX += 160
    }
}
```

> `ClientNetworking.sendSaveSpell(...)` — твой helper из [08. Spell data binding §8](08-spell-data-binding.md#8-network-sync). На сервере handler пишет `stack.set(SpellDataComponents.SPELL, spell)`.

---

## Шаг 10 — end-to-end тест

После всех шагов:

```bash
./gradlew runClient
```

В игре:

1. Получить `SpellFocus` (либо `/give @s lethe:spell_focus` если registered, либо открыть редактор клавишей G — без предмета `initialSpell` будет `null` и редактор откроется пустой)
2. Нажать **G** → откроется `SpellEditorScreen`
3. В палитре кликнуть `attack` → блок появится на canvas
4. Кликнуть `if_enemy` → блок появится в палитре
5. Перетащить `if_enemy` под `attack` — должен подсветиться оранжевой обводкой и при отпускании прилипнуть
6. Так же добавить `fire_damage` → `hit_entity` → `once`
7. Кликнуть на `fire_damage` → справа в inspector'е появится slider `amount`
8. Изменить значение слайдера
9. Ввести имя в верхнем правом text-box (`fire_strike`)
10. Нажать [Save] → screen закрывается, пакет уходит на сервер
11. Снова открыть редактор (с тем же предметом в руке) → должна восстановиться вся цепочка с теми же значениями

### Чего ожидать

```
┌──────────────────────────────────────────────────────────┐
│ Spell editor                  [fire_strike  ]  [Save]    │
├─────────────┬────────────────────────────┬───────────────┤
│ TRIGGER     │                            │ fire_damage   │
│ █ attack    │   ┌─attack─┐               │ Phase: EFFECT │
│ █ use       │   ├────────┤               │               │
│ █ kill      │   │if_enemy│               │ Deal fire dmg │
│ █ tick      │   ├────────┤               │ to target     │
│             │   │fire_dmg│ ◄─selected   │               │
│ CONDITION   │   ├────────┤               │ amount        │
│ █ if_night  │   │hit_ent │               │ ───●─── (8)   │
│ █ if_enemy  │   ├────────┤               │               │
│ █ if_low_h  │   │ once   │               │ [Delete]      │
│             │   └────────┘               │               │
└─────────────┴────────────────────────────┴───────────────┘
```

### Что не вошло (todo для следующих итераций)

- Inline-параметры (несколько inputs у одной ноды; ветвление DAG)
- Drag handoff: перетаскивание из палитры начинается одним движением, без двойного клика
- Undo/redo
- Multi-select (Ctrl+click)
- Копирование/вставка цепочек
- Валидация структуры (например, EFFECT без TARGET → warning)
- Localization (`text translate="true"` + `lang/en_us.json`)

Эти расширения строятся поверх готового каркаса, не ломая его архитектуру.

---

## Cross-links

- [02. XML reference](02-xml-reference.md) — детали тегов из шага 2
- [03. Code API](03-code-api.md) — `BaseUIModelScreen`, `childById`, builder chain
- [04. Templates](04-templates.md) — альтернатива: `palette-entry` через `<template>`
- [05. Events and state](05-events-and-state.md) — `mouseDown`, `mouseUp`, `mouseDrag` в Шаге 4
- [06. Layout cookbook](06-layout-cookbook.md) — рецепт 1 — основа Шага 2
- [07. Drag and drop](07-drag-and-drop.md) — снэп-логика, на которой строится Шаг 4
- [08. Spell data binding](08-spell-data-binding.md) — сериализация и DataComponent для Шага 9
- [10. Troubleshooting](10-troubleshooting.md) — что делать, если на шагах что-то не работает

→ Следующий: [10. Troubleshooting](10-troubleshooting.md).
