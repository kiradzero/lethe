# 10. Troubleshooting

Каталог типичных проблем при работе с owo-ui, с диагностикой и фиксами. Сгруппировано по симптомам — ищи свой случай и иди к рецепту.

---

## 10.1 Layout / Sizing

### Симптом: компонент не отображается, хотя добавлен в дерево

**Причина 1 — нулевой размер.** Компонент с `Sizing.content()` без содержимого получает 0×0 и не рисуется. Label с пустой строкой, FlowLayout без детей — оба невидимы.

**Диагностика.**
```kotlin
println("size: ${component.width()} x ${component.height()}")
println("sizing: ${component.horizontalSizing()} / ${component.verticalSizing()}")
```

**Фикс.**
- Дать минимальный фиксированный размер: `.sizing(Sizing.fixed(100), Sizing.fixed(20))`
- Или `Sizing.expand()` чтобы заполнить родителя
- Или убедиться, что content не пустой

**Причина 2 — родитель не вызвал `mount()`.** Если ты вручную создаёшь компонент, но не добавляешь в parent через `parent.child(c)`, он живёт в JVM, но в дерево не входит.

**Фикс.** `someContainer.child(yourComponent)`.

**Причина 3 — компонент `positioning(Positioning.absolute(x, y))` за пределами родителя.** Дочерний элемент с absolute-координатами 5000, 5000 рисуется вне видимой области.

**Фикс.** Убедись, что координаты внутри родителя; для отладки временно поставь `Positioning.layout()` (стандартный flow).

---

### Симптом: layout overflows — дочерние элементы выходят за границы родителя

**Причина.** Сумма размеров детей больше, чем размер родителя. По умолчанию overflow обрезается, но дети всё равно "тянут" layout, ломая остальные расчёты.

**Диагностика.** Включи временную обводку поверх:
```xml
<flow-layout id="container">
    <surface>
        <outline color="#FF0000FF"/>
    </surface>
    ...
</flow-layout>
```
Видно ли границы родителя? Где дети выходят за них?

**Фиксы (по убыванию приоритета).**

1. **Заверни в scroll-контейнер.**
   ```xml
   <vertical-scroll>
       <surface><panel/></surface>
       <sizing>
           <vertical method="fixed" value="200"/>
       </sizing>
       <child>
           <flow-layout direction="vertical">
               ... дети, которых может быть много ...
           </flow-layout>
       </child>
   </vertical-scroll>
   ```

2. **Используй `Sizing.fill(%)` или `expand(%)` вместо `fixed`** — дети адаптируются к доступному размеру.

3. **Включи `allow-overflow`** (если действительно нужно перекрытие, например для tooltip):
   ```xml
   <flow-layout allow-overflow="true">
   ```
   Это **не** решает overflow визуально — оно только убирает clipping. Контент всё равно вылезет, но не будет обрезан. Обычно используется для всплывающих элементов.

4. **Для адаптивной сетки** — `direction="ltr-text-flow"` (см. рецепт 6 в [06-layout-cookbook.md](06-layout-cookbook.md)).

---

### Симптом: `FlowLayout` с `direction="vertical"` и `fill` высотой — дети растянулись, перекрывают друг друга

**Причина.** В `vertical` flow каждый дочерний с `Sizing.fill(100)` или `expand` пытается занять 100% высоты родителя. Два таких ребёнка → конфликт.

**Понимание разницы:**

| Метод | Поведение в FlowLayout |
|---|---|
| `Sizing.fixed(N)` | Жёсткий размер, родитель учитывает |
| `Sizing.content(P)` | По размеру содержимого + padding `P` |
| `Sizing.fill(%)` | % от размера родителя — каждый ребёнок берёт % независимо |
| `Sizing.expand(%)` | % от **остатка** места после `fixed`/`content` детей |

**Фикс.** В вертикальном flow используй `expand` для детей, которые должны делить остаток:

