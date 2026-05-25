# Гайд по owo-lib для Spell Editor

Подробное руководство по использованию **owo-lib** для построения GUI в моде **Lethe**.
Финальная цель — Scratch-подобный редактор заклинаний с drag-n-drop, auto-attach, тремя колонками
(палитра / конструктор / инспектор) и сохранением графа в JSON.

> **TL;DR:** Прочитай [01-architecture.md](01-architecture.md), затем сразу прыгай в
> [09-spell-editor-walkthrough.md](09-spell-editor-walkthrough.md). Возвращайся к остальным
> разделам по мере необходимости.

---

## Что такое owo-lib и какой её API мы используем

`owo-lib` — библиотека от **Wisp Forest**, расширяющая Minecraft. Содержит config-систему,
particle-helpers, network-helpers, **owo-ui** (декларативный UI-фреймворк) и многое другое.
В этом гайде нас интересует только UI-часть.

В ветке `braid-ui` библиотека содержит **два независимых UI API** — будь внимателен:

| API | Пакет | Стиль | Использует ли Lethe |
|---|---|---|---|
| **Classic owo-ui** | `io.wispforest.owo.ui.*` | XML + Java/Kotlin wiring (как Android XML) | **✅ Да** |
| **Braid widget** | `io.wispforest.owo.braid.*` | Pure-code (`StatelessWidget` / `StatefulWidget`, как Flutter) | ❌ Нет |

В проекте Lethe мы пишем классический API. Это значит:

- **Layout** описываем декларативно в XML, лежащем в `assets/lethe/owo_ui/*.xml`
- **Логику** (обработку кликов, заполнение списков, drag-n-drop) пишем в Kotlin
- Между ними — мост `BaseUIModelScreen<R>` с методом `build(rootComponent)` и `rootComponent.childById(Class, "id")`

Этот стиль удобен потому что:
- Layout легко редактировать без перекомпиляции (даже live-reload в dev)
- Дизайнерская часть (XML) изолирована от программной (Kotlin) — меньше merge-конфликтов
- Готов XSD для автодополнения в IDE

