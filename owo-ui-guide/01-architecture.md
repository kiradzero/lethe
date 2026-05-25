# 01. Архитектура owo-ui

← [README](README.md) | [02. XML reference →](02-xml-reference.md)

> **TL;DR.** owo-ui = декларативное UI-дерево из `Component`/`ParentComponent`-ов.
> Дерево либо строится из XML (наш случай), либо в коде. Жизненный цикл одного экрана:
> **load XML → inflate(space) → layout → draw → events → dismount**. На каждом кадре —
> draw + обработка событий. Layout пересчитывается только при изменении.

---

## 1.1. С высоты птичьего полёта

```
┌──────────────────────────────────────────────────────────────────┐
│                       Minecraft Screen                           │
│  (vanilla абстракция — открывается через client.setScreen(...))  │
└─────────────────────────┬────────────────────────────────────────┘
                          │ extends
                          ▼
┌──────────────────────────────────────────────────────────────────┐
│              BaseUIModelScreen<R extends ParentComponent>        │
│  • грузит XML по Identifier                                      │
│  • парсит в UIModel                                              │
│  • создаёт OwoUIAdapter                                          │
│  • вызывает build(rootComponent) — там пишется наша логика       │
└─────────────────────────┬────────────────────────────────────────┘
                          │ владеет
                          ▼
┌──────────────────────────────────────────────────────────────────┐
│                  ParentComponent (root, например FlowLayout)     │
│                                                                  │
│  ├── Component (label "Title")                                   │
│  ├── ParentComponent (FlowLayout horizontal)                     │
│  │     ├── Component (button)                                    │
│  │     └── Component (textBox)                                   │
│  └── ParentComponent (ScrollContainer)                           │
│        └── ParentComponent (FlowLayout vertical)                 │
│              ├── Component                                       │
│              └── Component                                       │
└──────────────────────────────────────────────────────────────────┘
```

Вся UI — это **дерево** из двух родов узлов:

- **`UIComponent`** — лист (label, button, textBox, item, sprite и т.д.)
- **`ParentUIComponent`** — узел с детьми (`FlowLayout`, `GridLayout`, `StackLayout`,
  `ScrollContainer`, `DraggableContainer`, `CollapsibleContainer`, `OverlayContainer`,
  `DropdownComponent`)

Каждый Component знает свой `parent()`, может вернуться к `root()`, и реагирует на события мыши/клавиатуры.

---

## 1.2. Pipeline: от XML-файла к интерактивному UI

```mermaid
flowchart TD
    A["XML файл<br/>assets/lethe/owo_ui/spell_editor_model.xml"] -->|UIModelLoader.get| B[UIModel]
    B -->|model.createAdapter Class, screen| C[OwoUIAdapter]
    C -->|adapter.rootComponent| D["RootComponent<br/>FlowLayout"]
    D -->|инстанцирует поддерево| E["Component tree<br/>FlowLayout, ButtonComponent, ..."]
    E -->|build rootComponent| F["build hook BaseUIModelScreen<br/>наш Kotlin-код:<br/>findChildById, subscribe events,<br/>заполнить динамически"]
    F --> G[Готовый интерактивный UI]
    G -->|render loop, каждый кадр| H["draw graphics, mouseX, mouseY, partialTick, delta"]
    G -->|каждое событие| I["Mouse/Key event<br/>hit-test → component.handler"]
```

### По шагам

1. **Загрузка ресурса.** При создании Screen вызывается конструктор `BaseUIModelScreen(R::class.java, DataSource.asset(Identifier("lethe", "spell_editor_model")))`. Под капотом `UIModelLoader` находит `assets/lethe/owo_ui/spell_editor_model.xml`, парсит как XML.

2. **Парсинг в UIModel.** Каждый XML-тег (`<flow-layout>`, `<button>`, ...) ищется в реестре `UIParsing.factories(Identifier)`. Зарегистрированные фабрики возвращают подготовленные `Element → UIComponent` функции. Атрибуты типа `<sizing>`, `<padding>` парсятся через утилиты `UIParsing.parseSizing`, `UIParsing.parseInsets` и т.д.

3. **Создание adapter.** `model.createAdapter(FlowLayout::class.java, this)` вызывается внутри `BaseUIModelScreen.init()`. Он:
   - Создаёт пустой root component нужного типа
   - Рекурсивно строит детей по XML
   - Применяет атрибуты (sizing, padding, surface...)
   - Заполняет внутренний `Map<String, UIComponent>` для быстрого `childById`