```xml
<flow-layout direction="vertical">
    <sizing>
        <vertical method="fixed" value="400"/>
    </sizing>
    <children>
        <!-- header: фиксированная высота -->
        <flow-layout direction="horizontal">
            <sizing>
                <vertical method="fixed" value="40"/>
            </sizing>
        </flow-layout>
        <!-- content: занимает остаток -->
        <flow-layout direction="vertical">
            <sizing>
                <vertical method="expand" value="100"/>
            </sizing>
        </flow-layout>
        <!-- footer: фиксированная высота -->
        <flow-layout direction="horizontal">
            <sizing>
                <vertical method="fixed" value="20"/>
            </sizing>
        </flow-layout>
    </children>
</flow-layout>
```

Здесь header (40) + footer (20) = 60, остаток 340 уходит content'у.

---

## 10.2 Alignment

### Симптом: дети в FlowLayout не центрируются

**Причина.** Путаница между `horizontal-alignment` (выравнивание детей в parent) и `horizontal-text-alignment` (выравнивание текста внутри Label).

**Таблица различий:**

| Атрибут | Где работает | Что делает |
|---|---|---|
| `horizontal-alignment` | Parent (FlowLayout, GridLayout) | Выравнивает дочерние компоненты по горизонтали |
| `vertical-alignment` | Parent | Выравнивает дочерних по вертикали |
| `horizontal-text-alignment` | Label, TextBox, Button | Выравнивает **текст внутри** компонента |
| `vertical-text-alignment` | Label, TextBox | Выравнивает текст по вертикали внутри |

**Фикс.**
```xml
<!-- центрировать дочерние блоки в FlowLayout -->
<flow-layout direction="horizontal" horizontal-alignment="center" vertical-alignment="center">
    <children>
        <button>...</button>
    </children>
</flow-layout>

<!-- центрировать текст внутри Label -->
<label horizontal-text-alignment="center" vertical-text-alignment="center" text="Title">
    <sizing>
        <horizontal method="fixed" value="200"/>
    </sizing>
</label>
```

**Дополнительная ловушка.** В вертикальном FlowLayout `horizontal-alignment="center"` **работает** (центрирует по горизонтали), а `vertical-alignment` **игнорируется** для основной оси (потому что дети идут друг за другом сверху вниз). И наоборот.

---

### Симптом: текст в Label обрезан или прижат к краю

**Причина.** Label с `Sizing.fixed(width)` без `Sizing.fixed(height)` — высота = высота строки, но текст всё ещё может обрезаться по ширине.

**Фикс.**
```xml
<label
    text="Длинный текст, который надо перенести"
    horizontal-text-alignment="left">
    <sizing>
        <horizontal method="fixed" value="100"/>
        <vertical method="content"/>
    </sizing>
</label>
```

В коде:
```kotlin
UIComponents.label(Component.literal("..."))
    .horizontalSizing(Sizing.fixed(100))
    .verticalSizing(Sizing.content())
    .horizontalTextAlignment(HorizontalAlignment.LEFT)
```

owo-lib автоматически переносит текст, если `horizontalSizing` ограничено и `verticalSizing` = `content`.

---

## 10.3 Binding / Loading XML

### Симптом: `IncompatibleUIModelException` при `childById(...)`

```
io.wispforest.owo.ui.parsing.IncompatibleUIModelException:
Expected child with id 'palette' to be of class FlowLayout, but found io.wispforest.owo.ui.component.LabelComponent
```

**Причина.** `childById(FlowLayout::class.java, "palette")` вернёт ошибку, если в XML `id="palette"` стоит на `<label>`, а не на `<flow-layout>`.

**Диагностика.** Проверь XML — какому тегу принадлежит `id`?

**Фикс.** Либо поправь Kotlin (`LabelComponent::class.java`), либо XML (перевесить id на flow-layout).

---

### Симптом: `childById` возвращает `null` или бросает NPE

**Причина 1.** Опечатка в id.

**Причина 2.** Id находится в template, который не был раскрыт. `<template>...</template>` в XML — это **определение**, не инстанс; `childById` его не находит. Используй id внутри `<template-child>` или после `model.expandTemplate(...)`.

