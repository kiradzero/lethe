# План: Подробный гайд по owo-lib для построения Spell Editor

## Context

Lethe — мод про "магический язык", где заклинания собираются как Scratch-блоки в DAG из 5 фаз: **TRIGGER → CONDITION → EFFECT → TARGET → TERMINATION** ([ROADMAP.md](ROADMAP.md), [concept.md](concept.md)).

Текущее состояние:
- Backend готов: [Spell.kt](src/main/kotlin/com/dzero/lethe/spell/Spell.kt), [NodeType.kt](src/main/kotlin/com/dzero/lethe/spell/NodeType.kt), `Spell.CODEC` для сериализации
- UI: только заглушка [ExampleScreen.kt:13](src/client/kotlin/com/dzero/lethe/client/gui/ExampleScreen.kt) с `BaseUIModelScreen<FlowLayout>`, открывается на клавишу `G` ([LetheClient.kt:22](src/client/kotlin/com/dzero/lethe/client/LetheClient.kt))
- Заглушка XML: [my_ui_model.xml](src/main/resources/assets/lethe/owo_ui/my_ui_model.xml), [spell_editor_model.xml](src/main/resources/assets/lethe/owo_ui/spell_editor_model.xml)

ROADMAP Phase 3 — UI: Scratch-стайл редактор с drag-n-drop. Цель этого гайда — дать разработчику (пользователю) полную базу знаний, чтобы построить такой редактор поверх **классического owo-ui API** (не braid-widget API, который тоже есть в этой ветке но не используется проектом).

Желаемый layout: **3 колонки** — палитра нодов слева, конструктор посередине, инспектор справа. Drag-n-drop с auto-attach (как в Scratch) — родная owo-lib не предоставляет snap, нужно строить поверх `DraggableContainer`. Структура графа сохраняется через готовый `Spell.CODEC` в JSON / DataComponent предмета.

## Ключевые технические находки (для гайда)

| Находка | Файл | Влияние на гайд |
|---|---|---|
| Проект использует **классический** owo-ui XML API (`io.wispforest.owo.ui.*`), а не braid-widget API (`io.wispforest.owo.braid.*`) | [ExampleScreen.kt](src/client/kotlin/com/dzero/lethe/client/gui/ExampleScreen.kt) | Гайд фокусируется на classic API |
| XSD определяет `<draggable>` с `forehead-size` (10px по умолчанию) | [owo-ui.xsd:812-824](C:/Users/Maks/Desktop/lethe/thirdparty/owo-lib/owo-ui.xsd) | Можно использовать в XML и через `UIContainers.draggable(...)` |
| `DraggableContainer` реализует **только drag**, без snap/auto-attach | `thirdparty/owo-lib/src/main/java/io/wispforest/owo/ui/container/DraggableContainer.java` (99 строк, всё в гайде) | Snap нужно реализовать вручную: subscribe `mouseUp`, проверка расстояния до anchor-точек, reparent через `removeChild`/`child` |
| Event API: `component.mouseDown().subscribe((click, doubled) -> bool)`, return `true` = consume | `io.wispforest.owo.ui.event.*` | Документировать сигнатуры всех 10 типов событий |
| `BaseUIModelScreen<R>` загружает XML, `build(rootComponent)` для wiring; `root.childById(Class, "id")` для получения компонентов | `io.wispforest.owo.ui.base.BaseUIModelScreen` | Это паттерн "XML for layout + Kotlin for logic", нужно показать как делается auto-fill |
| Templates: `<template name="...">{{param}}</template>`, `<template-child id="...">` для детей-плейсхолдеров, поддержка nested templates | testmod/uwu/owo_ui/config.xml (полный пример с 7 templates) | Раздел про reuse XML-фрагментов |
| Sizing methods: `fixed`, `content`, `fill` (% от родителя), `expand` (% от остатка) | `io.wispforest.owo.ui.core.Sizing` | Нужны иллюстрации различий |
| Surface composition: можно цеплять несколько (`<panel/><outline>...</outline>`) — рисуются по очереди | XSD `owo-ui-surface` | Полезно для подсветки активного блока |
| `Spell.CODEC` уже готов — сериализация графа в Map (через RecordCodecBuilder) → JSON через `JsonOps.INSTANCE` | [Spell.kt:27-41](src/main/kotlin/com/dzero/lethe/spell/Spell.kt) | Раздел про persistence показывает мост UI → Spell |