4. **Hook `build(root)`.** Здесь пишется **вся наша Kotlin-логика**. Берём компоненты по id и привязываем поведение:
   ```kotlin
   override fun build(rootComponent: FlowLayout) {
       rootComponent.childById(ButtonComponent::class.java, "save")
           .onPress { saveSpell() }
   }
   ```

5. **Render loop.** Minecraft вызывает `screen.render(...)` каждый кадр. `BaseUIModelScreen` делегирует на `OwoUIAdapter`, который:
   - Если изменились размеры окна / sizing — пересчитывает layout (`inflate(Size)`)
   - Рисует root component → root рекурсивно рисует детей

6. **Обработка событий.** Mouse-клик → `screen.mouseClicked(x, y, button)` → adapter находит самый глубокий компонент под курсором (`root.childAt(x, y)`) → пузырьковый вызов handler'ов от листа к корню. Подробно — в [05. События](05-events-and-state.md).

7. **Закрытие экрана.** `screen.removed()` → `adapter.dispose()` → корень и все дети вызывают `dismount(REMOVED)`. На этом этапе можно сохранять состояние в persistence (см. [08. Привязка к Spell](08-spell-data-binding.md)).

---

## 1.3. Жизненный цикл одного компонента

```mermaid
stateDiagram-v2
    [*] --> Created: factory или parseXML
    Created --> Mounted: parent.child append
    Mounted --> Inflated: parent.layout вызвал inflate space
    Inflated --> Drawn: render loop
    Drawn --> Drawn: каждый кадр
    Drawn --> Dismounted: parent.removeChild или screen close
    Dismounted --> [*]

    Inflated --> Inflated: мутация дерева<br/>or resize окна
    Drawn --> EventReceived: mouse/key event
    EventReceived --> Drawn: handler вернул bool
```

### Ключевые методы lifecycle

| Метод | Кем вызывается | Что делает |
|---|---|---|
| `inflate(Size space)` | parent.layout() | Считает свой размер на основании sizing и доступного `space` |
| `mount(parent, x, y)` | parent при добавлении | Привязывается к parent, запоминает позицию |
| `layout(Size space)` *(только у Parent)* | по необходимости | Раскладывает детей по координатам |
| `draw(graphics, mx, my, partialTicks, delta)` | render loop | Рисует себя (parent — потом детей) |
| `dismount(reason)` | parent.removeChild | Освобождает ресурсы |

`reason` бывает двух видов: `REMOVED` (окончательное удаление) и `LAYOUT_INFLATION`
(временное снятие при перерасчёте layout). Если хранишь подписки/таймеры — обращай
внимание на причину.

### Когда происходит relayout

Layout пересчитывается **лениво**, только когда:
- Изменился размер окна Minecraft
- Кто-то вызвал `child.sizing(...)`, `child.margins(...)`, `child.positioning(...)` → вверх по дереву уведомляется родитель через `onChildMutated(child)`
- Парент явно вызвал `child.inflate(...)` (редко)

В обычном flow ты **не вызываешь** `layout()` или `inflate()` руками. Вместо этого
меняй sizing/insets и owo-ui сам перерисует. Если меняешь дерево (добавляешь/удаляешь
детей) — этого тоже достаточно.

---

## 1.4. UIComponent vs ParentUIComponent — что есть на каждом уровне

### `UIComponent` (всё, что есть у листа)