**Причина 3.** Id внутри `<children>` под уровнем, где проверяется. `childById` ищет рекурсивно, но если ты вызывал `flow.childById(...)` на listе без этого ребёнка — `null`.

**Фикс.** Вызывай `childById` от **корня** (`rootComponent.childById(...)`), а не от промежуточного контейнера.

---

### Симптом: `BaseUIModelScreen.build(rootComponent)` не вызывается

**Причина 1.** Неверный `Identifier` пути к XML.

`DataSource.asset(Identifier.fromNamespaceAndPath("lethe", "spell_editor_model"))` ищет файл `assets/lethe/owo_ui/spell_editor_model.xml`. Если файла нет — UIModel не загружается, build() не зовут (или зовут с пустым деревом).

**Диагностика.** Проверь:
1. Файл существует по пути `src/main/resources/assets/lethe/owo_ui/<name>.xml`
2. Имя в `Identifier.fromNamespaceAndPath(NS, NAME)` соответствует `<name>` (без `.xml`)
3. Namespace = твой modid

**Фикс.** Включи логирование owo-ui:
```
-Dowo.debug.uiErrors=true
```
в JVM args (Run Configurations → VM options).

**Причина 2.** XML не парсится (см. ниже).

---

### Симптом: XML не парсится / ошибка при инициализации screen

**Диагностика.** В IDEA подключи XSD к XML файлу — она подсветит невалидные теги/атрибуты.

В spell_editor_model.xml уже стоит:
```xml
<owo-ui xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
        xsi:noNamespaceSchemaLocation="https://raw.githubusercontent.com/wisp-forest/owo-lib/1.20/owo-ui.xsd">
```

Это даёт IDE-подсказки и проверку.

**Типичные причины невалидного XML:**

1. **Неверное значение enum-атрибута.**
   ```xml
   <flow-layout direction="up-down"/>  <!-- ✗ -->
   <flow-layout direction="vertical"/> <!-- ✓ -->
   ```
   Допустимые значения direction: `vertical`, `horizontal`, `vertical-flow`, `horizontal-flow`, `ltr-text-flow`, `rtl-text-flow`.

2. **Отсутствие обязательного `<children>` для контейнера.** FlowLayout без `<children>` валиден, но если вписать дочерние теги напрямую — XSD ругнётся:
   ```xml
   <flow-layout>
       <button>OK</button>     <!-- ✗ -->
   </flow-layout>

   <flow-layout>
       <children>
           <button>OK</button> <!-- ✓ -->
       </children>
   </flow-layout>
   ```

3. **Цвет в неверном формате.**
   ```xml
   <color>red</color>      <!-- ✓ named color -->
   <color>#FF0000</color>  <!-- ✓ RGB hex -->
   <color>#FFFF0000</color><!-- ✓ ARGB hex -->
   <color>FF0000</color>   <!-- ✗ нет # -->
   ```

4. **Sizing с method="content" + value.** `value` нужен только для `fixed`, `fill`, `expand`. Для `content` — `padding` (опционально):
   ```xml
   <horizontal method="content" padding="4"/>
   ```

5. **Неверный namespace в Identifier-атрибутах** (`item="minecraft:diamond"`, не `item="diamond"`).

---

## 10.4 Events / Drag

### Симптом: Drag не работает на DraggableContainer

**Причина 1.** `forehead-size` = 0. Это убирает drag handle полностью — `childAt()` всегда возвращает дочернего, не сам container.

```xml
<draggable forehead-size="0">  <!-- ✗ drag сломан -->
```

**Фикс.** Минимум 4-10 пикселей:
```xml
<draggable forehead-size="10">
```

**Причина 2.** Дочерний элемент перехватывает `mouseDown` и возвращает `true`. Например, кнопка внутри draggable съедает событие, drag не начинается.

**Понимание `childAt(x, y)`.** Метод определяет, какой компонент получит событие при клике. В DraggableContainer:
```java
@Override
public ParentComponent childAt(int x, int y) {
    if (this.isInBoundingBox(x, y) && y - this.y() < this.foreheadSize) {
        return this;        // forehead — drag
    }
    return super.childAt(x, y);  // ниже — обычная логика
}
```