## Структура гайда (multi-file)

Все файлы пишутся в **`docs/owo-ui-guide/`** в worktree (попадут в ветку через коммит).

```
docs/owo-ui-guide/
├── README.md                          # Точка входа: TOC, навигация, обзор
├── 01-architecture.md                 # Как устроен owo-ui: Component/ParentComponent/Surface/Sizing
├── 02-xml-reference.md                # Полный справочник XML-тегов с примерами и ASCII-превью
├── 03-code-api.md                     # Kotlin API: UIContainers, Components, BaseUIModelScreen lifecycle
├── 04-templates.md                    # XML templates, {{params}}, template-child, nested
├── 05-events-and-state.md             # Mouse/Keyboard/Focus events, propagation, mutation tree at runtime
├── 06-layout-cookbook.md              # Готовые рецепты: 3-column, sidebar+content, cards, scrollable lists
├── 07-drag-and-drop.md                # DraggableContainer + ручная реализация Scratch-like snap/auto-attach
├── 08-spell-data-binding.md           # Spell ↔ UI: load Spell в UI, save UI в Spell, persistence (NBT, JSON, DataComponent)
├── 09-spell-editor-walkthrough.md     # Пошаговая сборка редактора: каждый файл, каждое изменение
└── 10-troubleshooting.md              # Типичные ошибки, отладка layout, парсинг XML
```

### Что в каждом файле

#### `README.md` (~200 строк)
- Краткое введение: что такое owo-ui, чем braid отличается от classic, что используем мы
- Полное оглавление со ссылками
- "Дорожная карта" чтения по сценариям ("я хочу сделать кнопку", "я хочу drag-n-drop", "я хочу свой компонент")
- Глоссарий терминов (Component, Surface, Sizing, Insets, Positioning, Anchor)
- Карта проекта: какие файлы Lethe относятся к UI и как они связаны

#### `01-architecture.md` (~400 строк)
- Диаграмма: Screen → BaseUIModelScreen → root Container → дерево Components
- Pipeline: XML файл → UIModel → OwoUIAdapter → инстанс компонентов в памяти → render loop
- Жизненный цикл: load → inflate(space) → mount(parent, x, y) → layout → draw → dismount
- `UIComponent` vs `ParentUIComponent`: что есть на каждом уровне
- Почему "classic" API хорош для нашего случая (XML декларация + Kotlin для логики)
- Когда использовать braid widget API (опциональный код-фёрст пайплайн) — сравнение в таблице

#### `02-xml-reference.md` (~600 строк) — **самый большой**
- Заголовочная декларация `<owo-ui>` со схемой
- Полная таблица всех элементов (24 компонента + 6 контейнеров) с описанием и ссылкой на XSD строки
- Для каждого:
  - Сигнатура XML
  - Все атрибуты и под-элементы
  - Минимальный пример
  - ASCII-превью результата
- Sizing system (fixed/content/fill/expand) с **визуальными схемами** для каждого режима
- Insets (margins/padding) с диаграммой "коробки"
- Positioning (absolute/relative/layout) с координатными схемами
- Surface композиция и каталог (panel, blur, tiled, outline, flat и т.д.)
- Color: hex и 16 named colors
- Cursor styles
- Tooltips
- Cross-link на разделы 03 (Kotlin) и 04 (templates)

#### `03-code-api.md` (~500 строк)
- `BaseUIModelScreen<RootType>` — конструкторы, `DataSource.asset()`, `DataSource.file()` (debug live-reload)
- `build(rootComponent)` — где делать wiring
- `rootComponent.childById(Class<T>, "id")` — паттерн bind
- `UIContainers.*` factory: `verticalFlow`, `horizontalFlow`, `grid`, `stack`, `verticalScroll`, `draggable`, `collapsible`, `overlay`
- `Components.*` factory: button, label, textBox, textArea, item, entity, slider, и т.д.
- Builder chain: `.sizing()`, `.margins()`, `.padding()`, `.surface()`, `.tooltip()`, `.id()`
- Динамическая мутация дерева: `parent.child(c)`, `parent.removeChild(c)`, `parent.clearChildren()`, `parent.queue(...)` (отложенные операции)
- `forEachDescendant`, `collectDescendants` — обход
- Comparison: pure-XML vs pure-Kotlin vs гибрид (Lethe — гибрид)
- Pattern "auto-fill": XML описывает скелет, Kotlin наполняет данными в `build()` (с примером — палитра нодов из `ModNodeTypes.getByPhase(...)`)