```
┌─────────────────────────────────────────────────────────┐
│ UIComponent (interface)                                 │
├─────────────────────────────────────────────────────────┤
│ ▸ id() / id(String)                  — bind для XML     │
│ ▸ x(), y(), width(), height()        — текущая bbox     │
│ ▸ baseX(), baseY()                   — layout-позиция   │
│   (без drag-offset — у DraggableContainer отличается)   │
│ ▸ sizing(), margins(), positioning() — accessor + setter│
│ ▸ tooltip(Component / List)                             │
│ ▸ cursorStyle(CursorStyle)           — HAND, TEXT, ...  │
│ ▸ parent(), root()                   — навигация вверх  │
│ ▸ remove()                           — асинхр. удаление │
│ ▸ configure { ... }                  — inline conf      │
│                                                         │
│ EventSource accessors:                                  │
│ ▸ mouseDown()    — (click, doubled) → bool              │
│ ▸ mouseUp()      — (click) → bool                       │
│ ▸ mouseDrag()    — (click, dx, dy) → bool               │
│ ▸ mouseScroll()  — (mx, my, amount) → bool              │
│ ▸ mouseEnter() / mouseLeave() — () → void               │
│ ▸ keyPress()     — (key) → bool                         │
│ ▸ charTyped()    — (char) → bool                        │
│ ▸ focusGained() / focusLost()                           │
│                                                         │
│ Lifecycle (вызывается owo-ui, не нами):                 │
│ ▸ inflate(space), mount(parent,x,y),                    │
│   draw(...), dismount(reason)                           │
└─────────────────────────────────────────────────────────┘
```

### `ParentUIComponent extends UIComponent` (что добавляет parent)

```
┌─────────────────────────────────────────────────────────┐
│ ParentUIComponent (interface, extends UIComponent)      │
├─────────────────────────────────────────────────────────┤
│ ▸ children()                — List<UIComponent> (read)  │
│ ▸ child(UIComponent)        — добавить в конец          │
│ ▸ child(int idx, c)         — вставить на позицию       │
│ ▸ removeChild(c)            — удалить (синхронно)       │
│ ▸ clearChildren()           — почистить всё             │
│ ▸ childById(Class<T>, id)   — рекурс. поиск + cast     │
│ ▸ childAt(x, y)             — самый глубокий под точкой │
│                                                         │
│ ▸ padding(Insets)           — внутренний отступ         │
│ ▸ surface(Surface)          — фон                       │
│ ▸ horizontalAlignment(H)    — выравнивание детей        │
│ ▸ verticalAlignment(V)                                  │
│ ▸ allowOverflow(bool)       — пропускать выход за bbox  │
│                                                         │
│ ▸ queue(Runnable)           — отложить до конца кадра   │
│ ▸ forEachDescendant(act)    — обход поддерева           │
│ ▸ collectDescendants(list)  — flatten в плоский список  │
│                                                         │
│ ▸ onChildMutated(child)     — вызывается, когда дитя    │
│   изменило sizing/positioning, чтобы парент пересчитал  │
└─────────────────────────────────────────────────────────┘
```

> **Важно:** `child(...)` возвращает `this` (для chaining), но `removeChild()` тоже возвращает
> `this`. Не путай: первое — добавить, второе — удалить.

> **Совет:** При мутации дерева **во время** event handler'а (например, во время `mouseUp`)
> используй `parent.queue { ... }` — это отложит изменение до конца кадра и избежит
> ConcurrentModificationException. Подробно в [05](05-events-and-state.md).

---

## 1.5. Sizing — фундаментальный концепт

Все размеры в owo-ui считаются через **`Sizing`**. Один `Sizing` — это пара
`(Method, value)`. Метод задаёт стратегию, value — параметр стратегии.

| Метод | Что значит | Пример |
|---|---|---|
| `Sizing.fixed(N)` | Точно N пикселей. Игнорирует context | `Sizing.fixed(50)` — 50px |
| `Sizing.content()` или `content(P)` | Размер по содержимому, опц. + P пикселей padding | `Sizing.content(5)` — обхватить детей + 5px |
| `Sizing.fill(%)` | % от **всего доступного** места парента (default 100) | `Sizing.fill(50)` — половина ширины родителя |
| `Sizing.expand(%)` | % от **остатка** после расчёта siblings (default 100) | Один компонент с `expand(100)` рядом с `content()` — забирает всё, что осталось |

Разница `fill` vs `expand`:

```
Parent width = 100px, gap = 0
Сценарий A: [content "Foo" (~30px)] [fill(100)]
  → fill берёт ВСЁ — 100px, и наезжает на "Foo" → overflow

Сценарий B: [content "Foo" (~30px)] [expand(100)]
  → expand берёт остаток — 70px (после content)
```

`expand` правильнее использовать в большинстве layout'ов, когда хочешь "оставшееся место".

Sizing задаётся отдельно по горизонтали и вертикали:
```kotlin
component.sizing(Sizing.fill(100), Sizing.content())
//                горизонталь        вертикаль
```

В XML:
```xml
<sizing>
    <horizontal method="fill">100</horizontal>
    <vertical method="content"/>
</sizing>
```

