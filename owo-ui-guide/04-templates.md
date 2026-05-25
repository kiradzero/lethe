# 04. Templates — XML-шаблоны

> Templates — это **переиспользуемые куски XML** с параметрами и слотами для детей. Главный инструмент DRY в декларативном UI. Для редактора заклинаний шаблоны идеально подходят, чтобы единообразно отрисовывать все блоки в палитре, не копируя 100+ строк XML.

## Оглавление

1. [Зачем templates](#1-зачем-templates)
2. [Объявление и базовый синтаксис](#2-объявление-и-базовый-синтаксис)
3. [Параметры `{{name}}`](#3-параметры-name)
4. [Слоты для детей: `<template-child>`](#4-слоты-для-детей-template-child)
5. [Вложенные шаблоны](#5-вложенные-шаблоны)
6. [Передача атрибутов в template-child](#6-передача-атрибутов-в-template-child)
7. [Runtime-расширение из Kotlin](#7-runtime-расширение-из-kotlin)
8. [Применение в Lethe: SpellBlock-шаблон](#8-применение-в-lethe-spellblock-шаблон)
9. [Антипаттерны](#9-антипаттерны)

---

## 1. Зачем templates

Без шаблонов:

```xml
<flow-layout direction="vertical">
    <children>
        <flow-layout direction="horizontal">
            <children>
                <box><color>red</color><fill>true</fill>
                    <sizing><horizontal method="fixed">8</horizontal>
                            <vertical method="fixed">8</vertical></sizing></box>
                <label><text>attack</text></label>
            </children>
            <gap>4</gap><padding><all>2</all></padding>
        </flow-layout>

        <flow-layout direction="horizontal">     <!-- то же самое для kill -->
            <children>
                <box><color>red</color><fill>true</fill>
                    <sizing><horizontal method="fixed">8</horizontal>
                            <vertical method="fixed">8</vertical></sizing></box>
                <label><text>kill</text></label>
            </children>
            <gap>4</gap><padding><all>2</all></padding>
        </flow-layout>
        <!-- ... ещё 12 строк такой копипасты ... -->
    </children>
</flow-layout>
```

С шаблоном:

```xml
<flow-layout direction="vertical">
    <children>
        <template name="phase-pill"><phase-color>red</phase-color><name>attack</name></template>
        <template name="phase-pill"><phase-color>red</phase-color><name>kill</name></template>
        <template name="phase-pill"><phase-color>red</phase-color><name>shoot</name></template>
        <!-- ... -->
    </children>
</flow-layout>
```

---

## 2. Объявление и базовый синтаксис

XSD: [строки 17-33](../../thirdparty/owo-lib/owo-ui.xsd) (объявление в `<templates>`) и [66-73](../../thirdparty/owo-lib/owo-ui.xsd) (использование в `<components>`).

### 2.1. Объявление

В одном XML-файле:

```xml
<owo-ui>
    <components>
        ...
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
                        <text>{{name}}</text>
                    </label>
                </children>

                <gap>4</gap>
                <padding><all>2</all></padding>
            </flow-layout>
        </template>
    </templates>
</owo-ui>
```

`<template name="X">` внутри `<templates>` содержит **ровно один корневой компонент** (как и `<components>`). Этот компонент — корень того, что подставится при использовании.

### 2.2. Использование

Любое место, где допустим компонент (включая `<children>`, `<components>`, и даже внутри другого шаблона):

```xml
<components>
    <flow-layout direction="vertical">
        <children>
            <template name="phase-pill">
                <phase-color>red</phase-color>
                <name>attack</name>
            </template>

            <template name="phase-pill">
                <phase-color>green</phase-color>
                <name>fire_damage</name>
            </template>
        </children>
    </flow-layout>
</components>
```

Под-элементы `<phase-color>` и `<name>` внутри `<template name="...">` — это **значения параметров**, не XML-узлы. Имя элемента = имя параметра, текстовое содержимое = значение.

---

## 3. Параметры `{{name}}`

### 3.1. Синтаксис

В теле шаблона `{{paramName}}` — плейсхолдер. Подставляется как **строка** в момент инстанциирования.

### 3.2. Где работает

| Позиция | Работает? |
|---|---|
| Текст внутри тегов: `<text>{{name}}</text>` | ✅ |
| Значения атрибутов: `<box id="{{block-id}}">` | ✅ |
| Имена тегов | ❌ |
| Внутри тегов, ожидающих не-строку (например, `<color>` ждёт `owo-ui-color`) | ✅ — если строка валидна |

### 3.3. Дефолтных значений нет

Если параметр не передан — подставится литерально `{{paramName}}`, что обычно ломает парсинг (например, неверный цвет → ошибка). Передавай все параметры явно.

### 3.4. Несколько раз

Можно использовать один параметр в нескольких местах:

```xml
<template name="phase-pill">
    <flow-layout direction="horizontal" id="{{name}}-pill">
        <children>
            <box>
                <color>{{phase-color}}</color>
                <fill>true</fill>
            </box>
            <label>
                <text>{{name}}</text>
                <color>{{phase-color}}</color>
                <tooltip-text>Node: {{name}}</tooltip-text>
            </label>
        </children>
    </flow-layout>
</template>
```

---

## 4. Слоты для детей: `<template-child>`

Когда нужно, чтобы шаблон **принимал** компоненты в определённое место, используй `<template-child id="...">`:

### 4.1. В шаблоне

```xml
<template name="card">
    <flow-layout direction="vertical">
        <children>
            <label id="title">
                <text>{{title}}</text>
                <shadow>true</shadow>
            </label>

            <template-child id="content"/>     <!-- слот -->

            <flow-layout direction="horizontal">
                <children>
                    <button id="cancel-btn"><text>Cancel</text></button>
                    <template-child id="actions"/>   <!-- ещё один слот -->
                </children>
            </flow-layout>
        </children>

        <padding><all>5</all></padding>
        <surface><panel/></surface>
    </flow-layout>
</template>
```

### 4.2. В использовании

```xml
<template name="card">
    <title>Spell properties</title>

    <child id="content">
        <flow-layout direction="vertical">
            <children>
                <text-box id="name-input"/>
                <slim-slider direction="horizontal">
                    <min>0</min><max>100</max>
                </slim-slider>
            </children>
        </flow-layout>
    </child>

    <child id="actions">
        <button id="save-btn"><text>Save</text></button>
    </child>
</template>
```

`<child id="X">...</child>` — то, что подставится в `<template-child id="X"/>`. Внутри может быть **один или несколько компонентов** (если внутри есть несколько — все они вставляются в место слота, в порядке объявления).

### 4.3. Поведение, когда `<child id="X">` не задан

Слот остаётся пустым (компонент удаляется из дерева). Никаких ошибок.

---

## 5. Вложенные шаблоны

Шаблон может вызывать другой шаблон. Это позволяет строить иерархии переиспользования.

### 5.1. Пример из `config.xml` testmod'а

```xml
<template name="config-option-base">
    <flow-layout direction="horizontal">
        <children>
            <label id="option-name">
                <text translate="true">{{config-option-name}}</text>
            </label>
            <template-child id="controls"/>
        </children>
    </flow-layout>
</template>

<template name="config-option">
    <template name="config-option-base">      <!-- наследует от base -->
        <child id="controls">
            <flow-layout direction="horizontal">
                <children>
                    <template-child id="value-container"/>     <!-- собственный слот -->
                    <button id="reset-button"><text>⇄</text></button>
                </children>
            </flow-layout>
        </child>
    </template>
</template>

<template name="boolean-toggle-config-option">
    <template name="config-option">             <!-- наследует от config-option -->
        <child id="value-container">
            <config-toggle-button id="toggle-button"/>
        </child>
    </template>
</template>
```

Цепочка вложенности: `boolean-toggle-config-option` → `config-option` → `config-option-base`. Каждый уровень наполняет один слот.

### 5.2. Когда использовать

- Иерархия дизайна — общий каркас + специализации
- Переключение между несколькими «вариантами» одного экрана

### 5.3. Передача параметров через цепочку

Шаблон A вызывает шаблон B и передаёт ему параметр:

```xml
<template name="A">
    <template name="B">
        <inner-color>{{outer-color}}</inner-color>      <!-- проброс -->
    </template>
</template>
```

Когда A инстанциируется как `<template name="A"><outer-color>red</outer-color></template>`, в B попадёт `inner-color=red`.

---

## 6. Передача атрибутов в template-child

Иногда нужно дополнить компонент-в-слоте свойствами **в момент использования слота**, не на стороне `<child>`. Это делается так:

```xml
<template name="config-option-base">
    <flow-layout direction="horizontal">
        <children>
            <template-child id="controls">     <!-- задаём свойства слоту -->
                <positioning type="relative">100,50</positioning>
                <vertical-alignment>center</vertical-alignment>
            </template-child>
        </children>
    </flow-layout>
</template>
```

Теперь, что бы ни оказалось в слоте `controls`, ему достанутся `<positioning>` и `<vertical-alignment>` сверху. Это полезно для гарантии единого выравнивания.

---

## 7. Runtime-расширение из Kotlin

Если шаблон нужно инстанциировать **программно** (например, для каждого блока в палитре), используй `UIModel.expandTemplate(...)`:

```kotlin
import io.wispforest.owo.ui.parsing.UIModel

class SpellEditorScreen :
    BaseUIModelScreen<FlowLayout>(
        FlowLayout::class.java,
        DataSource.asset(Identifier.fromNamespaceAndPath("lethe", "spell_editor_model"))
    ) {

    override fun build(rootComponent: FlowLayout) {
        val palette = rootComponent.childById(FlowLayout::class.java, "palette")

        ModNodeTypes.allByPhase(NodePhase.TRIGGER).forEach { nt ->
            val pill = model.expandTemplate(
                FlowLayout::class.java,
                "phase-pill",
                mapOf(
                    "phase-color" to phaseColorHex(nt.phase),
                    "name" to nt.id
                )
            )
            palette.child(pill)
        }
    }

    private fun phaseColorHex(p: NodePhase) = when (p) {
        NodePhase.TRIGGER     -> "#ff5577"
        NodePhase.CONDITION   -> "#5577ff"
        NodePhase.EFFECT      -> "#ff8855"
        NodePhase.TARGET      -> "#55ff77"
        NodePhase.TERMINATION -> "#cccccc"
    }
}
```

### 7.1. Где взять `model`

`BaseUIModelScreen` хранит ссылку на распарсенную `UIModel` в protected-поле `this.model`. Доступно из `build` и любых методов после.

### 7.2. Сигнатура

```java
<T extends Component> T expandTemplate(
    Class<T> expectedClass,
    String templateName,
    Map<String, String> parameters
)
```

- `expectedClass` — тип корневого компонента шаблона; должен совпасть с реальным
- `templateName` — `name=` атрибут template'а
- `parameters` — все `{{key}}` будут заменены значениями из map

Возвращает **новый** инстанс компонента — каждый вызов даёт независимый объект.

### 7.3. Слоты в runtime

Если шаблон содержит `<template-child>` — runtime-расширение даст компонент, в котором слоты пустые. Их можно наполнить через стандартный API:

```kotlin
val card = model.expandTemplate(
    FlowLayout::class.java, "card",
    mapOf("title" to "Inspector")
)

// в шаблоне card есть <template-child id="content"/>
// после expand этот слот превращается в пустую область,
// её можно найти по id (если шаблон даёт ему id) или по индексу.

// проще: использовать .child() контейнера card напрямую,
// если структура шаблона известна.
```

---

## 8. Применение в Lethe: SpellBlock-шаблон

Это пример того, как мы применим templates в редакторе заклинаний. Один шаблон — для блока в палитре И для блока на canvas (только обёртка-родитель отличается).

### 8.1. Шаблон

```xml
<!-- assets/lethe/owo_ui/spell_editor_model.xml -->
<owo-ui xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
        xsi:noNamespaceSchemaLocation="../../../../../../owo-ui.xsd">
    <components>
        <flow-layout direction="horizontal">
            <children>
                <flow-layout direction="vertical" id="palette-column">
                    <children/>          <!-- наполнится из Kotlin -->
                </flow-layout>

                <flow-layout direction="vertical" id="canvas">
                    <children/>          <!-- блоки добавляются drag'ом из палитры -->
                </flow-layout>

                <flow-layout direction="vertical" id="inspector-column">
                    <children/>          <!-- наполнится при выборе блока -->
                </flow-layout>
            </children>
        </flow-layout>
    </components>

    <templates>
        <template name="spell-block">
            <flow-layout direction="horizontal" id="spell-block-{{node-id}}">
                <children>
                    <box id="phase-tag">
                        <color>{{phase-color}}</color>
                        <fill>true</fill>
                        <sizing>
                            <horizontal method="fixed">4</horizontal>
                            <vertical   method="fill">100</vertical>
                        </sizing>
                    </box>

                    <flow-layout direction="vertical">
                        <children>
                            <label id="block-name">
                                <text>{{node-name}}</text>
                                <shadow>true</shadow>
                            </label>
                            <template-child id="parameters"/>
                        </children>
                        <padding><all>3</all></padding>
                    </flow-layout>
                </children>

                <surface><panel/></surface>
                <padding><all>2</all></padding>
                <margins><all>1</all></margins>
            </flow-layout>
        </template>
    </templates>
</owo-ui>
```

### 8.2. Использование (Kotlin) — палитра

```kotlin
override fun build(root: FlowLayout) {
    val palette = root.childById(FlowLayout::class.java, "palette-column")

    NodePhase.values().forEach { phase ->
        ModNodeTypes.byPhase(phase).forEach { nt ->
            val block = model.expandTemplate(
                FlowLayout::class.java, "spell-block",
                mapOf(
                    "node-id"     to nt.id,
                    "node-name"   to nt.id.substringAfter(':'),
                    "phase-color" to phaseColorHex(phase)
                )
            )
            palette.child(block)
        }
    }
}
```

### 8.3. Использование (Kotlin) — drag-клон на canvas

При клике на блок в палитре — скопировать на canvas:

```kotlin
private fun cloneToCanvas(nt: NodeType) {
    val canvas = root.childById(FlowLayout::class.java, "canvas")
    val canvasBlock = model.expandTemplate(
        FlowLayout::class.java, "spell-block",
        mapOf(
            "node-id"     to nt.id,
            "node-name"   to nt.id.substringAfter(':'),
            "phase-color" to phaseColorHex(nt.phase)
        )
    )

    // оборачиваем в DraggableContainer
    val draggable = UIContainers.draggable(
        Sizing.content(), Sizing.content(), canvasBlock
    ).foreheadSize(0)   // тащить за весь блок

    canvas.child(draggable)
}
```

То же самое — но теперь это **независимый инстанс** на canvas, который можно двигать и сериализовать в `Spell`.

### 8.4. Расширение шаблона: параметры блока

Когда у блока есть числовые параметры (например, у `fire_damage` параметр `amount`), их можно подсунуть в слот `parameters`:

```kotlin
val block = model.expandTemplate(...)
val parametersSlot = block.childById(FlowLayout::class.java, "spell-block-${nt.id}")
    .descendantsOfType<FlowLayout>()
    .firstOrNull { it.id() == null }    // первый «безымянный» FlowLayout — он же template-child

// проще: дать template-child собственный id="parameters-host" в шаблоне:
//    <template-child id="parameters"/>
// и потом внутри slot'а — обычный <flow-layout id="parameters-host"/>

nt.parameters.forEach { param ->
    parametersSlot.child(buildParameterRow(param))
}
```

(Простейший вариант — наполнять параметры **после** expandTemplate, обращаясь к компонентам через `childById` и id'шники из шаблона.)

---

## 9. Антипаттерны

### ❌ Слишком общий шаблон

Если шаблон с 15 параметрами — он не помогает, а мешает. Лучше декомпозировать на 2-3 более узких.

### ❌ Шаблон с одним использованием

Если фрагмент XML используется ровно один раз — не выноси в template, оставь inline. Templates — для DRY, не для «архитектурной красоты».

### ❌ Параметр с XML внутри

`{{key}}` подставляется как **строка**. Нельзя передать сложную структуру через параметр. Если нужен кусок UI как «параметр» — используй `<template-child id="...">` (слот для детей).

### ❌ Имя `<child id="X">` не совпадает с `<template-child id="X"/>`

Тогда слот останется пустым. Двойная проверка id'шников.

### ❌ Изменение шаблона из Kotlin после инстанциирования

`expandTemplate(...)` создаёт **независимый** компонент. Изменения через `block.child(...)`, `block.surface(...)` etc. влияют только на этот инстанс. Это нормально и безопасно.

---

## Cross-links

- [02. XML reference](02-xml-reference.md) — базовый синтаксис XML, в котором живут templates
- [03. Code API](03-code-api.md#7-динамическая-мутация-дерева) — `model.expandTemplate(...)` и динамическое наполнение
- [06. Layout cookbook](06-layout-cookbook.md) — рецепты, использующие templates
- [09. Spell editor walkthrough](09-spell-editor-walkthrough.md) — как этот `spell-block` template вписан в готовый редактор

→ Следующий: [05. Events and state](05-events-and-state.md).