Кликаешь в forehead-полосу сверху → получает `this` (draggable). Кликаешь в тело → дочерний элемент.

**Фикс.** Убедись, что drag-зона видна (например, серая полоса вверху), и кликай туда.

**Причина 3.** Контейнер не subscribed на mouseDrag. Если ты унаследовался от DraggableContainer и переопределил `onMouseDrag` — вызывай `super.onMouseDrag(...)`, иначе offset не накапливается.

---

### Симптом: Mouse-handler не срабатывает

**Причина 1.** Handler возвращает `false`, ивент идёт дальше, но parent тоже его не съедает. Если хочешь видеть лог — поставь `println` ДО return:

```kotlin
button.mouseDown().subscribe { x, y, btn ->
    println("clicked: $x, $y")  // ← должно появиться
    true
}
```

Если println не выводится — компонент не получает события вообще (см. причина 2).

**Причина 2.** Компонент перекрыт другим (z-order). В FlowLayout более поздние дети рисуются поверх ранних, и они же первыми получают клики. Если кнопка перекрыта прозрачным overlay — клики уйдут оверлею.

**Диагностика.** Поставь `Surface.outline` на overlay-компоненты — увидишь, что мешает.

**Причина 3.** Subscription отменена. Если где-то в коде вызывался `subscription.cancel()`, handler больше не работает.

---

### Симптом: KeyPress / CharTyped не приходят

**Причина 1.** Компонент не focusable. По умолчанию большинство компонентов возвращают `canFocus(...)` = `false`.

**Фикс.**
```kotlin
class MyComponent : ParentUIComponent() {
    override fun canFocus(source: FocusSource): Boolean {
        return source == FocusSource.MOUSE_CLICK || source == FocusSource.KEYBOARD_CYCLE
    }
}
```

**Причина 2.** Focus не получен. Запроси явно:
```kotlin
component.requestFocusInRoot()
```
после mount или по клику.

**Причина 3.** Другой компонент держит focus. Только один компонент может быть в focus за раз.

---

## 10.5 Performance / Live-reload

### Симптом: при каждом frame UI пересобирается, FPS падает

**Причина.** Тяжёлые операции в `inflate()`, `mount()` или `draw()`. Например, `for { parent.child(...) }` в draw — UI плодится бесконечно.

**Фикс.** Все операции мутации дерева делай **один раз** в `build(rootComponent)` или в обработчиках событий. В draw — только рендеринг.

---

### Симптом: Меняю XML — изменения не видны без перезапуска игры

**Фикс.** В dev замени `DataSource.asset(...)` на `DataSource.file(Path)`:

```kotlin
class SpellEditorScreen : BaseUIModelScreen<FlowLayout>(
    FlowLayout::class.java,
    if (FabricLoader.getInstance().isDevelopmentEnvironment) {
        DataSource.file(Paths.get("src/main/resources/assets/lethe/owo_ui/spell_editor_model.xml"))
    } else {
        DataSource.asset(Identifier.fromNamespaceAndPath("lethe", "spell_editor_model"))
    }
)
```

При открытии screen XML читается с диска заново. Сохрани файл → переоткрой UI (G → ESC → G) → видишь изменения без рестарта Minecraft.

**Альтернатива.** Команда `/owo ui-debug` (если включена в owo-lib testmod) даёт live-inspect компонентов.

---

## 10.6 Surface / Visual

### Симптом: Несколько `<surface>` блоков — рисуется только последний

**Причина.** В XML каждый `<surface>` **заменяет** предыдущий, не дополняет. Если хочешь несколько слоёв (например, panel + outline) — оборачивай в `<panel/><outline color="..."/>` внутри одного `<surface>`:

```xml
<flow-layout>
    <surface>
        <panel/>
        <outline color="white"/>
    </surface>
</flow-layout>
```

Они рисуются в порядке объявления — сначала panel (фон), сверху outline.

В коде:
```kotlin
component.surface(Surface.PANEL.and(Surface.outline(0xFFFFFFFF.toInt())))
```