Полный визуальный разбор — в [02. XML reference § sizing](02-xml-reference.md#sizing).

---

## 1.6. Insets, Surface, Positioning — кратко

Эти три понятия часто путают. Запомни:

| Понятие | Где живёт | Пример |
|---|---|---|
| **`margins`** (Insets) | Снаружи компонента, толкает sibling-ов | `<margins><all>5</all></margins>` |
| **`padding`** (Insets) | Внутри родителя, отодвигает детей от своих границ | `<padding><horizontal>10</horizontal></padding>` |
| **`surface`** (Surface) | Background-renderer (panel, blur, color, outline) родителя | `<surface><panel dark="true"/></surface>` |
| **`positioning`** (Positioning) | Где именно компонент находится — **переопределяет** layout родителя | `<positioning type="relative">50,50</positioning>` |
| **`alignment`** (`horizontal-alignment` / `vertical-alignment`) | Куда родитель прижимает детей в свободном месте | `<horizontal-alignment>center</horizontal-alignment>` |

Подробно — в [02. XML reference](02-xml-reference.md) и [06. Layout cookbook](06-layout-cookbook.md).

---

## 1.7. Когда использовать что (classic vs braid widget)

owo-lib содержит две независимых UI-системы. Краткое сравнение:

| Аспект | Classic owo-ui (`io.wispforest.owo.ui.*`) | Braid widget (`io.wispforest.owo.braid.*`) |
|---|---|---|
| Стиль | Декларативный XML + Kotlin для wiring | Pure-code (`StatelessWidget` / `StatefulWidget`) |
| Аналогия | Android XML + findViewById | Flutter / React |
| Layout | Атрибуты XML (`sizing`, `padding`, `flow-layout`...) | Виджеты (`Center`, `Padding`, `Flex`, `Sized`...) |
| Stateful поведение | Через подписки (event sources) | Через `setState` + `WidgetState` lifecycle |
| Live-reload XML | ✅ Через `DataSource.file(...)` | ❌ |
| Автодополнение в IDE | ✅ Через XSD | ✅ Native Kotlin/Java types |
| Boilerplate | Меньше для статичных layout'ов | Больше |
| Гибкость для сложных динамичных UI | Средняя (надо мутировать дерево вручную) | Высокая (rebuild через setState) |
| Используется в Lethe | ✅ **Да** | ❌ Нет |

### Почему Lethe = classic API

- Layout редактора в основном **статичен** (3 колонки фиксированы), динамика только в нодах canvas
- Live-reload XML быстрее итераций
- Меньше Kotlin-кода в репо → проще для нового мейнтейнера
- Подписки и мутация дерева достаточно для drag-n-drop

Если когда-то редактор станет очень динамичным (множество перерисовок, сложный state) — можно
рассмотреть переход на braid widget API. Но пока — нет смысла усложнять.

---

## 1.8. Структура thirdparty/owo-lib (для глубокого ныряния)

Если нужно посмотреть исходники любого класса — вот карта:

```
thirdparty/owo-lib/src/main/java/io/wispforest/owo/ui/
├── core/                        ← интерфейсы и value-классы
│   ├── UIComponent.java         (~657 строк, главный интерфейс)
│   ├── ParentUIComponent.java   (~334 строк)
│   ├── Sizing.java              (~435)
│   ├── Insets.java              (record)
│   ├── Positioning.java         (~132)
│   ├── Surface.java             (~153)
│   ├── Color.java               (record)
│   ├── HorizontalAlignment.java
│   ├── VerticalAlignment.java
│   ├── CursorStyle.java
│   └── OwoUIDrawContext.java    ← обёртка GuiGraphics для UI
│
├── component/                   ← все листовые компоненты
│   ├── UIComponents.java        (factory)
│   ├── LabelComponent.java
│   ├── ButtonComponent.java
│   ├── TextBoxComponent.java
│   ├── TextAreaComponent.java
│   ├── CheckboxComponent.java
│   ├── SmallCheckboxComponent.java
│   ├── SliderComponent.java
│   ├── DiscreteSliderComponent.java
│   ├── SlimSliderComponent.java
│   ├── ColorPickerComponent.java
│   ├── BoxComponent.java        (цветной прямоугольник)
│   ├── ItemComponent.java       (Minecraft ItemStack)
│   ├── BlockComponent.java
│   ├── EntityComponent.java
│   ├── SpriteComponent.java
│   ├── TextureComponent.java
│   ├── DropdownComponent.java
│   └── SpacerComponent.java
│
├── container/                   ← все контейнеры
│   ├── UIContainers.java        (factory)
│   ├── FlowLayout.java          (vertical/horizontal/ltr-text)
│   ├── GridLayout.java
│   ├── StackLayout.java         (overlay z-stack)
│   ├── ScrollContainer.java
│   ├── DraggableContainer.java  ← всего 99 строк, разбираем в 07
│   ├── CollapsibleContainer.java
│   ├── OverlayContainer.java
│   └── WrappingParentUIComponent.java  (база для draggable/scroll)
│
├── parsing/                     ← XML pipeline
│   ├── UIModel.java             (~350)
│   ├── UIModelLoader.java
│   ├── UIParsing.java           (атомарные парсеры)
│   └── IncompatibleUIModelException.java
│
├── base/
│   └── BaseUIModelScreen.java   ← наш базовый класс
│
└── event/                       ← интерфейсы 10 типов событий
    ├── MouseDown.java
    ├── MouseUp.java
    ├── MouseDrag.java
    ├── MouseScroll.java
    ├── MouseEnter.java
    ├── MouseLeave.java
    ├── KeyPress.java
    ├── CharTyped.java
    ├── FocusGained.java
    └── FocusLost.java
```

Все эти файлы — read-only references. **Не модифицировать**.

---

## 1.9. Что у нас уже есть в проекте

| Файл | Что в нём | Размер |
|---|---|---|
| [LetheClient.kt](../../src/client/kotlin/com/dzero/lethe/client/LetheClient.kt) | Регистрирует клавишу `G`, открывает `ExampleScreen` | 34 строки |
| [ExampleScreen.kt](../../src/client/kotlin/com/dzero/lethe/client/gui/ExampleScreen.kt) | Минимальный `BaseUIModelScreen<FlowLayout>`. Грузит `lethe:my_ui_model` | 19 строк |
| [my_ui_model.xml](../../src/main/resources/assets/lethe/owo_ui/my_ui_model.xml) | Демо: кнопка по центру, blur background | 36 строк |
| [spell_editor_model.xml](../../src/main/resources/assets/lethe/owo_ui/spell_editor_model.xml) | Заготовка: только горизонтальный scroll | 15 строк |

Стартовая точка для walkthrough — [ExampleScreen.kt](../../src/client/kotlin/com/dzero/lethe/client/gui/ExampleScreen.kt).
Его mental model:

1. Конструктор: `BaseUIModelScreen<FlowLayout>(FlowLayout::class.java, DataSource.asset(Identifier.fromNamespaceAndPath("lethe", "my_ui_model")))`
   - `<FlowLayout>` — тип root компонента, должен совпадать с корнем XML (`<flow-layout>`)
   - `DataSource.asset(...)` — загрузка из ресурсов мода
   - `Identifier("lethe", "my_ui_model")` — путь к `assets/lethe/owo_ui/my_ui_model.xml` (расширение и папка добавляются автоматически)

2. `build(rootComponent: FlowLayout)`:
   - Вызывается ровно один раз после загрузки и парсинга XML
   - `rootComponent` — это уже инстанцированный root с детьми из XML
   - Здесь делаем `childById(...)` и привязываем поведение

```kotlin
// ExampleScreen.kt (текущий код, для контекста)
class ExampleScreen :
    BaseUIModelScreen<FlowLayout>(
        FlowLayout::class.java,
        DataSource.asset(Identifier.fromNamespaceAndPath("lethe", "my_ui_model"))
    ) {
  override fun build(rootComponent: FlowLayout) {
    rootComponent.childById(ButtonComponent::class.java, "the-button").onPress {
        println("click!")
    }
  }
}
```

Этот паттерн мы расширим в [09. Walkthrough](09-spell-editor-walkthrough.md) до полноценного редактора.

---

## 1.10. Дальше

→ [02. XML reference](02-xml-reference.md) — справочник всех XML-тегов и атрибутов.
→ [03. Code API](03-code-api.md) — Kotlin-факториз, builder-чейны, мутация дерева.

← [README](README.md) | [02. XML reference →](02-xml-reference.md)