> **Замечание про braid widget API.** Мы не запрещаем его использовать в будущем — он
> мощнее для динамических UI и лучше работает со state. Но классический API проще, и его
> хватает для редактора заклинаний. Сравнение API см. в [01-architecture.md](01-architecture.md#когда-использовать-что).

---

## Оглавление

| # | Раздел | О чём | Когда читать |
|---|---|---|---|
| 📖 | [README.md](README.md) | Этот файл | Сейчас |
| 1 | [Архитектура](01-architecture.md) | Как устроен owo-ui: жизненный цикл, дерево компонентов, pipeline парсинга | **Прочитать первым** |
| 2 | [XML reference](02-xml-reference.md) | Полный справочник тегов, атрибутов, surface, sizing, positioning | Как справочник, по необходимости |
| 3 | [Code API](03-code-api.md) | Kotlin-факториз `UIContainers` / `Components`, `BaseUIModelScreen`, `childById`, мутация дерева | После архитектуры |
| 4 | [Templates](04-templates.md) | XML-шаблоны с `{{params}}` и `<template-child>` для DRY | Когда XML начнёт повторяться |
| 5 | [События и state](05-events-and-state.md) | Mouse/Keyboard/Focus events, propagation, фокус, мутация дерева во время handler'а | Перед drag-n-drop |
| 6 | [Layout cookbook](06-layout-cookbook.md) | 6 готовых рецептов: 3 колонки, toolbar, scrollable, modal, tabs, адаптивный grid | Перед walkthrough |
| 7 | [Drag-and-drop](07-drag-and-drop.md) ⭐ | Полный разбор `DraggableContainer` + ручная реализация Scratch-стайл snap/auto-attach | **Критический раздел** |
| 8 | [Привязка к Spell](08-spell-data-binding.md) | Двусторонний мост UI ↔ `Spell`, сериализация в JSON / DataComponent / NBT | Перед walkthrough |
| 9 | [Walkthrough редактора](09-spell-editor-walkthrough.md) | Пошаговая сборка финального редактора начиная с текущего состояния проекта | **Главное** |
| 10 | [Troubleshooting](10-troubleshooting.md) | Типичные ошибки и их фиксы | Когда что-то не работает |

---

## Дорожные карты по сценариям

Не нужно читать всё подряд. Выбери свой маршрут:

### Сценарий 1: «Я только хочу понять, как устроен наш Example Screen»
1. [01-architecture.md](01-architecture.md) — обзор pipeline и lifecycle
2. [02-xml-reference.md § flow-layout, § button, § surface](02-xml-reference.md) — теги в `my_ui_model.xml`
3. [03-code-api.md § BaseUIModelScreen](03-code-api.md#baseuimodelscreen) — что делает `ExampleScreen.build()`

### Сценарий 2: «Я хочу добавить новый экран с формой»
1. [01-architecture.md](01-architecture.md)
2. [06-layout-cookbook.md § рецепт 2 (toolbar+content+status)](06-layout-cookbook.md)
3. [03-code-api.md § Components factory](03-code-api.md) — TextBox, Checkbox, Slider
4. [05-events-and-state.md § component-specific events](05-events-and-state.md)

### Сценарий 3: «Я делаю Spell Editor с drag-n-drop» ⭐ (главный сценарий проекта)
1. [01-architecture.md](01-architecture.md)
2. [03-code-api.md](03-code-api.md) — особенно раздел про мутацию дерева
3. [05-events-and-state.md](05-events-and-state.md) — без этого drag не работает
4. [06-layout-cookbook.md § рецепт 1 (3 колонки)](06-layout-cookbook.md)
5. [07-drag-and-drop.md](07-drag-and-drop.md) — полностью
6. [08-spell-data-binding.md](08-spell-data-binding.md)
7. [09-spell-editor-walkthrough.md](09-spell-editor-walkthrough.md) — собрать всё вместе

### Сценарий 4: «Мой XML не работает / странный layout»
- Сразу в [10-troubleshooting.md](10-troubleshooting.md)
- Если не нашёл — уточни в [02-xml-reference.md](02-xml-reference.md) и [01-architecture.md § layout pipeline](01-architecture.md)

### Сценарий 5: «Я хочу свой кастомный Component»
1. [01-architecture.md § UIComponent vs ParentUIComponent](01-architecture.md)
2. [05-events-and-state.md](05-events-and-state.md) — отрисовка и обработка событий
3. [07-drag-and-drop.md § кастомный SpellBlockComponent](07-drag-and-drop.md) — пример наследника `DraggableContainer`

---

## Глоссарий

| Термин | Что это |
|---|---|
| **Component** | Базовая UI-сущность (label, button, контейнер). Реализует интерфейс `UIComponent` |
| **ParentComponent** | Component, который содержит детей (`FlowLayout`, `GridLayout`, `StackLayout`, `ScrollContainer`, `DraggableContainer`). Реализует `ParentUIComponent` |
| **Container** | Синоним ParentComponent. `io.wispforest.owo.ui.container.*` |
| **Surface** | Background-renderer для контейнера (panel, blur, outline, flat color и т.д.). Можно цеплять цепочкой |
| **Sizing** | Описание того, как компонент рассчитывает свой размер. Четыре метода: `fixed(N)`, `content()`, `fill(%)`, `expand(%)` |
| **Insets** | Прямоугольный отступ (top/bottom/left/right). Используется для `padding` (внутри) и `margins` (снаружи) |
| **Positioning** | Где компонент находится. Три типа: `absolute(x,y)`, `relative(%, %)`, `layout()` (default — следует layout родителя) |
| **Alignment** | Куда выравнивать **детей внутри родителя** (`horizontal-alignment`, `vertical-alignment`). Не путать с **text alignment** в Label |
| **id** | Атрибут XML-элемента, через который Kotlin находит конкретный экземпляр компонента (`root.childById(Class, "id")`) |
| **Template** | Переиспользуемый XML-фрагмент с параметрами `{{name}}` и плейсхолдерами `<template-child>` |
| **forehead** | "Лоб" `DraggableContainer` — верхняя полоска (10px по умолчанию), за которую можно тащить. Кликом по содержимому ниже forehead — drag не сработает |
| **Anchor** | (Наш проектный термин) Точка соединения между блоками для Scratch-style auto-attach. У каждого блока — bottom-anchor для следующего блока в фазе |
| **Phase** | Один из 5 этапов исполнения заклинания: TRIGGER → CONDITION → EFFECT → TARGET → TERMINATION ([NodePhase.kt](../../src/main/kotlin/com/dzero/lethe/spell/NodePhase.kt)) |
| **NodeType** | Описание одного "блока" заклинания (например `lethe:fire_damage`). Зарегистрирован в [ModNodeTypes](../../src/main/kotlin/com/dzero/lethe/spell/NodeType.kt) |
| **SpellNode** | Экземпляр блока в графе заклинания: `{id, type, params, inputs}` ([Spell.kt:10](../../src/main/kotlin/com/dzero/lethe/spell/Spell.kt)) |
| **Spell** | Граф из `SpellNode`-ов с именем. Сериализуется через `Spell.CODEC` |
| **DataComponent** | Vanilla-механизм для хранения данных на ItemStack (заменил NBT-теги в 1.20.5+) |

---

## Карта проекта (UI-related)

```
lethe/
├── src/
│   ├── main/
│   │   ├── kotlin/com/dzero/lethe/
│   │   │   └── spell/                       ← модель данных, переиспользуется UI
│   │   │       ├── NodePhase.kt
│   │   │       ├── NodeType.kt              (ModNodeTypes — реестр всех нодов)
│   │   │       ├── Spell.kt                 (Spell + SpellNode + CODEC)
│   │   │       └── SpellRuntime.kt
│   │   └── resources/
│   │       ├── fabric.mod.json
│   │       └── assets/lethe/
│   │           └── owo_ui/                  ← все наши XML
│   │               ├── my_ui_model.xml      (ExampleScreen — заглушка с кнопкой)
│   │               └── spell_editor_model.xml  (заготовка под редактор)
│   ├── client/
│   │   ├── kotlin/com/dzero/lethe/client/
│   │   │   ├── LetheClient.kt              ← keybinding G → ExampleScreen
│   │   │   └── gui/
│   │   │       ├── ExampleScreen.kt         ← пример BaseUIModelScreen
│   │   │       └── SpellEditorScreen.kt     ← (будет создан в walkthrough)
│   │   └── ...
│
└── thirdparty/owo-lib/                      ← read-only исходники owo-lib
    ├── owo-ui.xsd                           ← XSD-схема для XML
    └── src/
        ├── main/java/io/wispforest/owo/
        │   └── ui/                          ← classic API (мы используем)
        │       ├── core/
        │       │   ├── UIComponent.java
        │       │   ├── ParentUIComponent.java
        │       │   ├── Sizing.java
        │       │   ├── Insets.java
        │       │   ├── Surface.java
        │       │   └── ...
        │       ├── component/                (label, button, textbox и т.д.)
        │       ├── container/                (FlowLayout, GridLayout, DraggableContainer и т.д.)
        │       ├── parsing/                  (UIModel, UIModelLoader)
        │       └── base/
        │           └── BaseUIModelScreen.java
        └── testmod/                          ← примеры (uwu/owo_ui/config.xml — самый сложный)
```

---

## Как читать примеры кода

В гайде встречаются три вида примеров:

- 🔷 **XML-блоки** — кладутся в `src/main/resources/assets/lethe/owo_ui/*.xml`
- 🔶 **Kotlin-блоки** — наша логика, в `src/client/kotlin/com/dzero/lethe/client/gui/*.kt`
- ⚪ **Java-блоки** — фрагменты исходников owo-lib, для иллюстрации того, как библиотека работает изнутри. Не копировать в проект.

Все примеры протестированы на mental review (синтаксис, импорты, сигнатуры). Если что-то не
компилируется — открой [10-troubleshooting.md](10-troubleshooting.md) или сообщи.

---

## Версии

Этот гайд написан под:

- **Minecraft** 26.1.2
- **Fabric Loader** 0.19.1
- **owo-lib** 0.13.0+26.1 (ветка `braid-ui` / `26.1`)
- **Kotlin** 2.3.20
- **Java** 25 (JVM target)

См. [build.gradle.kts](../../build.gradle.kts) и [gradle.properties](../../gradle.properties) — там зафиксированы все версии.

---

## Что дальше

→ Начни с **[01-architecture.md](01-architecture.md)**.