`.and()` композирует surfaces.

---

### Симптом: Цвет неверный, прозрачность не работает

**Причина.** owo-ui принимает ARGB, не RGBA. Hex-цвет `#FF0000` без alpha трактуется как полностью непрозрачный (alpha=0xFF). Если хочешь полупрозрачный красный:

```xml
<color>#80FF0000</color>  <!-- alpha=0x80 (50%), red -->
```

В коде Kotlin:
```kotlin
val color = 0x80FF0000.toInt()  // alpha высоким байтом
component.surface(Surface.flat(color))
```

---

## 10.7 Templates

### Симптом: `<template>` не находится / NPE при `expandTemplate`

**Причина 1.** Template объявлен в одном файле, а используется в другом без импорта. Templates локальны для UIModel.

**Фикс.** Объяви template в том же XML файле, где используется. Или вынеси в отдельный файл и подключи:
```xml
<owo-ui xmlns:xsi="..." xsi:noNamespaceSchemaLocation="...">
    <templates>
        <import-from path="lethe:owo_ui/spell_block_template"/>
    </templates>
    ...
</owo-ui>
```

(Проверь точный синтаксис в XSD — на момент 26.1 import-from может быть не во всех версиях.)

**Причина 2.** Параметр template не передан.
```kotlin
model.expandTemplate(FlowLayout::class.java, "spell-block",
    mapOf("text" to "Attack")
    // забыл "color" → подстановка {{color}} останется буквальной строкой
)
```

**Фикс.** Передавай все параметры, которые ожидает template, или заведи default-значения через template structure.

---

## 10.8 Логирование и debug

**Включить подробное логирование owo-ui** (JVM args):
```
-Dowo.debug.uiErrors=true
-Dowo.debug.parsing=true
```

**Логировать дерево компонентов** при сборке:
```kotlin
override fun build(rootComponent: FlowLayout) {
    rootComponent.forEachDescendant { c ->
        println("${c.javaClass.simpleName} id=${c.id()} size=${c.width()}x${c.height()} pos=${c.x()},${c.y()}")
    }
}
```

**Включить визуальную обводку** на всех компонентах для отладки layout:
```kotlin
rootComponent.forEachDescendant { c ->
    if (c.surface() == Surface.BLANK) {
        c.surface(Surface.outline(0xFFFF00FF.toInt()))
    }
}
```

(Удали в production.)

---

## 10.9 Quick checklist

Если что-то не работает, пройди по списку:

- [ ] XML лежит в `src/main/resources/assets/<modid>/owo_ui/<name>.xml`
- [ ] `Identifier.fromNamespaceAndPath("<modid>", "<name>")` совпадает с путём файла
- [ ] XSD валидация в IDE проходит (нет красных подчёркиваний)
- [ ] Все `id` в XML уникальны
- [ ] `childById(Class, "id")` использует правильный класс компонента
- [ ] У компонентов с `Sizing.content()` есть содержимое
- [ ] У draggable-контейнеров `forehead-size` ≥ 4
- [ ] Mouse handlers возвращают `true` для consume
- [ ] Focus-зависимые компоненты переопределяют `canFocus`
- [ ] Мутации дерева во время событий обёрнуты в `parent.queue { }`
- [ ] DataSource.asset в production / DataSource.file в dev для живой перезагрузки

---

## Связанные главы

- Layout-проблемы → [01. Architecture](01-architecture.md), [06. Layout cookbook](06-layout-cookbook.md)
- XML невалиден → [02. XML reference](02-xml-reference.md)
- API не находит метод → [03. Code API](03-code-api.md)
- Template не раскрывается → [04. Templates](04-templates.md)
- Event не срабатывает → [05. Events and state](05-events-and-state.md)
- Drag-n-drop сломан → [07. Drag and drop](07-drag-and-drop.md)
- Сериализация не работает → [08. Spell data binding](08-spell-data-binding.md)
- Editor целиком не работает → [09. Spell editor walkthrough](09-spell-editor-walkthrough.md)

---

→ Возврат к [README.md](README.md).
