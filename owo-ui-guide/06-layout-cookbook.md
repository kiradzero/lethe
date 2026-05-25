# 06. Layout cookbook — готовые рецепты

> Практические **рецепты-каркасы** для типичных layout'ов. Каждый рецепт — это полный XML + Kotlin-обвязка + ASCII-превью + объяснение sizing-решений. Скопируй и адаптируй.

## Оглавление

1. [Рецепт 1: 3-column layout (palette / canvas / inspector)](#рецепт-1-3-column-layout)
2. [Рецепт 2: Toolbar + content + status bar](#рецепт-2-toolbar--content--status-bar)
3. [Рецепт 3: Scrollable список с searchable header](#рецепт-3-scrollable-список-с-searchable-header)
4. [Рецепт 4: Modal popup поверх через OverlayContainer](#рецепт-4-modal-popup-поверх)
5. [Рецепт 5: Tabs / переключение видимости через StackLayout](#рецепт-5-tabs--переключение-видимости)
6. [Рецепт 6: Адаптивная grid-палитра](#рецепт-6-адаптивная-grid-палитра)

---

## Рецепт 1: 3-column layout

**Цель:** ровно три колонки. Левая — палитра (фиксированная ширина в %), центральная — canvas (расширяется на всё свободное), правая — inspector (фиксированная ширина в %). Высота — 100%.

### XML

```xml
<owo-ui xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
        xsi:noNamespaceSchemaLocation="../../../../../../owo-ui.xsd">
    <components>
        <flow-layout direction="horizontal" id="root">
            <children>

                <flow-layout direction="vertical" id="palette-column">
                    <children/>           <!-- наполнится из Kotlin -->
                    <padding><all>4</all></padding>
                    <surface><panel/></surface>
                    <sizing>
                        <horizontal method="fill">20</horizontal>
                        <vertical   method="fill">100</vertical>
                    </sizing>
                </flow-layout>

                <scroll direction="both" id="canvas-scroll">
                    <flow-layout direction="vertical" id="canvas">
                        <children/>
                        <padding><all>10</all></padding>
                    </flow-layout>

                    <sizing>
                        <horizontal method="expand">100</horizontal>
                        <vertical   method="fill">100</vertical>
                    </sizing>

                    <surface><panel dark="true"/></surface>
                </scroll>

                <flow-layout direction="vertical" id="inspector-column">
                    <children/>
                    <padding><all>4</all></padding>
                    <surface><panel/></surface>
                    <sizing>
                        <horizontal method="fill">25</horizontal>
                        <vertical   method="fill">100</vertical>
                    </sizing>
                </flow-layout>

            </children>

            <sizing>
                <horizontal method="fill">100</horizontal>
                <vertical   method="fill">100</vertical>
            </sizing>
        </flow-layout>
    </components>
</owo-ui>
```

### Kotlin

```kotlin
class SpellEditorScreen :
    BaseUIModelScreen<FlowLayout>(
        FlowLayout::class.java,
        DataSource.asset(Identifier.fromNamespaceAndPath("lethe", "spell_editor_model"))
    ) {

    override fun build(root: FlowLayout) {
        val palette  = root.childById(FlowLayout::class.java, "palette-column")
        val canvas   = root.childById(FlowLayout::class.java, "canvas")
        val inspector = root.childById(FlowLayout::class.java, "inspector-column")

        populatePalette(palette)
        setupCanvas(canvas)
        bindInspectorDefault(inspector)
    }
}
```

### ASCII

```
┌────────────┬───────────────────────────┬──────────────────┐
│ palette    │   canvas                  │  inspector       │
│ 20%        │   expand (всё остальное) │   25%            │
│            │                           │                  │
│ [TRIGGER]  │   [drag blocks here]      │  Selected: ...   │
│ [HOLD]     │                           │                  │
│ [ATTACK]   │                           │  Damage:  5      │
│ ...        │                           │  Radius:  2      │
│            │                           │                  │
│            │                           │  [Save]          │
└────────────┴───────────────────────────┴──────────────────┘
```

### Почему такой sizing

- `palette` использует `fill 20` — 20% от родителя (root). Не зависит от того, сколько детей.
- `canvas-scroll` — `expand 100` — занимает **весь остаток** свободной ширины. Если убрать палитру/inspector, canvas раздуется.
- `inspector` — `fill 25` — 25% от родителя.

`fill 20 + fill 25 = 45%`, остальное (~55%) уходит на `expand`-канвас.

> Если использовать `fill` для canvas вместо `expand`, придётся вручную вычислять `100 - 20 - 25 = 55` — менее устойчиво к изменениям. `expand` адаптируется автоматически.

---

## Рецепт 2: Toolbar + content + status bar

**Цель:** сверху — узкая горизонтальная панель с кнопками, под ней — основная область контента, в самом низу — узкая полоса со статусом.

### XML

```xml
<flow-layout direction="vertical">
    <children>

        <flow-layout direction="horizontal" id="toolbar">
            <children>
                <button id="new-btn"><text>New</text></button>
                <button id="open-btn"><text>Open</text></button>
                <button id="save-btn"><text>Save</text></button>
                <spacer percent="100"/>
                <button id="settings-btn"><text>⚙</text></button>
            </children>

            <gap>4</gap>
            <padding><horizontal>5</horizontal><vertical>2</vertical></padding>
            <surface><panel/></surface>
            <sizing>
                <horizontal method="fill">100</horizontal>
                <vertical   method="fixed">22</vertical>
            </sizing>
        </flow-layout>

        <flow-layout direction="horizontal" id="content">
            <children/>
            <sizing>
                <horizontal method="fill">100</horizontal>
                <vertical   method="expand">100</vertical>
            </sizing>
            <surface><panel dark="true"/></surface>
        </flow-layout>

        <flow-layout direction="horizontal" id="status-bar">
            <children>
                <label id="status-text"><text>Ready</text></label>
                <spacer percent="100"/>
                <label id="cursor-pos"><text>0, 0</text></label>
            </children>

            <padding><horizontal>5</horizontal></padding>
            <vertical-alignment>center</vertical-alignment>
            <surface><flat>#80000000</flat></surface>
            <sizing>
                <horizontal method="fill">100</horizontal>
                <vertical   method="fixed">12</vertical>
            </sizing>
        </flow-layout>

    </children>

    <sizing>
        <horizontal method="fill">100</horizontal>
        <vertical   method="fill">100</vertical>
    </sizing>
</flow-layout>
```

### ASCII

```
┌──────────────────────────────────────────────────────┐
│ [New] [Open] [Save]                              [⚙]│  ← fixed 22
├──────────────────────────────────────────────────────┤
│                                                      │
│                  content (expand)                    │
│                                                      │
│                                                      │
├──────────────────────────────────────────────────────┤
│ Ready                                       0, 0    │  ← fixed 12
└──────────────────────────────────────────────────────┘
```

### Идея

Sandwich: `fixed` сверху и снизу + `expand` посередине. Spacer'ы в горизонтальных рядах разводят элементы по краям.

---

## Рецепт 3: Scrollable список с searchable header

**Цель:** сверху — поле поиска, под ним — прокручиваемый список элементов. Поиск фильтрует.

### XML

```xml
<flow-layout direction="vertical">
    <children>

        <flow-layout direction="horizontal" id="search-bar">
            <children>
                <text-box id="search-field">
                    <show-background>false</show-background>
                    <max-length>32</max-length>
                    <sizing>
                        <horizontal method="fill">80</horizontal>
                        <vertical   method="fixed">12</vertical>
                    </sizing>
                </text-box>
                <label id="match-count"><text>0/0</text></label>
            </children>

            <gap>4</gap>
            <padding><all>3</all></padding>
            <vertical-alignment>center</vertical-alignment>
            <surface><vanilla-translucent/></surface>

            <sizing>
                <horizontal method="fill">100</horizontal>
                <vertical   method="content">3</vertical>
            </sizing>
        </flow-layout>

        <scroll direction="vertical" id="list-scroll">
            <flow-layout direction="vertical" id="item-list">
                <children/>           <!-- наполнится из Kotlin -->
                <gap>2</gap>
                <padding><all>4</all></padding>
            </flow-layout>

            <scrollbar-thiccness>4</scrollbar-thiccness>
            <sizing>
                <horizontal method="fill">100</horizontal>
                <vertical   method="expand">100</vertical>
            </sizing>
            <surface><panel/></surface>
        </scroll>

    </children>

    <sizing>
        <horizontal method="fixed">200</horizontal>
        <vertical   method="fill">100</vertical>
    </sizing>
</flow-layout>
```

### Kotlin (фильтрация)

```kotlin
override fun build(root: FlowLayout) {
    val search    = root.childById(TextBoxComponent::class.java, "search-field")
    val list      = root.childById(FlowLayout::class.java, "item-list")
    val matchCount = root.childById(LabelComponent::class.java, "match-count")

    val allItems = ModNodeTypes.all().map { nt -> nt to buildPaletteEntry(nt) }
    allItems.forEach { (_, entry) -> list.child(entry) }

    fun applyFilter(query: String) {
        val q = query.lowercase()
        var visible = 0
        allItems.forEach { (nt, entry) ->
            val match = q.isBlank() || nt.id.lowercase().contains(q)
            entry.positioning(if (match) Positioning.layout() else Positioning.absolute(-9999, -9999))
            if (match) visible++
        }
        matchCount.text(TextComponent.literal("$visible/${allItems.size}"))
    }

    applyFilter("")
    search.onChanged().subscribe(::applyFilter)
}
```

> «Прятать» элемент через `Positioning.absolute(-9999, -9999)` — простой и быстрый способ. Альтернатива — `removeChild` + повторный `child` при возврате (медленнее, но «честнее»).

---

## Рецепт 4: Modal popup поверх

**Цель:** показать модальное окно поверх всего экрана с затемнением фона.

### Через `OverlayContainer` (программно)

```kotlin
import io.wispforest.owo.ui.container.Containers
import io.wispforest.owo.ui.container.OverlayContainer

private fun showConfirmDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit
) {
    val popup = UIContainers.verticalFlow(Sizing.fixed(220), Sizing.content())
        .child(UIComponents.label(TextComponent.literal(title)).shadow(true))
        .child(UIComponents.label(TextComponent.literal(message)))
        .child(
            UIContainers.horizontalFlow(Sizing.fill(100), Sizing.content())
                .child(UIComponents.button(TextComponent.literal("Cancel")) { btn ->
                    overlay.remove()
                })
                .child(UIComponents.spacer(100))
                .child(UIComponents.button(TextComponent.literal("OK")) { btn ->
                    onConfirm()
                    overlay.remove()
                })
                .verticalAlignment(VerticalAlignment.CENTER)
        )
        .gap(6)
        .padding(Insets.of(8))
        .surface(Surface.PANEL)
        .horizontalAlignment(HorizontalAlignment.CENTER)

    val overlay = OverlayContainer(popup)
    root.child(overlay)
}
```

`OverlayContainer` сам отрисовывает затенение и блокирует клики по нижележащему контенту. `overlay.remove()` убирает его из дерева.

### XML-вариант (только разметка popup'а, открывать всё равно из кода)

XSD не описывает `<overlay>` как тег — в XML описывают сам popup, потом в Kotlin оборачивают в `OverlayContainer`:

```xml
<templates>
    <template name="confirm-dialog">
        <flow-layout direction="vertical">
            <children>
                <label><text>{{title}}</text><shadow>true</shadow></label>
                <label><text>{{message}}</text></label>
                <flow-layout direction="horizontal">
                    <children>
                        <button id="cancel-btn"><text>Cancel</text></button>
                        <spacer percent="100"/>
                        <button id="confirm-btn"><text>OK</text></button>
                    </children>
                </flow-layout>
            </children>

            <gap>6</gap>
            <padding><all>8</all></padding>
            <surface><panel/></surface>
            <sizing>
                <horizontal method="fixed">220</horizontal>
            </sizing>
        </flow-layout>
    </template>
</templates>
```

```kotlin
val dialog = model.expandTemplate(
    FlowLayout::class.java, "confirm-dialog",
    mapOf("title" to "Delete spell", "message" to "Are you sure?")
)
val overlay = OverlayContainer(dialog)
dialog.childById(ButtonComponent::class.java, "cancel-btn").onPress { overlay.remove() }
dialog.childById(ButtonComponent::class.java, "confirm-btn").onPress {
    deleteSpell()
    overlay.remove()
}
root.child(overlay)
```

---

## Рецепт 5: Tabs / переключение видимости

owo-ui не имеет «Tabs»-компонента из коробки. Подход: `<stack-layout>` с несколькими «панелями», где видна только одна. Кнопки в шапке переключают.

### XML

```xml
<flow-layout direction="vertical">
    <children>

        <flow-layout direction="horizontal" id="tab-headers">
            <children>
                <button id="tab-trigger"><text>TRIGGER</text></button>
                <button id="tab-condition"><text>CONDITION</text></button>
                <button id="tab-effect"><text>EFFECT</text></button>
            </children>
            <gap>2</gap>
            <padding><all>3</all></padding>
        </flow-layout>

        <stack-layout id="tab-content">
            <children>
                <flow-layout direction="vertical" id="panel-trigger">
                    <children/>
                    <sizing>
                        <horizontal method="fill">100</horizontal>
                        <vertical   method="fill">100</vertical>
                    </sizing>
                </flow-layout>
                <flow-layout direction="vertical" id="panel-condition">
                    <children/>
                    <positioning type="absolute">-9999,-9999</positioning>
                </flow-layout>
                <flow-layout direction="vertical" id="panel-effect">
                    <children/>
                    <positioning type="absolute">-9999,-9999</positioning>
                </flow-layout>
            </children>

            <sizing>
                <horizontal method="fill">100</horizontal>
                <vertical   method="expand">100</vertical>
            </sizing>
        </stack-layout>

    </children>
</flow-layout>
```

### Kotlin

```kotlin
override fun build(root: FlowLayout) {
    val panels = mapOf(
        "trigger"   to root.childById(FlowLayout::class.java, "panel-trigger"),
        "condition" to root.childById(FlowLayout::class.java, "panel-condition"),
        "effect"    to root.childById(FlowLayout::class.java, "panel-effect"),
    )

    fun showOnly(active: String) {
        panels.forEach { (key, panel) ->
            panel.positioning(
                if (key == active) Positioning.layout()
                else Positioning.absolute(-9999, -9999)
            )
        }
    }

    showOnly("trigger")

    root.childById(ButtonComponent::class.java, "tab-trigger").onPress { showOnly("trigger") }
    root.childById(ButtonComponent::class.java, "tab-condition").onPress { showOnly("condition") }
    root.childById(ButtonComponent::class.java, "tab-effect").onPress { showOnly("effect") }
}
```

> Альтернатива — `panel.remove()` / `panel.child()` с реальным удалением и пересозданием. Проще через positioning, но если в скрытых панелях — тяжёлые компоненты (entity preview, текстуры), их можно действительно убирать.

---

## Рецепт 6: Адаптивная grid-палитра

**Цель:** палитра нодов в виде сетки — кол-во столбцов адаптируется к ширине окна.

owo-ui `<grid-layout>` требует **фиксированных** rows/columns, поэтому реализуется через `flow-layout direction="ltr-text-flow"` — он сам переносит детей на следующую строку, когда ширины не хватает.

### XML

```xml
<scroll direction="vertical" id="palette-scroll">
    <flow-layout direction="ltr-text-flow" id="palette-grid">
        <children/>
        <gap>4</gap>
        <padding><all>4</all></padding>
    </flow-layout>

    <sizing>
        <horizontal method="fill">100</horizontal>
        <vertical   method="fill">100</vertical>
    </sizing>
    <surface><panel/></surface>
</scroll>
```

### Kotlin (заполнение «карточек»-блоков)

```kotlin
override fun build(root: FlowLayout) {
    val grid = root.childById(FlowLayout::class.java, "palette-grid")

    ModNodeTypes.all().forEach { nt ->
        val card = UIContainers.verticalFlow(Sizing.fixed(48), Sizing.fixed(48))
            .child(UIComponents.box(Sizing.fill(100), Sizing.fill(40))
                .color(phaseColor(nt.phase))
                .fill(true))
            .child(UIComponents.label(TextComponent.literal(nt.id))
                .horizontalTextAlignment(HorizontalAlignment.CENTER))
            .surface(Surface.PANEL)
            .padding(Insets.of(2))
            .id("palette-${nt.id}")
            .cursorStyle(CursorStyle.HAND)

        grid.child(card)
    }
}
```

### ASCII

При узкой ширине (3 колонки):
```
┌────┬────┬────┐
│ T1 │ T2 │ T3 │
├────┼────┼────┘
│ T4 │ T5 │
└────┴────┘
```

При широкой (6 колонок):
```
┌────┬────┬────┬────┬────┬────┐
│ T1 │ T2 │ T3 │ T4 │ T5 │ T6 │
└────┴────┴────┴────┴────┴────┘
```

### Идея

`ltr-text-flow` ведёт себя как inline-блоки в HTML: дети ставятся в строку, переносясь на новую при недостатке места. Это даёт «адаптивную сетку» без явного rows/columns.

---

## Cross-links

- [02. XML reference](02-xml-reference.md) — детальный справочник тегов, использованных в этих рецептах
- [03. Code API](03-code-api.md) — Kotlin-фабрики (`Containers`, `Components`, `Sizing`, `Surface`)
- [04. Templates](04-templates.md) — как переиспользовать рецепты через шаблоны
- [09. Spell editor walkthrough](09-spell-editor-walkthrough.md) — комбинация рецептов 1, 3 и 5 в одном экране

→ Следующий: [07. Drag and drop](07-drag-and-drop.md).