#### `04-templates.md` (~300 строк)
- Зачем нужны templates (DRY, переиспользование скинов компонентов)
- Синтаксис: `<templates>...<template name="..."/></templates>`
- Параметры `{{name}}` (substitution в text и attributes)
- `<template-child id="...">` — слоты для детей
- Nested templates (template вызывает template)
- Runtime expansion из Kotlin: `model.expandTemplate(Class, "name", paramsMap)`
- Использование для палитры блоков: один template `<spell-block-template>` параметризованный по `node-type` / `phase-color`
- Полный пример из `config.xml` testmod c разбором

#### `05-events-and-state.md` (~400 строк)
- Полная таблица 10 типов событий: `MouseDown/Up/Drag/Scroll/Enter/Leave`, `KeyPress`, `CharTyped`, `FocusGained/Lost`
- Сигнатуры handler'ов и semantics return value (true = consume)
- Pattern: `component.mouseDown().subscribe((click, doubled) -> { ... return true; })`
- Бабблинг событий вверх по дереву и как его остановить
- Focus chain: `canFocus(FocusSource)`, `requestFocusInRoot()`
- Динамические изменения дерева во время события (через `parent.queue { }`)
- Component-specific события: `ButtonComponent.onPress`, `TextBoxComponent.onChanged`, `CheckboxComponent.onChanged`, `SliderComponent.onChanged`
- Anti-patterns (мутация во время draw, утечки subscribe)

#### `06-layout-cookbook.md` (~400 строк)
- Рецепт 1: **3-column layout** (palette / canvas / inspector) — XML + диаграмма + код
- Рецепт 2: Toolbar сверху + content + status bar снизу
- Рецепт 3: Scrollable список с searchable header (на основе `config.xml`)
- Рецепт 4: Modal popup поверх (через `OverlayContainer`)
- Рецепт 5: Tabs/cards через StackLayout с переключением видимости
- Рецепт 6: Адаптивный grid (отзывается на resize окна)
- Каждый рецепт: XML, Kotlin wiring, ASCII-превью, объяснение sizing решений

#### `07-drag-and-drop.md` (~500 строк) — **критический раздел**
- Как работает `DraggableContainer` под капотом — полный разбор source (99 строк)
- Концепция "forehead" (drag handle сверху)
- baseX/baseY vs xOffset/yOffset
- XML-объявление через `<draggable forehead-size="...">`
- Code: `UIContainers.draggable(h, v, child).foreheadSize(N)`
- **Ручная реализация Scratch-like auto-attach**:
  - Архитектура: каждый блок — `DraggableContainer<FlowLayout>` или кастомный subclass
  - Anchor-точки: bottom-edge для phase-flow, right-edge для inline-args
  - Subscribe на `mouseUp`: вычислить ближайший anchor по евклидовому расстоянию
  - Если расстояние < threshold (~15px): `oldParent.removeChild(this)` → `targetAnchor.parent.child(N, this)` → reset offset
  - Проверка совместимости фаз (TRIGGER может присоединить только CONDITION/EFFECT, не TRIGGER)
  - Визуальная подсветка целевого anchor через временный `Surface.outline(...)`
- Drag from palette: при `mouseDown` на элементе палитры — клонировать, переключить parent на canvas, продолжить drag
- Полный код кастомного `SpellBlockComponent` (наследник `DraggableContainer<FlowLayout>`)
- Cross-link на раздел 08 (как при snap обновлять Spell-модель)

#### `08-spell-data-binding.md` (~400 строк)
- Архитектура моста: UI tree (DraggableContainer hierarchy) ↔ Spell data class (List<SpellNode>)
- Метод `serialize(rootCanvas: FlowLayout): Spell` — обход UI, генерация SpellNode по `block.nodeType.id` + рекурсия по children для `inputs`
- Метод `deserialize(spell: Spell, rootCanvas: FlowLayout)` — построение UI дерева из Spell, восстановление positions
- ID generation: stable per-block UUID, не теряются при reorder
- JSON через `Spell.CODEC`:
  ```kotlin
  val json = Spell.CODEC.encodeStart(JsonOps.INSTANCE, spell).result().get()
  ```
