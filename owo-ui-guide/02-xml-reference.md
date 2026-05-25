# 02. XML Reference — полный справочник тегов и атрибутов

> Этот раздел — **основная справка** по XML-формату owo-ui. Структура построена по схеме [`owo-ui.xsd`](../../thirdparty/owo-lib/owo-ui.xsd) (843 строки). Используй его как опорную точку, когда пишешь любой `*.xml` в `assets/<modid>/owo_ui/`.

## Оглавление

1. [Корневая декларация](#1-корневая-декларация)
2. [Категории элементов](#2-категории-элементов)
3. [Sizing — система размеров](#3-sizing--система-размеров)
4. [Insets — margins и padding](#4-insets--margins-и-padding)
5. [Positioning — позиционирование](#5-positioning--позиционирование)
6. [Surface — фоны и обводки](#6-surface--фоны-и-обводки)
7. [Color — цвет](#7-color--цвет)
8. [Alignment, cursor, tooltip — общие свойства](#8-alignment-cursor-tooltip--общие-свойства)
9. [Леф-компоненты (24 штуки)](#9-леф-компоненты)
10. [Контейнеры (6 типов)](#10-контейнеры)
11. [Templates — шаблоны](#11-templates--шаблоны)
12. [Атрибут `id`](#12-атрибут-id)

---

## 1. Корневая декларация

Любой owo-ui XML начинается так:

```xml
<owo-ui xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
        xsi:noNamespaceSchemaLocation="../../../../../../owo-ui.xsd">
    <components>
        <!-- ровно один root-компонент -->
    </components>
    <templates>
        <!-- 0..N шаблонов (опционально) -->
    </templates>
</owo-ui>
```

> Путь в `noNamespaceSchemaLocation` — относительный, до файла [`owo-ui.xsd`](../../thirdparty/owo-lib/owo-ui.xsd). IDE (IntelliJ/VS Code) использует его для автодополнения и проверки. Кол-во `../` зависит от глубины вложения; для `src/main/resources/assets/lethe/owo_ui/foo.xml` это будет `../../../../../thirdparty/owo-lib/owo-ui.xsd` — но проще скопировать XSD в корень `assets/<modid>/owo_ui/` и указать `owo-ui.xsd`.

| Элемент | Обязателен? | Что содержит |
|---|---|---|
| `<owo-ui>` | да | корень |
| `<components>` | нет (но без него экран пуст) | **ровно один** root-компонент |
| `<templates>` | нет | список `<template name="...">` (см. [§11](#11-templates--шаблоны)) |

**Один root.** В `<components>` помещается **только один** компонент верхнего уровня — обычно `<flow-layout>`, потому что он растягивается на весь экран и держит детей. Если положишь два — XSD выдаст ошибку.

XSD-источник: [строки 7-36](../../thirdparty/owo-lib/owo-ui.xsd).

---

## 2. Категории элементов

Все теги делятся на три класса.

### 2.1. Леф-компоненты (24 шт.)

Не имеют детей в смысле owo-ui (могут иметь внутренние под-элементы вроде `<text>` или `<color>`, но не `<children>`). Выводят сами себя: текст, картинка, поле ввода, чекбокс.

```
label   button   textured-button   box   text-box   text-area
entity  slider   discrete-slider   checkbox  small-checkbox
item    block    sprite   texture   slim-slider  spacer
color-picker  dropdown
```

`dropdown` формально расширяет `parentComponentProps` и может содержать `<entries>` с под-элементами, но владеет ими через свой собственный механизм — его нельзя вкладывать произвольно как `<flow-layout>`.

### 2.2. Контейнеры (6 шт.)

Имеют дочерние компоненты. Для большинства — обязателен `<children>`-блок.

| Тег | Что делает | Дети |
|---|---|---|
| `<flow-layout>` | поток в одну ось (vertical / horizontal / ltr-text-flow) | через `<children>` (0..N) |
| `<grid-layout>` | сетка `rows × columns` с фиксированными ячейками | через `<children>` (≤ rows·columns) |
| `<stack-layout>` | дети накладываются друг на друга в одной точке | через `<children>` (0..N) |
| `<scroll>` | прокрутка по одной оси | **один** ребёнок (без `<children>`-обёртки) |
| `<draggable>` | перетаскивание мышью; есть «лоб» для захвата | **один** ребёнок (без `<children>`-обёртки) |
| `<collapsible>` | разворачиваемый блок с заголовком | через `<children>` (0..N) |

> Внимание: у `<scroll>` и `<draggable>` ребёнок задаётся как **прямой вложенный тег**, без `<children>`-обёртки. У остальных контейнеров — через явный `<children>`.

### 2.3. Шаблоны и `<template>`

`<template name="X"/>` внутри `<components>` или `<children>` подставляет XML-фрагмент, описанный в `<templates>`. Подробнее в [§11](#11-templates--шаблоны).

---

## 3. Sizing — система размеров

Самая важная подсистема. От неё зависит, во что превратится твой layout. Полная XSD-сигнатура — [строки 134-163](../../thirdparty/owo-lib/owo-ui.xsd).

### 3.1. XML-форма

```xml
<sizing>
    <horizontal method="fixed">120</horizontal>
    <vertical   method="fill">100</vertical>
</sizing>
```

`method` обязателен. Содержимое тега — целое число (трактовка зависит от `method`).

Можно объявить только одну ось — другая останется в дефолте (`content`).

### 3.2. Четыре метода

| `method` | Значение | Поведение |
|---|---|---|
| `content` | padding в пикселях | размер по содержимому + N px паддинга. **Дефолт.** |
| `fixed` | пиксели | фиксированное значение, не зависит от детей и родителя |
| `fill` | проценты (0–100) | N% от **доступного места в родителе** (после padding'а родителя) |
| `expand` | проценты (0–100) | доля от **остатка** свободного места после `fixed`/`content`-братьев |

### 3.3. Различие `fill` vs `expand` — визуально

Родитель `<flow-layout direction="horizontal">` шириной 300 px содержит трёх детей.

**Случай A — `fill`:**

```xml
<flow-layout direction="horizontal">
    <children>
        <box><sizing><horizontal method="fixed">100</horizontal></sizing></box>
        <box><sizing><horizontal method="fill">50</horizontal></sizing></box>
        <box><sizing><horizontal method="fill">50</horizontal></sizing></box>
    </children>
</flow-layout>
```

```
Родитель = 300 px
┌─────────────[100]───────────┬─[fill 50% = 150]───┬─[fill 50% = 150]───┐
│   FIXED 100                  │  150                │  150                │ → переполнение!
└──────────────────────────────┴─────────────────────┴─────────────────────┘
```

`fill` берёт N% от **родителя**, не зная про братьев. Сумма выходит 100 + 150 + 150 = 400 — переполнение.

**Случай B — `expand`:**

```xml
<flow-layout direction="horizontal">
    <children>
        <box><sizing><horizontal method="fixed">100</horizontal></sizing></box>
        <box><sizing><horizontal method="expand">50</horizontal></sizing></box>
        <box><sizing><horizontal method="expand">50</horizontal></sizing></box>
    </children>
</flow-layout>
```

```
Родитель = 300 px, остаток после fixed = 200 px
┌─────[100]─────┬───[expand 50% = 100]───┬───[expand 50% = 100]───┐
│  FIXED         │  100                    │  100                    │
└────────────────┴─────────────────────────┴─────────────────────────┘
```

`expand` делит **остаток** пропорционально весам.

### 3.4. Когда что использовать

| Хочу | Метод |
|---|---|
| Точно знаю размер в пикселях | `fixed` |
| Размер «по содержимому» с воздухом | `content` |
| Колонка занимает половину окна | `fill` (50%) |
| Несколько колонок делят остаток | `expand` (с весами) |
| Растянуть на родителя целиком | `fill` (100%) |

### 3.5. Дефолт

Если `<sizing>` не задан или ось не указана — компонент использует `content` с нулевым паддингом. Для пустых контейнеров это означает **0×0** — частая причина «компонент не виден».

---

## 4. Insets — margins и padding

XSD: [строки 84-103](../../thirdparty/owo-lib/owo-ui.xsd).

```xml
<margins>
    <all>5</all>          <!-- одинаково на всех 4 сторонах -->
</margins>

<padding>
    <horizontal>10</horizontal>  <!-- left + right -->
    <vertical>4</vertical>       <!-- top + bottom -->
</padding>

<padding>
    <top>2</top>
    <right>8</right>
    <bottom>2</bottom>
    <left>8</left>
</padding>
```

Доступные ключи (значения — целые px):

```
top  bottom  left  right  horizontal  vertical  all
```

**Порядок переопределяет.** Если в одном блоке указать `<all>5</all>` и потом `<bottom>10</bottom>` — bottom станет 10, остальные останутся 5.

```
        margins            padding
        ┌─┐                ┌─┐
        │ │ — снаружи      │ │ — внутри (между surface и детьми)
        │ │   границ       │ │
        └─┘                └─┘
            ┌──────────────────────┐
   margins  │   padding  ┌──────┐  │  margins
   ◀──────▶ │   ◀──────▶ │child │  │ ◀──────▶
            │            └──────┘  │
            └──────────────────────┘
```

| Свойство | Где допустимо | Что делает |
|---|---|---|
| `<margins>` | любой компонент | внешний отступ от соседей |
| `<padding>` | только контейнеры (`parentComponentProps`) | внутренний отступ перед детьми |

---

## 5. Positioning — позиционирование

XSD: [строки 105-132](../../thirdparty/owo-lib/owo-ui.xsd).

```xml
<positioning type="absolute">10,20</positioning>
<positioning type="relative">50,50</positioning>
<positioning type="layout">0,0</positioning>
```

Формат содержимого: `{horizontal},{vertical}`. Целые числа, могут быть отрицательными.

| `type` | Что значат числа |
|---|---|
| `absolute` | пиксели от **верхнего-левого угла родителя** |
| `relative` | проценты, где компонент будет размещён внутри родителя (50,50 = центр) |
| `layout` | поведение по умолчанию: позиция определяется layout'ом контейнера |

### 5.1. `absolute` — overlays

Чтобы наложить компонент поверх других:

```xml
<flow-layout direction="vertical">
    <children>
        <box>...</box>
        <box>
            <positioning type="absolute">100,50</positioning>
            <surface><flat>red</flat></surface>
            <sizing>
                <horizontal method="fixed">20</horizontal>
                <vertical   method="fixed">20</vertical>
            </sizing>
        </box>
    </children>
</flow-layout>
```

Красный квадрат отрисуется на (100, 50) от родителя, не учитываясь в layout'е.

### 5.2. `relative` — центрирование без alignment

```xml
<positioning type="relative">50,50</positioning>
```

Компонент окажется так, что его центр совпадёт с центром родителя. `0,0` = top-left, `100,100` = bottom-right (с учётом размеров самого компонента).

### 5.3. `layout` — обычный поток

Дефолт. Компонент встаёт в позицию, определённую родителем.

---

## 6. Surface — фоны и обводки

XSD: [строки 238-341](../../thirdparty/owo-lib/owo-ui.xsd).

`<surface>` — это последовательность фоновых рисовалок, выполняемых по порядку (чейнятся через `Surface.and(...)`). Только для контейнеров.

```xml
<surface>
    <panel/>                              <!-- стандартная панель -->
    <outline>red</outline>                <!-- + красная обводка -->
</surface>
```

### 6.1. Каталог surface'ов

| Тег | Параметры | Что рисует |
|---|---|---|
| `<panel/>` | атрибут `dark="true"` (опц.) | стандартная Minecraft-панель (ванильный фон GUI) |
| `<panel-inset/>` | — | вдавленная область (тёмная рамка внутри панели) |
| `<panel-with-inset>N</panel-with-inset>` | целое N (ширина рамки) | панель + вдавленный inset с рамкой N px |
| `<tiled>minecraft:textures/foo.png</tiled>` | атрибуты `texture-width`, `texture-height` | тайлованная текстура (как dirt-фон опций) |
| `<blur quality="2.0" size="8.0"/>` | оба обязательны | блюр того, что под компонентом |
| `<options-background/>` | — | стандартный dirt-фон опций |
| `<vanilla-translucent/>` | — | тёмный полупрозрачный фон (как у инвентаря) |
| `<tooltip/>` | — | рисовалка фона ванильных тултипов |
| `<outline>color</outline>` | контент — [color](#7-color--цвет) | прямоугольная обводка |
| `<flat>color</flat>` | контент — [color](#7-color--цвет) | сплошной прямоугольник |

### 6.2. Композиция

Несколько `<surface>`-элементов рисуются по порядку — сначала первый (фон), потом второй (поверх) и т. д.

```xml
<surface>
    <vanilla-translucent/>
    <outline>#80ffffff</outline>
</surface>
```

→ полупрозрачный фон + белая полупрозрачная рамка поверх.

### 6.3. Полезные сочетания

| Цель | Surface |
|---|---|
| Обычная панель GUI | `<panel/>` |
| Тёмная панель | `<panel dark="true"/>` |
| Подсветить выделенный блок | `<panel/>` + `<outline>yellow</outline>` |
| Размытое модальное окно | `<blur quality="4" size="16"/>` |
| Цветной прямоугольник без панели | `<flat>#ff203040</flat>` |
| Подсветить hover (рисуется в коде) | `<outline>#80ffffff</outline>` |

---

## 7. Color — цвет

XSD: [строки 184-220](../../thirdparty/owo-lib/owo-ui.xsd).

Везде, где XSD ожидает `owo-ui-color`, можно указать одно из:

### 7.1. HEX

```
#RRGGBB        → opacity 100%   (например, #ff0000)
#AARRGGBB      → с альфа-каналом (например, #80ff0000 — полупрозрачный красный)
```

### 7.2. Именованные (16 цветов Minecraft)

```
black         dark-blue    dark-green   dark-aqua
dark-red      dark-purple  gold         gray
dark-gray     blue         green        aqua
red           light-purple yellow       white
```

Они привязаны к стандартным Minecraft `TextColor`. Для полупрозрачности используй HEX.

### 7.3. Где встречается

```xml
<box>
    <color>red</color>                 <!-- box -->
    <fill>true</fill>
</box>

<label>
    <color>#aabbcc</color>             <!-- цвет текста label -->
</label>

<surface>
    <flat>#80000000</flat>             <!-- 50% чёрный фон -->
    <outline>yellow</outline>          <!-- жёлтая обводка -->
</surface>
```

---

## 8. Alignment, cursor, tooltip — общие свойства

### 8.1. Alignment (только в контейнерах)

```xml
<horizontal-alignment>center</horizontal-alignment>  <!-- left | center | right -->
<vertical-alignment>center</vertical-alignment>      <!-- top | center | bottom -->
```

Управляет тем, **где** в родителе располагаются дети, у которых остался свободный простор. Не путать с `horizontal-text-alignment` у `<label>` — это про выравнивание текста внутри label, не детей внутри контейнера.

### 8.2. Cursor

```xml
<cursor-style>pointer</cursor-style>   <!-- pointer | text | hand | move -->
```

Меняет курсор при наведении на компонент.

### 8.3. Tooltip

```xml
<tooltip-text translate="false">Просто строка</tooltip-text>
<tooltip-text translate="true">lethe.tooltip.spell_focus</tooltip-text>
```

`translate="true"` — содержимое трактуется как ключ языкового файла. По умолчанию `false`.

### 8.4. `allow-overflow` (только контейнеры)

```xml
<allow-overflow>true</allow-overflow>
```

Если `true`, дети могут вылезать за рамки родителя без ограничения. Полезно для drag-n-drop, dropdown'ов, всплывающих подсказок.

---

## 9. Леф-компоненты

Минимальные сигнатуры. Каждый раздел: XSD-ссылка → пример → ASCII-превью.

### 9.1. `<label>` — текст

XSD: [465-481](../../thirdparty/owo-lib/owo-ui.xsd).

```xml
<label>
    <text>Hello, world</text>
    <color>white</color>
    <max-width>120</max-width>
    <line-height>9</line-height>
    <line-spacing>1</line-spacing>
    <shadow>true</shadow>
    <horizontal-text-alignment>center</horizontal-text-alignment>
    <vertical-text-alignment>top</vertical-text-alignment>
</label>
```

```
┌────────────────────┐
│  Hello, world      │
└────────────────────┘
```

| Поле | Тип | Назначение |
|---|---|---|
| `<text>` | `owo-ui-text` (строка + опц. `translate`) | сам текст |
| `<color>` | color | цвет текста |
| `<max-width>` | uint | максимум по ширине; дальше — wrap |
| `<line-height>`, `<line-spacing>` | uint | межстрочный интервал |
| `<shadow>` | bool | тень |
| `<horizontal-text-alignment>` | left/center/right | выравнивание текста внутри label |
| `<vertical-text-alignment>` | top/center/bottom | то же по вертикали |

### 9.2. `<button>` — кнопка

XSD: [532-542](../../thirdparty/owo-lib/owo-ui.xsd).

```xml
<button id="my-btn">
    <text>Press me</text>
    <renderer>
        <vanilla/>
    </renderer>
    <active>true</active>
</button>
```

```
┌─[Press me]─┐
└────────────┘
```

`renderer` опционален. Варианты:

```xml
<renderer><vanilla/></renderer>

<renderer>
    <flat color="#404040" hovered-color="#606060" disabled-color="#202020"/>
</renderer>

<renderer>
    <texture texture="lethe:textures/gui/btn.png" u="0" v="0"
             texture-width="32" texture-height="16"/>
</renderer>
```

Логика клика навешивается из Kotlin: `rootComponent.childById(ButtonComponent::class.java, "my-btn").onPress { ... }` (см. [03. Code API](03-code-api.md)).

### 9.3. `<textured-button>` — кнопка с текстурой как атрибутами

XSD: [544-560](../../thirdparty/owo-lib/owo-ui.xsd).

```xml
<textured-button texture="lethe:textures/gui/icons.png"
                 width="16" height="16"
                 u="0" v="0"
                 texture-width="64" texture-height="64">
    <text>Tooltip</text>
</textured-button>
```

Удобно для иконок-кнопок (например, кнопок навигации палитры).

### 9.4. `<box>` — цветной прямоугольник

XSD: [492-518](../../thirdparty/owo-lib/owo-ui.xsd).

```xml
<box>
    <color>red</color>
    <fill>true</fill>
    <sizing>
        <horizontal method="fixed">40</horizontal>
        <vertical   method="fixed">20</vertical>
    </sizing>
</box>
```

```
████████████████████   <- если fill=true, заливка
████████████████████
```

Альтернатива — градиент:

```xml
<box>
    <start-color>red</start-color>
    <end-color>blue</end-color>
    <direction>top-to-bottom</direction>
    <fill>true</fill>
</box>
```

`<direction>`: `top-to-bottom` | `left-to-right` | `right-to-left` | `bottom-to-top`.

`fill=false` (дефолт) — рисуется только контур.

### 9.5. `<text-box>` — однострочное поле ввода

XSD: [562-573](../../thirdparty/owo-lib/owo-ui.xsd).

```xml
<text-box id="search">
    <text>initial</text>
    <max-length>32</max-length>
    <show-background>true</show-background>
    <sizing>
        <horizontal method="fixed">100</horizontal>
    </sizing>
</text-box>
```

```
┌──────────────────────────┐
│ initial                  │
└──────────────────────────┘
```

### 9.6. `<text-area>` — многострочное

XSD: [575-587](../../thirdparty/owo-lib/owo-ui.xsd).

```xml
<text-area>
    <text>line 1\nline 2</text>
    <max-lines>10</max-lines>
    <max-length>500</max-length>
    <display-char-count>true</display-char-count>
    <sizing>
        <horizontal method="fixed">200</horizontal>
        <vertical   method="fixed">100</vertical>
    </sizing>
</text-area>
```

```
┌──────────────────────────┐
│ line 1                   │
│ line 2                   │
│                          │
│                  12/500  │
└──────────────────────────┘
```

### 9.7. `<entity>` — превью существа

XSD: [657-671](../../thirdparty/owo-lib/owo-ui.xsd).

```xml
<entity type="minecraft:zombie">
    <scale>0.5</scale>
    <look-at-cursor>true</look-at-cursor>
    <mouse-rotation>true</mouse-rotation>
    <scale-to-fit>true</scale-to-fit>
</entity>
```

Используется в редакторах NBT, селекторах мобов, превью.

`type` — обязателен (`<id>` сущности). Дополнительно `nbt="..."` атрибут.

### 9.8. `<slider>` — горизонтальный ползунок

XSD: [631-641](../../thirdparty/owo-lib/owo-ui.xsd).

```xml
<slider>
    <text>Volume</text>
    <value>0.5</value>
    <sizing><horizontal method="fixed">120</horizontal></sizing>
</slider>
```

```
┌────────────────────┐
│  Volume     ──●──  │
└────────────────────┘
```

`value` — от 0.0 до 1.0.

### 9.9. `<discrete-slider>` — ступенчатый ползунок

XSD: [643-655](../../thirdparty/owo-lib/owo-ui.xsd).

```xml
<discrete-slider min="0" max="10">
    <decimal-places>1</decimal-places>
    <value>5</value>
</discrete-slider>
```

`min` и `max` — атрибуты, обязательны. Шаг = 10^(-decimal-places).

### 9.10. `<slim-slider>` — тонкий ползунок (подходит для inspector'а)

XSD: [616-629](../../thirdparty/owo-lib/owo-ui.xsd).

```xml
<slim-slider direction="horizontal">
    <min>0</min>
    <max>100</max>
    <step-size>5</step-size>
    <value>20</value>
    <sizing><horizontal method="fixed">100</horizontal></sizing>
</slim-slider>
```

`direction` (атрибут) — `horizontal` | `vertical`. Обязателен.

```
horizontal:  ────●──────────
vertical:    │
             ●
             │
```

### 9.11. `<checkbox>` — стандартный чекбокс

XSD: [520-530](../../thirdparty/owo-lib/owo-ui.xsd).

```xml
<checkbox>
    <text>Enable spell</text>
    <checked>false</checked>
</checkbox>
```

```
☐ Enable spell
☑ Enable spell  (checked)
```

### 9.12. `<small-checkbox>` — компактный чекбокс

XSD: [603-614](../../thirdparty/owo-lib/owo-ui.xsd).

```xml
<small-checkbox>
    <label>compact</label>
    <label-shadow>true</label-shadow>
    <checked>true</checked>
</small-checkbox>
```

Отличается тем, что меньше — подходит для плотных списков (например, флаги в инспекторе блоков).

### 9.13. `<item>` — рендер ItemStack

XSD: [673-684](../../thirdparty/owo-lib/owo-ui.xsd).

```xml
<item>
    <stack>minecraft:diamond</stack>
    <show-overlay>true</show-overlay>
    <set-tooltip-from-stack>true</set-tooltip-from-stack>
    <sizing>
        <horizontal method="fixed">16</horizontal>
        <vertical   method="fixed">16</vertical>
    </sizing>
</item>
```

`<stack>` поддерживает синтаксис: `minecraft:diamond`, `minecraft:diamond_sword{Damage:10}` (NBT в стиле Minecraft commands).

`show-overlay` — отображать ли счётчик / прочность.

### 9.14. `<block>` — рендер BlockState

XSD: [686-693](../../thirdparty/owo-lib/owo-ui.xsd).

```xml
<block state="minecraft:furnace[facing=north,lit=true]"/>
```

`state` — атрибут, обязателен.

### 9.15. `<sprite>` — спрайт из атласа

XSD: [695-706](../../thirdparty/owo-lib/owo-ui.xsd).

```xml
<sprite atlas="minecraft:textures/atlas/blocks.png"
        sprite="minecraft:block/stone">
    <blend>true</blend>
</sprite>
```

`atlas` и `sprite` — оба атрибута обязательны.

### 9.16. `<texture>` — произвольная текстура

XSD: [708-734](../../thirdparty/owo-lib/owo-ui.xsd).

```xml
<texture texture="lethe:textures/gui/spell_bg.png"
         u="0" v="0"
         region-width="64" region-height="64"
         texture-width="128" texture-height="128">
    <blend>true</blend>
    <visible-area>
        <x>0</x><y>0</y><width>64</width><height>64</height>
    </visible-area>
</texture>
```

Базовый рендер картинки. `texture` обязателен, остальное — опционально.

### 9.17. `<color-picker>`

XSD: [589-601](../../thirdparty/owo-lib/owo-ui.xsd).

```xml
<color-picker>
    <selector-width>120</selector-width>
    <selector-padding>4</selector-padding>
    <show-alpha>true</show-alpha>
    <selected-color>#ff8800</selected-color>
</color-picker>
```

Отдельная панель с выбором цвета. Удобна для inspector'а (например, цвет mana type).

### 9.18. `<dropdown>` — выпадающее меню

XSD: [736-748](../../thirdparty/owo-lib/owo-ui.xsd).

```xml
<dropdown>
    <close-when-not-hovered>true</close-when-not-hovered>
    <entries>
        <text>Phase: TRIGGER</text>
        <divider/>
        <button><text>hold</text></button>
        <button><text>attack</text></button>
        <checkbox>
            <text>night-only</text>
            <checked>false</checked>
        </checkbox>
        <nested name="advanced" translate="false">
            <button><text>tick</text></button>
            <button><text>enter_area</text></button>
        </nested>
    </entries>
</dropdown>
```

XSD-структура `<entries>` — [строки 351-381](../../thirdparty/owo-lib/owo-ui.xsd). Может содержать:

- `<divider/>`
- `<text>...</text>` — простая строка-заголовок
- `<button><text>...</text></button>`
- `<checkbox><text>...</text><checked>...</checked></checkbox>`
- `<nested name="..."><!-- те же entries --></nested>` — раскрывающийся подменю

### 9.19. `<spacer>` — пустое пространство

XSD: [483-490](../../thirdparty/owo-lib/owo-ui.xsd).

```xml
<spacer percent="50"/>
```

Атрибут `percent` определяет, сколько процентов оставшегося пространства занять. Удобно вставлять между двумя элементами в `<flow-layout>`, чтобы прижать их к разным сторонам.

```xml
<flow-layout direction="horizontal">
    <children>
        <button><text>Cancel</text></button>
        <spacer percent="100"/>
        <button><text>Save</text></button>
    </children>
</flow-layout>
```

```
[Cancel]                                    [Save]
```

---

## 10. Контейнеры

### 10.1. `<flow-layout>` — поток

XSD: [750-771](../../thirdparty/owo-lib/owo-ui.xsd).

```xml
<flow-layout direction="vertical">
    <children>
        <label><text>top</text></label>
        <label><text>middle</text></label>
        <label><text>bottom</text></label>
    </children>

    <gap>4</gap>
    <padding><all>5</all></padding>
    <surface><panel/></surface>
    <horizontal-alignment>center</horizontal-alignment>
</flow-layout>
```

Атрибуты:
- `direction` (обязателен): `vertical` | `horizontal` | `ltr-text-flow`

Под-элементы:
- `<children>` — обязателен (внутри 0..N компонентов)
- `<gap>N</gap>` — расстояние между детьми
- + всё из `parentComponentProps` (sizing, padding, margins, surface, alignment, allow-overflow, positioning, tooltip, cursor)

`ltr-text-flow` — особый режим (как inline-flow в HTML), в котором дети располагаются как слова в тексте: с переносом на новую строку, когда не помещается. Подходит для списков-чипов.

```
direction=vertical:
   ┌─top─┐
   │     │
   ├─mid─┤
   │     │
   └─bot─┘

direction=horizontal:
   ┌─top─┐ ┌─mid─┐ ┌─bot─┐

direction=ltr-text-flow:
   [chip] [chip] [longer chip]
   [chip] [chip]
```

### 10.2. `<grid-layout>` — сетка

XSD: [773-784](../../thirdparty/owo-lib/owo-ui.xsd).

```xml
<grid-layout rows="2" columns="3">
    <children>
        <box><color>red</color><fill>true</fill></box>
        <box><color>green</color><fill>true</fill></box>
        <box><color>blue</color><fill>true</fill></box>
        <box><color>yellow</color><fill>true</fill></box>
        <box><color>cyan</color><fill>true</fill></box>
        <box><color>white</color><fill>true</fill></box>
    </children>

    <padding><all>2</all></padding>
</grid-layout>
```

Атрибуты `rows` и `columns` — обязательны. Дети заполняют ячейки в порядке row-major (слева направо, сверху вниз). Если детей меньше rows·columns — оставшиеся ячейки пустые.

```
┌─R─┬─G─┬─B─┐
├─Y─┼─C─┼─W─┤
└───┴───┴───┘
```

### 10.3. `<stack-layout>` — наложение

XSD: [786-795](../../thirdparty/owo-lib/owo-ui.xsd).

Все дети располагаются в одном и том же месте (по их собственному positioning'у/alignment'у). Z-порядок = порядок объявления.

```xml
<stack-layout>
    <children>
        <box>
            <color>black</color>
            <fill>true</fill>
            <sizing>
                <horizontal method="fixed">100</horizontal>
                <vertical   method="fixed">100</vertical>
            </sizing>
        </box>
        <label>
            <text>Loading...</text>
            <positioning type="relative">50,50</positioning>
        </label>
    </children>
</stack-layout>
```

```
┌──────────────┐
│              │
│  Loading...  │
│              │
└──────────────┘
```

### 10.4. `<scroll>` — скролл

XSD: [826-842](../../thirdparty/owo-lib/owo-ui.xsd).

```xml
<scroll direction="vertical">
    <flow-layout direction="vertical">
        <children>
            <!-- много детей -->
        </children>
    </flow-layout>

    <scrollbar-thiccness>4</scrollbar-thiccness>
    <fixed-scrollbar-length>30</fixed-scrollbar-length>
    <scrollbar-color>#80ffffff</scrollbar-color>
    <scrollbar>
        <vanilla-flat/>
    </scrollbar>

    <sizing>
        <horizontal method="fill">100</horizontal>
        <vertical   method="fill">100</vertical>
    </sizing>
</scroll>
```

**Важно:** `<scroll>` принимает **один прямой ребёнок** — без `<children>`-обёртки. Если нужно несколько — оборачивай в `<flow-layout>`.

Атрибут `direction` (обязателен): `vertical` | `horizontal`.

`<scrollbar>` варианты:
- `<flat>color</flat>`
- `<vanilla/>`
- `<vanilla-flat/>`

### 10.5. `<draggable>` — перетаскивание

XSD: [812-824](../../thirdparty/owo-lib/owo-ui.xsd).

```xml
<draggable>
    <flow-layout direction="vertical">
        <children>
            <label><text>I can be dragged</text></label>
        </children>
        <padding><all>4</all></padding>
        <surface><panel/></surface>
    </flow-layout>

    <forehead-size>10</forehead-size>
</draggable>
```

**Важно:** один прямой ребёнок (без `<children>`). Если хочешь перетаскивать только за заголовок — используй `forehead-size` (по умолчанию 10): курсор «цепляет» компонент только в верхней полосе высотой `forehead-size` пикселей. Если `0` — захват в любом месте.

Подробнее о Scratch-like snap'е поверх `<draggable>` — [07. Drag and drop](07-drag-and-drop.md).

### 10.6. `<collapsible>` — раскрывающийся блок

XSD: [797-810](../../thirdparty/owo-lib/owo-ui.xsd).

```xml
<collapsible expanded="false">
    <text>Advanced options</text>
    <children>
        <slim-slider direction="horizontal">
            <min>0</min><max>1</max><value>0.5</value>
        </slim-slider>
        <checkbox>
            <text>debug mode</text>
        </checkbox>
    </children>
</collapsible>
```

Атрибут `expanded` (опц.) — начальное состояние. Заголовок задаётся через `<text>` (под-элемент).

```
▶ Advanced options       (свёрнут)

▼ Advanced options
   ───●─────
   ☐ debug mode
```

---

## 11. Templates — шаблоны

XSD: [строки 17-33 + 66-73](../../thirdparty/owo-lib/owo-ui.xsd).

### 11.1. Объявление

```xml
<owo-ui>
    <components>
        <flow-layout direction="vertical">
            <children>
                <template name="phase-pill">
                    <phase-color>#ff5577</phase-color>
                    <phase-name>TRIGGER</phase-name>
                </template>

                <template name="phase-pill">
                    <phase-color>#55ff77</phase-color>
                    <phase-name>EFFECT</phase-name>
                </template>
            </children>
        </flow-layout>
    </components>

    <templates>
        <template name="phase-pill">
            <flow-layout direction="horizontal">
                <children>
                    <box>
                        <color>{{phase-color}}</color>
                        <fill>true</fill>
                        <sizing>
                            <horizontal method="fixed">8</horizontal>
                            <vertical   method="fixed">8</vertical>
                        </sizing>
                    </box>
                    <label>
                        <text>{{phase-name}}</text>
                    </label>
                </children>
                <gap>4</gap>
            </flow-layout>
        </template>
    </templates>
</owo-ui>
```

### 11.2. Параметры

`{{name}}` — текстовая подстановка. Работает в значениях атрибутов и текстовом содержимом.

### 11.3. Слоты для детей

Когда нужно, чтобы шаблон принимал произвольные дочерние компоненты:

```xml
<templates>
    <template name="card">
        <flow-layout direction="vertical">
            <children>
                <label><text>{{title}}</text></label>
                <template-child id="content"/>
            </children>
            <surface><panel/></surface>
        </flow-layout>
    </template>
</templates>
```

Использование:

```xml
<template name="card">
    <title>Settings</title>
    <content>
        <checkbox><text>Sound</text></checkbox>
        <checkbox><text>Music</text></checkbox>
    </content>
</template>
```

`<content>...</content>` подставится туда, где стоит `<template-child id="content"/>`.

Подробнее в [04. Templates](04-templates.md).

---

## 12. Атрибут `id`

Любому компоненту можно дать `id="..."` (атрибут, не под-элемент):

```xml
<button id="save-btn">
    <text>Save</text>
</button>
```

В Kotlin:

```kotlin
override fun build(rootComponent: FlowLayout) {
    rootComponent
        .childById(ButtonComponent::class.java, "save-btn")
        .onPress { saveSpell() }
}
```

`childById` рекурсивно ищет первый компонент с указанным `id` и заданным классом. Если не нашёл или класс не подходит — кидает `NullPointerException` / `ClassCastException`.

`id` уникален в пределах одного XML по соглашению, но runtime не проверяет — `childById` вернёт первого найденного.

---

## Cross-links

- [03. Code API](03-code-api.md) — как из Kotlin создавать те же компоненты и связывать их с XML по `id`
- [04. Templates](04-templates.md) — детальный разбор шаблонов
- [05. Events and state](05-events-and-state.md) — как навешивать обработчики на компоненты
- [06. Layout cookbook](06-layout-cookbook.md) — готовые рецепты для редактора заклинаний
- [07. Drag and drop](07-drag-and-drop.md) — углублённое использование `<draggable>` для Scratch-style snap

→ Следующий: [03. Code API](03-code-api.md).
