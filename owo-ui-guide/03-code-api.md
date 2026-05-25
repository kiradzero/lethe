# 03. Code API — Kotlin для owo-ui

> Этот раздел — инструкция, как программно (в Kotlin) **открывать UI-экраны**, **читать XML**, **навешивать обработчики**, **создавать компоненты «из кода»**, **мутировать дерево** во время работы. Параллельный вариант XML-справочнику ([02. XML reference](02-xml-reference.md)) — то же самое, только без декларативной разметки.

## Оглавление

1. [Базовая архитектура: Screen → root → дерево](#1-базовая-архитектура)
2. [`BaseUIModelScreen` — XML + код](#2-baseuimodelscreen)
3. [`childById` — связь Kotlin ↔ XML](#3-childbyid)
4. [`UIComponents.*` — фабрика леф-компонентов](#4-components-фабрика-леф-компонентов)
5. [`UIContainers.*` / `UIContainers` — фабрика контейнеров](#5-containers--uicontainers-фабрика-контейнеров)
6. [Builder chain: `.sizing(...)`, `.margins(...)`, ...](#6-builder-chain)
7. [Динамическая мутация дерева](#7-динамическая-мутация-дерева)
8. [Обход дерева](#8-обход-дерева)
9. [Чисто кодовый Screen — без XML](#9-чисто-кодовый-screen--без-xml)
10. [Гибридный паттерн: XML-скелет + Kotlin-наполнение](#10-гибридный-паттерн)
11. [Регистрация и открытие экрана](#11-регистрация-и-открытие-экрана)
12. [Live-reload XML в dev](#12-live-reload-xml-в-dev)

---

## 1. Базовая архитектура

```
                       ┌──────────────────────┐
                       │  net.minecraft.Screen│   (vanilla)
                       └────────────┬─────────┘
                                    │ extends
                       ┌────────────▼──────────┐
                       │  BaseOwoScreen<R>     │   (owo-lib base)
                       └────────────┬──────────┘
                                    │ extends
                       ┌────────────▼──────────┐
                       │ BaseUIModelScreen<R>  │   (XML-loading subclass)
                       └────────────┬──────────┘
                                    │ extends
              ┌─────────────────────▼─────────────────────┐
              │   ваш SpellEditorScreen extends            │
              │   BaseUIModelScreen<FlowLayout>           │
              │                                            │
              │   override build(rootComponent: FlowLayout)│
              │     // wiring: childById + onPress...      │
              └────────────────────────────────────────────┘
```

`R` — generic-параметр: тип root-компонента из XML. Обычно `FlowLayout`, но может быть и `GridLayout`, `StackLayout`, `ScrollContainer` — всё, что наследует `ParentComponent`.

---

## 2. `BaseUIModelScreen`

Полный путь: `io.wispforest.owo.ui.base.BaseUIModelScreen`.

### 2.1. Конструктор

```kotlin
class SpellEditorScreen :
    BaseUIModelScreen<FlowLayout>(
        FlowLayout::class.java,                               // что ожидаем как root
        DataSource.asset(                                     // откуда читать XML
            Identifier.fromNamespaceAndPath("lethe", "spell_editor_model")
        )
    ) {

    override fun build(rootComponent: FlowLayout) {
        // wiring сюда
    }
}
```

`DataSource.asset(id)` ищет файл в `assets/<namespace>/owo_ui/<path>.xml`.

В нашем примере: `assets/lethe/owo_ui/spell_editor_model.xml`.

### 2.2. Альтернативные источники XML

| Источник | Когда использовать |
|---|---|
| `DataSource.asset(Identifier)` | продакшен — XML лежит в ресурсах мода |
| `DataSource.file(Path)` | dev — live-reload из файла на диске (см. [§12](#12-live-reload-xml-в-dev)) |
| `DataSource.string(String)` | тесты — XML как строка |

### 2.3. Метод `build(rootComponent)`

Вызывается **один раз** после того, как XML распарсен и дерево создано. Здесь делается всё нужное wiring:

- получение компонентов по `id`
- навешивание обработчиков событий
- наполнение динамическим контентом
- сохранение ссылок на компоненты в полях screen'а для последующего обращения

**После `build` экран начинает рендериться.** До `build` дерево уже существует, но не показано.

### 2.4. Жизненный цикл

```
открыть Screen
  ↓
init() (Minecraft) → создаёт OwoUIAdapter
  ↓
загрузить XML через DataSource
  ↓
UIModel.parseComponentTree(rootClass) → корневой компонент
  ↓
build(rootComponent) ← ваш wiring код
  ↓
mount + layout + render loop
  ↓
remove() (когда экран закрыт) → cleanup
```

`build` — единственный способ влиять на дерево после XML-парсинга и до отображения. Если нужна логика, выполняемая при закрытии — переопределяй `removed()`.

---

## 3. `childById`

Самый частый wiring-метод. Сигнатура:

```kotlin
fun <T : Component> childById(expectedClass: Class<T>, id: String): T
```

Рекурсивно обходит дерево и возвращает **первый** компонент с `id="<id>"`. Если найден компонент с другим типом — `ClassCastException`. Если не найден — `NullPointerException`.

### 3.1. Базовый паттерн

```kotlin
override fun build(rootComponent: FlowLayout) {
    val saveBtn = rootComponent.childById(ButtonComponent::class.java, "save-btn")
    saveBtn.onPress { saveSpell() }

    val name = rootComponent.childById(TextBoxComponent::class.java, "name-input")
    name.onChanged().subscribe { newText -> currentSpell.name = newText }
}
```

### 3.2. Множественный wiring компактно

```kotlin
override fun build(root: FlowLayout) {
    val palette  = root.childById(FlowLayout::class.java, "palette-column")
    val canvas   = root.childById(FlowLayout::class.java, "canvas-column")
    val inspector = root.childById(FlowLayout::class.java, "inspector-column")

    populatePalette(palette)
    setupCanvas(canvas)
    bindInspector(inspector)
}
```

### 3.3. Когда `id` потерян

Если потерял ссылку на компонент в Kotlin-полях, всегда можно перевыдрать через `rootComponent.childById(...)`. Внутри handler'ов это часто проще, чем носить замыкание.

```kotlin
saveBtn.onPress {
    val nameField = rootComponent.childById(TextBoxComponent::class.java, "name-input")
    println("Saving spell: ${nameField.text}")
}
```

### 3.4. Возврат `null` вместо исключения

Если хочешь графficiated:

```kotlin
private fun <T : Component> rootMaybe(cls: Class<T>, id: String): T? =
    runCatching { rootComponent.childById(cls, id) }.getOrNull()
```

---

## 4. `UIComponents.*` — фабрика леф-компонентов

Полный путь: `io.wispforest.owo.ui.component.Components`.

Все методы статические и возвращают готовый компонент. Обычно вызываются вместе с builder chain'ом ([§6](#6-builder-chain)).

| XML-тег | Kotlin-вызов | Возвращает |
|---|---|---|
| `<label>` | `UIComponents.label(Text.literal("..."))` | `LabelComponent` |
| `<button>` | `UIComponents.button(Text.literal("..."), onClick)` | `ButtonComponent` |
| `<box>` | `UIComponents.box(Sizing.fixed(W), Sizing.fixed(H))` | `BoxComponent` |
| `<text-box>` | `UIComponents.textBox(Sizing.fixed(W))` | `TextBoxComponent` |
| `<text-area>` | `UIComponents.textArea(hSizing, vSizing)` | `TextAreaComponent` |
| `<entity>` | `UIComponents.entity(hSizing, vSizing, EntityType.ZOMBIE)` | `EntityComponent` |
| `<slider>` | `UIComponents.slider(Sizing.fixed(W))` | `VanillaWidgetComponent.Slider` |
| `<discrete-slider>` | `UIComponents.discreteSlider(Sizing.fixed(W), min, max)` | `DiscreteSliderComponent` |
| `<slim-slider>` | `UIComponents.slimSlider(direction)` | `SlimSliderComponent` |
| `<checkbox>` | `UIComponents.checkbox(Text.literal("..."))` | `CheckboxComponent` |
| `<small-checkbox>` | `UIComponents.smallCheckbox(Text.literal("..."))` | `SmallCheckboxComponent` |
| `<item>` | `UIComponents.item(ItemStack(Items.DIAMOND))` | `ItemComponent` |
| `<block>` | `UIComponents.block(Blocks.FURNACE.defaultBlockState())` | `BlockComponent` |
| `<sprite>` | `UIComponents.sprite(spriteIdentifier)` | `SpriteComponent` |
| `<texture>` | `UIComponents.texture(id, u, v, regW, regH, texW, texH)` | `TextureComponent` |
| `<color-picker>` | `UIComponents.colorPicker()` | `ColorPickerComponent` |
| `<dropdown>` | `UIComponents.dropdown(Sizing.content())` | `DropdownComponent` |
| `<spacer>` | `UIComponents.spacer(percent)` | `Component` |

Пример:

```kotlin
import io.wispforest.owo.ui.component.Components
import io.wispforest.owo.ui.core.Sizing
import net.minecraft.network.chat.Component as TextComponent

val saveBtn = UIComponents.button(TextComponent.literal("Save")) {
    saveSpell()
}.sizing(Sizing.fixed(80), Sizing.fixed(20))
```

---

## 5. `UIContainers.*` / `UIContainers` — фабрика контейнеров

Полный путь: `io.wispforest.owo.ui.container.Containers` (в свежих версиях — `UIContainers`; смотри импорт в твоей версии lib).

| XML-тег | Kotlin-вызов |
|---|---|
| `<flow-layout direction="vertical">` | `UIContainers.verticalFlow(hSizing, vSizing)` |
| `<flow-layout direction="horizontal">` | `UIContainers.horizontalFlow(hSizing, vSizing)` |
| `<flow-layout direction="ltr-text-flow">` | `UIContainers.ltrTextFlow(hSizing, vSizing)` |
| `<grid-layout rows="R" columns="C">` | `UIContainers.grid(hSizing, vSizing, rows, columns)` |
| `<stack-layout>` | `UIContainers.stack(hSizing, vSizing)` |
| `<scroll direction="vertical">` | `UIContainers.verticalScroll(hSizing, vSizing, child)` |
| `<scroll direction="horizontal">` | `UIContainers.horizontalScroll(hSizing, vSizing, child)` |
| `<draggable>` | `UIContainers.draggable(hSizing, vSizing, child)` |
| `<collapsible>` | `UIContainers.collapsible(hSizing, vSizing, title, expanded)` |

Контейнеры заполняются методом `.child(c)` или `.children(list)`:

```kotlin
val palette = UIContainers.verticalFlow(Sizing.fill(20), Sizing.fill(100))
    .child(UIComponents.label(TextComponent.literal("TRIGGER")))
    .child(UIComponents.label(TextComponent.literal("EFFECT")))
    .padding(Insets.of(4))
    .surface(Surface.PANEL)
```

`child(...)` возвращает сам контейнер — chain'ится. `children(list)` принимает `Collection<Component>`.

### 5.1. Полный список контейнеров

См. `io.wispforest.owo.ui.container` пакет — там же `OverlayContainer` (модальные окна), `BoxComponent`-обёртки, etc.

`OverlayContainer` (создаётся через `new OverlayContainer<>(child)` или factory) — отдельный экран-наложение, перекрывающий всё родительское дерево. Полезен для модальных диалогов (см. [06. Layout cookbook](06-layout-cookbook.md)).

---

## 6. Builder chain

Все методы возвращают сам компонент — можно цепочкой.

```kotlin
val box = UIComponents.box(Sizing.fixed(64), Sizing.fixed(32))
    .color(Color.ofRgb(0xff5577))
    .fill(true)
    .margins(Insets.of(4))
    .id("phase-pill")
    .tooltip(TextComponent.literal("Phase indicator"))
    .cursorStyle(CursorStyle.POINTER)
```

### 6.1. Универсальные методы (есть у любого компонента)

| Метод | Эквивалент XML |
|---|---|
| `.sizing(h)` | `<sizing><horizontal>...</horizontal></sizing>` |
| `.sizing(h, v)` | `<sizing><horizontal>...</horizontal><vertical>...</vertical></sizing>` |
| `.horizontalSizing(h)` | только `<horizontal>` |
| `.verticalSizing(v)` | только `<vertical>` |
| `.margins(insets)` | `<margins>` |
| `.positioning(positioning)` | `<positioning>` |
| `.tooltip(text)` | `<tooltip-text>` |
| `.tooltip(List<Text>)` | многострочный tooltip |
| `.cursorStyle(style)` | `<cursor-style>` |
| `.id(string)` | `id="..."` |
| `.zIndex(int)` | (нет в XML; код-only) — порядок отрисовки |

### 6.2. Методы только для контейнеров (`ParentComponent`)

| Метод | XML |
|---|---|
| `.padding(insets)` | `<padding>` |
| `.surface(surface)` | `<surface>` |
| `.horizontalAlignment(alignment)` | `<horizontal-alignment>` |
| `.verticalAlignment(alignment)` | `<vertical-alignment>` |
| `.allowOverflow(bool)` | `<allow-overflow>` |
| `.gap(N)` | (для FlowLayout) `<gap>` |
| `.child(c)` | добавить ребёнка в конец |
| `.child(index, c)` | вставить на позицию |
| `.children(collection)` | добавить список |
| `.removeChild(c)` | удалить |
| `.clearChildren()` | очистить всех |

### 6.3. Sizing-фабрика

```kotlin
import io.wispforest.owo.ui.core.Sizing

Sizing.fixed(N)           // <horizontal method="fixed">N</horizontal>
Sizing.content()          // <horizontal method="content">0</horizontal>
Sizing.content(padding)   // <horizontal method="content">padding</horizontal>
Sizing.fill(percent)      // <horizontal method="fill">percent</horizontal>
Sizing.expand(percent)    // <horizontal method="expand">percent</horizontal>
```

### 6.4. Insets-фабрика

```kotlin
import io.wispforest.owo.ui.core.Insets

Insets.of(N)                 // all=N
Insets.horizontal(N)         // left+right
Insets.vertical(N)           // top+bottom
Insets.both(h, v)            // horizontal=h, vertical=v
Insets.of(top, bottom, left, right)
Insets.none()                // 0
```

### 6.5. Positioning-фабрика

```kotlin
import io.wispforest.owo.ui.core.Positioning

Positioning.absolute(x, y)
Positioning.relative(percentX, percentY)
Positioning.layout()          // дефолт
```

### 6.6. Surface-фабрика

```kotlin
import io.wispforest.owo.ui.core.Surface

Surface.PANEL
Surface.DARK_PANEL
Surface.PANEL_INSET
Surface.panelWithInset(borderSize)
Surface.flat(colorInt)
Surface.outline(colorInt)
Surface.tiled(textureId, texW, texH)
Surface.blur(quality, size)
Surface.OPTIONS_BACKGROUND
Surface.VANILLA_TRANSLUCENT
Surface.TOOLTIP

// композиция
Surface.PANEL.and(Surface.outline(0xffff0000.toInt()))
```

### 6.7. Color-фабрика

```kotlin
import io.wispforest.owo.ui.core.Color

Color.ofRgb(0xff5577)              // RGB
Color.ofArgb(0x80ff0000.toInt())   // ARGB
Color.ofHsv(hue, sat, val)
Color.ofFormatting(ChatFormatting.RED)   // именованный
```

---

## 7. Динамическая мутация дерева

Можно менять дерево когда угодно — компоненты сами пересчитают layout.

### 7.1. Добавление детей

```kotlin
val palette = root.childById(FlowLayout::class.java, "palette")

ModNodeTypes.allByPhase(NodePhase.TRIGGER).forEach { nodeType ->
    palette.child(buildPaletteEntry(nodeType))
}
```

### 7.2. Удаление

```kotlin
canvas.removeChild(blockComponent)

// или очистить всё
canvas.clearChildren()
```

### 7.3. `queue` — отложенная мутация

Если мутируешь дерево **из обработчика события того же дерева** (например, удаляешь блок при клике на самом блоке) — делай это через `queue`, иначе можно сломать iteration.

```kotlin
deleteBtn.onPress {
    canvas.queue {
        canvas.removeChild(blockComponent)
    }
}
```

`queue { ... }` откладывает выполнение до конца текущего event-prop pass'а.

### 7.4. Перепарентинг (move)

`removeChild` + `child` — единственный надёжный способ:

```kotlin
oldParent.removeChild(blockComponent)
newParent.child(blockComponent)
```

После этого позиция компонента сбрасывается, layout пересчитывается.

---

## 8. Обход дерева

`ParentComponent` предоставляет (фактические сигнатуры из owo-lib):

```java
void collectDescendants(ArrayList<UIComponent> into)              // accumulator!
void forEachDescendant(Consumer<UIComponent> action)
void forEachDescendantWhere(Consumer<UIComponent> action, Predicate<UIComponent> condition)
List<UIComponent> children()
```

> ⚠ `collectDescendants` принимает `ArrayList<UIComponent>` как **аккумулятор** (записывает в него) — это **не** filter-by-Class. Никакой `collectDescendants(MyClass::class.java)` не существует.

Удобный Kotlin-helper для фильтрации по типу:

```kotlin
inline fun <reified T : UIComponent> ParentComponent.descendantsOfType(): List<T> {
    val acc = ArrayList<UIComponent>()
    this.collectDescendants(acc)
    return acc.filterIsInstance<T>()
}
```

Использование:

```kotlin
// найти все блоки определённого типа
val allBoxes = root.descendantsOfType<BoxComponent>()

// собрать все DraggableContainer'ы для сериализации
val blocks = canvas.descendantsOfType<SpellBlockComponent>()
val spell = serializeSpell(blocks)
```

`children()` — только прямые дети. `forEachDescendant` — рекурсивно по всему поддереву.

---

## 9. Чисто кодовый Screen — без XML

Если хочешь обойтись без XML вообще, наследуй `BaseOwoScreen` напрямую:

```kotlin
import io.wispforest.owo.ui.base.BaseOwoScreen
import io.wispforest.owo.ui.container.Containers
import io.wispforest.owo.ui.component.Components
import io.wispforest.owo.ui.core.*

class CodeOnlyScreen :
    BaseOwoScreen<FlowLayout>() {

    override fun createAdapter(): OwoUIAdapter<FlowLayout> =
        OwoUIAdapter.create(this) { hSizing, vSizing ->
            UIContainers.verticalFlow(hSizing, vSizing)
                .child(UIComponents.label(TextComponent.literal("Hello, code-only world")))
                .surface(Surface.PANEL)
                .horizontalAlignment(HorizontalAlignment.CENTER)
                .verticalAlignment(VerticalAlignment.CENTER)
        }

    override fun build(rootComponent: FlowLayout) {
        // wiring (если нужен)
    }
}
```

`createAdapter()` — здесь строится дерево. `build()` — дополнительный wiring (опц.).

**Когда выбрать чисто-код:** UI генерируется полностью динамически (например, конструктор уровней) и шаблона почти нет. Для редактора заклинаний удобнее **гибридный паттерн** ([§10](#10-гибридный-паттерн)).

---

## 10. Гибридный паттерн

Lethe использует именно этот подход: **скелет в XML, наполнение в Kotlin**. Это даёт:

- Структуру layout'а видно с первого взгляда (XML декларативен).
- Dynamic-данные не зашиваются в XML.
- Дизайн меняется без перекомпиляции (live-reload XML).

### 10.1. Пример: палитра нодов из реестра

XML:

```xml
<!-- assets/lethe/owo_ui/spell_editor_model.xml -->
<owo-ui xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
        xsi:noNamespaceSchemaLocation="../../../../../../owo-ui.xsd">
    <components>
        <flow-layout direction="horizontal">
            <children>
                <scroll direction="vertical" id="palette">
                    <flow-layout direction="vertical">
                        <children/>          <!-- пусто; наполним из кода -->
                        <gap>2</gap>
                        <padding><all>4</all></padding>
                    </flow-layout>

                    <sizing>
                        <horizontal method="fill">20</horizontal>
                        <vertical   method="fill">100</vertical>
                    </sizing>
                </scroll>

                <flow-layout direction="vertical" id="canvas">
                    <children/>
                    <sizing>
                        <horizontal method="expand">60</horizontal>
                        <vertical   method="fill">100</vertical>
                    </sizing>
                    <surface><panel/></surface>
                </flow-layout>

                <flow-layout direction="vertical" id="inspector">
                    <children/>
                    <sizing>
                        <horizontal method="fill">20</horizontal>
                        <vertical   method="fill">100</vertical>
                    </sizing>
                    <surface><panel/></surface>
                </flow-layout>
            </children>

            <surface><vanilla-translucent/></surface>
        </flow-layout>
    </components>
</owo-ui>
```

Kotlin:

```kotlin
class SpellEditorScreen :
    BaseUIModelScreen<FlowLayout>(
        FlowLayout::class.java,
        DataSource.asset(Identifier.fromNamespaceAndPath("lethe", "spell_editor_model"))
    ) {

    override fun build(rootComponent: FlowLayout) {
        val paletteScroll = rootComponent.childById(ScrollContainer::class.java, "palette")
        val paletteFlow   = paletteScroll.child() as FlowLayout   // прямой ребёнок scroll'а

        // наполнение
        NodePhase.values().forEach { phase ->
            paletteFlow.child(buildPhaseHeader(phase))
            ModNodeTypes.byPhase(phase).forEach { nt ->
                paletteFlow.child(buildPaletteBlock(nt))
            }
        }

        val canvas = rootComponent.childById(FlowLayout::class.java, "canvas")
        // ... wiring drag-drop targets

        val inspector = rootComponent.childById(FlowLayout::class.java, "inspector")
        // ... default-state inspector
    }

    private fun buildPhaseHeader(phase: NodePhase): Component {
        return UIComponents.label(TextComponent.literal(phase.name))
            .color(phaseColor(phase))
            .shadow(true)
    }

    private fun buildPaletteBlock(nt: NodeType): Component {
        return UIContainers.horizontalFlow(Sizing.fill(100), Sizing.content())
            .child(UIComponents.box(Sizing.fixed(8), Sizing.fixed(8))
                .color(phaseColor(nt.phase))
                .fill(true))
            .child(UIComponents.label(TextComponent.literal(nt.id.substringAfter(":"))))
            .gap(4)
            .padding(Insets.of(2))
            .id("palette-${nt.id}")
            .cursorStyle(CursorStyle.HAND)
    }
}
```

### 10.2. Пример: inspector обновляется при выборе блока

```kotlin
private var selectedBlock: SpellBlockComponent? = null

private fun selectBlock(block: SpellBlockComponent) {
    selectedBlock = block
    val inspector = rootComponent.childById(FlowLayout::class.java, "inspector")
    inspector.clearChildren()

    inspector.child(UIComponents.label(TextComponent.literal("Selected: ${block.nodeType.id}"))
        .shadow(true))

    block.nodeType.parameters.forEach { param ->
        inspector.child(buildInspectorRow(param, block))
    }
}
```

`buildInspectorRow` создаёт строку «label + slider/text-box» для конкретного параметра ноды.

---

## 11. Регистрация и открытие экрана

Lethe уже регистрирует кейбинд в [`LetheClient.kt`](../../src/client/kotlin/com/dzero/lethe/client/LetheClient.kt). Структура такая:

```kotlin
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper
import net.minecraft.client.KeyBinding
import org.lwjgl.glfw.GLFW

object LetheClient : ClientModInitializer {
    override fun onInitializeClient() {
        val openSpellEditor = KeyBindingHelper.registerKeyBinding(
            KeyBinding(
                "key.lethe.spell_editor",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_G,
                "category.lethe.general"
            )
        )

        ClientTickEvents.END_CLIENT_TICK.register { client ->
            while (openSpellEditor.consumeClick()) {
                client.setScreen(SpellEditorScreen())
            }
        }
    }
}
```

`client.setScreen(screen)` — vanilla-метод. После него Minecraft вызывает `init()` экрана, который вызывает `BaseUIModelScreen.init()`, который парсит XML и вызывает `build()`.

### 11.1. Открыть из item'а (right-click → screen)

```kotlin
class SpellFocusItem(properties: Properties) : Item(properties) {
    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResultHolder<ItemStack> {
        if (level.isClientSide) {
            // на клиенте можно открыть UI напрямую
            Minecraft.getInstance().setScreen(SpellEditorScreen())
        }
        return InteractionResultHolder.success(player.getItemInHand(hand))
    }
}
```

### 11.2. Закрытие

```kotlin
override fun removed() {
    super.removed()
    saveCurrentSpell()    // например, сериализовать в DataComponent
}
```

`removed()` вызывается, когда экран закрывается (`Esc`, `setScreen(null)`, switch на другой экран).

---

## 12. Live-reload XML в dev

При разработке часто хочется править XML, не перезапуская мод.

```kotlin
class SpellEditorScreen :
    BaseUIModelScreen<FlowLayout>(
        FlowLayout::class.java,
        if (FabricLoader.getInstance().isDevelopmentEnvironment)
            DataSource.file(
                Path.of("run/owo_ui_dev/spell_editor_model.xml")
            )
        else
            DataSource.asset(
                Identifier.fromNamespaceAndPath("lethe", "spell_editor_model")
            )
    )
```

В dev — XML читается из файла на диске, переоткрытие экрана даст новую версию.

owo-lib также имеет команду `/owo ui-debug <namespace>:<id>` (если включена в dev), которая открывает экран с указанным XML и подсвечивает компоненты под курсором.

---

## Cross-links

- [02. XML reference](02-xml-reference.md) — XML-теги, на которых основаны эти Kotlin-фабрики
- [04. Templates](04-templates.md) — программное расширение шаблонов через `model.expandTemplate(...)`
- [05. Events and state](05-events-and-state.md) — что навешивать на компоненты, как писать handler'ы
- [07. Drag and drop](07-drag-and-drop.md) — как через builder chain собрать кастомный `DraggableContainer`-наследник

→ Следующий: [04. Templates](04-templates.md).