- Persistence options:
  - **DataComponent на предмете** (рекомендуемый Phase 2 ROADMAP) — пример `SpellDataComponents.SPELL_COMPONENT`
  - Файл в world save (через `LevelResource`)
  - Player attached data (через AttachmentType)
- Сетевая синхронизация: ServerboundSavePacket с CODEC.codec → ByteBuf
- Двусторонний flow: открыть UI → load из Item → edit → on-close save обратно
- Тестовый снимок Spell в JSON-формате (как будет выглядеть)

#### `09-spell-editor-walkthrough.md` (~600 строк)
Пошаговая сборка финального редактора, начиная с текущего состояния проекта:

- **Шаг 0**: Что уже есть (ExampleScreen, my_ui_model.xml, spell_editor_model.xml-заглушка)
- **Шаг 1**: Создать `SpellEditorScreen.kt` (наследник `BaseUIModelScreen<FlowLayout>`)
- **Шаг 2**: Расширить `spell_editor_model.xml` до 3-column скелета
- **Шаг 3**: Перепривязать клавишу G → `SpellEditorScreen()` (или новая клавиша, оставить G на пример)
- **Шаг 4**: Создать `SpellBlockComponent.kt` — базовый блок (label + цвет фазы + drag)
- **Шаг 5**: Заполнить левую колонку (палитру) автоматически из `ModNodeTypes.getByPhase(phase)`
- **Шаг 6**: Реализовать drag из палитры → клонирование на canvas
- **Шаг 7**: Реализовать snap/auto-attach в canvas
- **Шаг 8**: Заполнить правую колонку (инспектор) — обновление при выделении блока
- **Шаг 9**: Сериализация: при закрытии экрана собрать `Spell` и сохранить
- **Шаг 10**: Тест end-to-end: открыть → собрать заклинание → закрыть → переоткрыть → проверить что граф восстановился

Каждый шаг: что меняем, новый код, объяснение, ASCII-скриншот ожидаемого результата

#### `10-troubleshooting.md` (~250 строк)
- "Layout не помещается / overflows": проверить sizing chain, `allow-overflow`
- "Children не выравниваются": разница `horizontal-alignment` (alignment children в parent) vs `horizontal-text-alignment` (alignment текста в Label)
- "id не находится": разница `id` (data-attribute) и тегов; `IncompatibleUIModelException`
- "XML не парсится": валидация по XSD в IDE; типичные ошибки (неверный enum, missing `<children>`)
- "Drag conflicts с child events": forehead-size = 0 ломает drag, понимание childAt()
- "Component не отрисовывается": дитя без сайзинга (`content` падает в 0×0 при пустом)
- "FlowLayout с `vertical` и `fill` height: дети растягиваются" — поведение fill/expand
- "BaseUIModelScreen.build не вызывается": проверить `Identifier` пути к XML
- Live-reload XML через `DataSource.file(...)` в dev (`/owo ui-debug` команда?)
- Логирование: где включается debug owo-ui

## Иллюстрации в гайде

Поскольку в md нельзя встроить картинки (без отдельной генерации), используем:
- **ASCII-диаграммы** для layout (рамки + надписи)
- **Mermaid-диаграммы** в fenced ```mermaid``` блоках для архитектуры/pipeline (рендерятся в GitHub/VSCode preview)
- **Таблицы** для сравнений
- **Фрагменты кода** с подсветкой синтаксиса (kotlin/xml/java)
- **Cross-links** между файлами через relative paths

Пример ASCII (раздел 06):
```
+--------------+----------------------+--------------+
|              |                      |              |
|   PALETTE    |       CANVAS         |  INSPECTOR   |
|              |                      |              |
|  [TRIGGER]   |   [ATTACK]──────┐    |  Selected:   |
|  [CONDITION] |   ┌─[IF_NIGHT]─┘     |  ATTACK      |
|  [EFFECT]    |   └─[FIRE_DAM]      |              |
|  [TARGET]    |     [SELF]──┐       |  Damage: 5   |
|  [TERMIN.]   |             │       |  Radius: 2   |
|              |   [ONCE]────┘       |              |
+--------------+----------------------+--------------+
```

## Порядок написания

Один файл = одна итерация. После ExitPlanMode:

1. `README.md` — навигационный каркас (~10 мин)
2. `01-architecture.md` — фундамент знаний
3. `02-xml-reference.md` — самый объёмный, может потребовать разбивки на несколько проходов (одна итерация = один раздел)
4. `03-code-api.md`
5. `04-templates.md`
6. `05-events-and-state.md`
7. `06-layout-cookbook.md`
8. `07-drag-and-drop.md` — критический, со снипетами кастомного класса
9. `08-spell-data-binding.md`
10. `09-spell-editor-walkthrough.md`
11. `10-troubleshooting.md`

После каждого файла отчитываюсь о прогрессе. Если объём ответа большой — делаю файл в 2-3 итерации (написать первую половину, потом дописать через `Edit`).

## Файлы, на которые гайд будет ссылаться

### В проекте (для cross-links)
- [src/client/kotlin/com/dzero/lethe/client/LetheClient.kt](src/client/kotlin/com/dzero/lethe/client/LetheClient.kt) — keybinding G
- [src/client/kotlin/com/dzero/lethe/client/gui/ExampleScreen.kt](src/client/kotlin/com/dzero/lethe/client/gui/ExampleScreen.kt) — текущий screen
- [src/main/resources/assets/lethe/owo_ui/my_ui_model.xml](src/main/resources/assets/lethe/owo_ui/my_ui_model.xml) — пример XML
- [src/main/resources/assets/lethe/owo_ui/spell_editor_model.xml](src/main/resources/assets/lethe/owo_ui/spell_editor_model.xml) — заготовка под расширение
- [src/main/kotlin/com/dzero/lethe/spell/Spell.kt](src/main/kotlin/com/dzero/lethe/spell/Spell.kt) — модель данных
- [src/main/kotlin/com/dzero/lethe/spell/NodeType.kt](src/main/kotlin/com/dzero/lethe/spell/NodeType.kt) — реестр нодов

### В библиотеке (для глубокого понимания)
- `C:/Users/Maks/Desktop/lethe/thirdparty/owo-lib/owo-ui.xsd` — XSD схема
- `thirdparty/owo-lib/src/main/java/io/wispforest/owo/ui/core/UIComponent.java`
- `thirdparty/owo-lib/src/main/java/io/wispforest/owo/ui/core/ParentUIComponent.java`
- `thirdparty/owo-lib/src/main/java/io/wispforest/owo/ui/core/Sizing.java`
- `thirdparty/owo-lib/src/main/java/io/wispforest/owo/ui/container/DraggableContainer.java`
- `thirdparty/owo-lib/src/main/java/io/wispforest/owo/ui/container/UIContainers.java`
- `thirdparty/owo-lib/src/main/java/io/wispforest/owo/ui/container/FlowLayout.java`
- `thirdparty/owo-lib/src/main/java/io/wispforest/owo/ui/component/UIComponents.java`
- `thirdparty/owo-lib/src/main/java/io/wispforest/owo/ui/base/BaseUIModelScreen.java`
- `thirdparty/owo-lib/src/main/java/io/wispforest/owo/ui/parsing/UIModel.java`
- `thirdparty/owo-lib/src/testmod/resources/assets/uwu/owo_ui/config.xml` — образец сложного XML
- `thirdparty/owo-lib/src/testmod/resources/assets/uwu/owo_ui/smol_components.xml` — образец компонентов

## Verification (как проверить готовность гайда)

После написания всех файлов:
1. Прочитать `README.md` и пройти по всем cross-links — все ли ведут в реально существующие разделы
2. Прочитать `09-spell-editor-walkthrough.md` от начала до конца — реализуемо ли это поэтапно, не отсылая на ненаписанные разделы
3. Проверить, что каждый XML-снипет валиден по XSD (имена тегов, атрибуты)
4. Проверить, что каждый Kotlin-снипет компилируется в проектной среде (правильные импорты, сигнатуры actually exist)
5. Никаких "TODO", "позже допишем" — только готовые материалы

## Что НЕ входит в гайд (out of scope)

- Установка owo-lib в Gradle (уже сделано в [build.gradle.kts](build.gradle.kts))
- Базовый Minecraft modding (Fabric, mixin, registries) — предполагается известным
- Kotlin syntax — предполагается известным
- Документация braid widget API (новая ветка с StatelessWidget/StatefulWidget) — упоминается только в сравнении, проект её не использует

## Что я НЕ буду делать в этой задаче

Сам редактор НЕ реализуется в коде проекта — только описывается в гайде (раздел 09 — пошаговая инструкция, по которой пользователь или будущая итерация смогут построить editor). Если пользователь захочет, чтобы я после написания гайда сразу реализовал editor — это будет следующая задача.
