# 05. Events and state — события и реакция на действия пользователя

> Этот раздел описывает **систему событий** owo-ui: как навешать обработчики на любой компонент, какие сигнатуры у handler'ов, как работает propagation, как избежать утечек и antipatterns. В конце — компонент-специфичные удобные хелперы (`onPress` у кнопки, `onChanged` у текстбокса).

## Оглавление

1. [Модель: `EventSource<T>` и `subscribe`](#1-модель-eventsource-и-subscribe)
2. [Полный каталог из 10 типов событий](#2-полный-каталог-событий)
3. [Семантика возврата `boolean`](#3-семантика-возврата-boolean)
4. [Propagation — как событие гуляет по дереву](#4-propagation)
5. [Focus chain](#5-focus-chain)
6. [Component-specific удобства: `onPress`, `onChanged`](#6-component-specific-удобства)
7. [Mutating tree from handler — `queue`](#7-mutating-tree-from-handler)
8. [Cancel subscription — `Subscription.cancel()`](#8-cancel-subscription)
9. [Antipatterns](#9-antipatterns)

---

## 1. Модель: `EventSource<T>` и `subscribe`

Любой компонент даёт серию методов вида `event(): EventSource<EventType>`:

```kotlin
val sub = myButton.mouseDown().subscribe(
    MouseDown { click, doubled ->
        println("clicked button ${click.button()} at ${click.x()},${click.y()}")
        true   // consume — не передавать дальше
    }
)
```

**Ключевые типы:**
- `EventSource<T>` — wrapper, на который можно подписаться методом `subscribe(T)`
- `T` — функциональный интерфейс события (например, `MouseDown`)
- `Subscription` — handle, через который можно `cancel()` подписку

Источник: [`io.wispforest.owo.util.EventSource`](../../thirdparty/owo-lib/src/main/java/io/wispforest/owo/util/EventSource.java).

---

## 2. Полный каталог событий

10 типов, объявлены в [`io.wispforest.owo.ui.event.*`](../../thirdparty/owo-lib/src/main/java/io/wispforest/owo/ui/event/).

| Метод компонента | Тип события | Сигнатура handler'а | Возврат |
|---|---|---|---|
| `.mouseDown()` | `MouseDown` | `(MouseButtonEvent click, boolean doubled) -> boolean` | `true` = consume |
| `.mouseUp()` | `MouseUp` | `(MouseButtonEvent click) -> boolean` | `true` = consume |
| `.mouseDrag()` | `MouseDrag` | `(MouseButtonEvent click, double dX, double dY) -> boolean` | `true` = consume |
| `.mouseScroll()` | `MouseScroll` | `(double mouseX, double mouseY, double amount) -> boolean` | `true` = consume |
| `.mouseEnter()` | `MouseEnter` | `() -> Unit` | void |
| `.mouseLeave()` | `MouseLeave` | `() -> Unit` | void |
| `.keyPress()` | `KeyPress` | `(KeyEvent input) -> boolean` | `true` = consume |
| `.charTyped()` | `CharTyped` | `(CharacterEvent input) -> boolean` | `true` = consume |
| `.focusGained()` | `FocusGained` | `(FocusSource source) -> Unit` | void |
| `.focusLost()` | `FocusLost` | `() -> Unit` | void |

`MouseButtonEvent`, `KeyEvent`, `CharacterEvent` — vanilla Minecraft input-классы (`net.minecraft.client.input.*`).

### 2.1. Что такое `MouseButtonEvent`

Содержит:
- `button()` — номер кнопки (`0` = ЛКМ, `1` = ПКМ, `2` = СКМ)
- `x()`, `y()` — координаты в окне Minecraft (не в компоненте!)

Чтобы перевести в координаты компонента:
```kotlin
val localX = click.x() - component.x()
val localY = click.y() - component.y()
```

### 2.2. Что такое `KeyEvent`

- `keyCode()` — GLFW keycode (например, `GLFW.GLFW_KEY_ESCAPE`, `GLFW.GLFW_KEY_ENTER`)
- `scanCode()` — physical scancode
- `modifiers()` — битовая маска (`GLFW.GLFW_MOD_SHIFT`, `GLFW.GLFW_MOD_CONTROL`, ...)

### 2.3. Что такое `CharacterEvent`

- `codePoint()` — Unicode codepoint введённого символа
- `modifiers()` — модификаторы

`CharTyped` срабатывает только для печатных символов; `KeyPress` — для всех клавиш (включая управляющие).

---

## 3. Семантика возврата `boolean`

**`true`** — событие **поглощено**, дальнейшая обработка прекращается. Родитель получит сигнал «обработано».

**`false`** — событие **не поглощено**, продолжает propagation вверх (к родителю).

`mouseEnter`, `mouseLeave`, `focusGained`, `focusLost` — **void**. Их назначение — отслеживать состояние, не блокировать ничего.

```kotlin
spellBlock.mouseDown().subscribe(MouseDown { click, doubled ->
    if (click.button() == 0) {
        selectBlock(spellBlock)
        true     // не пропускать клик дальше — мы выделили блок
    } else {
        false    // ПКМ — пусть обрабатывает родитель (например, контекстное меню)
    }
})
```

### 3.1. Что значит «consume» практически

owo-ui сначала пытается доставить событие самому глубокому компоненту под курсором. Если он вернул `true` — propagation останавливается. Если `false` — событие переходит к родителю, и так до root.

Это работает по-разному для разных типов событий — детали в [§4](#4-propagation).

---

## 4. Propagation

### 4.1. Mouse-события

Owo-ui делает **hit-testing**: находит самый глубокий компонент, под которым курсор, и доставляет событие ему. Если он не consume'ит — событие propagation'ится к родителю.

```
        ┌── flow-layout (root) ──────────┐
        │                                │
        │   ┌── canvas ────────────┐     │
        │   │                      │     │
        │   │  [spell block]       │     │
        │   │                      │     │
        │   └──────────────────────┘     │
        └────────────────────────────────┘

клик на [spell block]:
  → spell block.mouseDown   (если consume → стоп)
  → canvas.mouseDown        (если consume → стоп)
  → root.mouseDown          (если consume → стоп)
  → screen-level handlers
```

### 4.2. Keyboard-события

Идут к **focused** компоненту, **не** к тому, под которым курсор. Если у focused компонента нет handler'а или он вернул `false` — propagation идёт к его родителю.

Если **никто** не focused — keyboard события доходят до screen, где может быть глобальный shortcut.

### 4.3. Focus-события

`focusGained`/`focusLost` срабатывают на самом компоненте — propagation нет. Это уведомление о смене состояния, не действие.

### 4.4. `mouseEnter` / `mouseLeave`

Срабатывают только на самом компоненте, под которым курсор сейчас (только что вошёл / только что вышел). Они **не** propagation'ятся к родителю.

Чтобы родитель знал о hover'е — подпишись на детей напрямую или используй `mouseDown` с глобальным мониторингом.

---

## 5. Focus chain

### 5.1. `canFocus(source)`

`UIComponent.canFocus(FocusSource source) -> boolean`. По умолчанию `false` для большинства компонентов; `true` у text-box'ов, кнопок, чекбоксов, slider'ов и подобных.

```kotlin
// Сделать кастомный компонент focusable:
override fun canFocus(source: FocusSource): Boolean = true
```

`FocusSource` — enum с двумя значениями ([UIComponent.java:632](../../thirdparty/owo-lib/src/main/java/io/wispforest/owo/ui/core/UIComponent.java)):

```
FocusSource.MOUSE_CLICK    — focus получен после клика
FocusSource.KEYBOARD_CYCLE — focus получен через Tab
```

### 5.2. Запросить focus программно

```kotlin
myTextBox.requestFocusInRoot()
```

После этого все keyboard-события начинают идти к `myTextBox` (или в его сторону, см. propagation).

### 5.3. Слушать смену focus

```kotlin
myTextBox.focusGained().subscribe(FocusGained { source ->
    println("focused via $source")
    inspector.highlightFor(myTextBox)
})

myTextBox.focusLost().subscribe(FocusLost {
    saveCurrentParameter()
})
```

---

## 6. Component-specific удобства

Часто используемые компоненты имеют **готовые методы** для типичных подписок. Они короче и точнее, чем общий `subscribe`.

### 6.1. `ButtonComponent.onPress(handler)`

```kotlin
val saveBtn: ButtonComponent = root.childById(ButtonComponent::class.java, "save-btn")
saveBtn.onPress { btn ->
    saveSpell()
}
```

`onPress` принимает `Consumer<ButtonComponent>`. Срабатывает на ЛКМ-клик и Enter (когда кнопка focused).

### 6.2. `CheckboxComponent.onChanged(handler)`

```kotlin
val checkbox: CheckboxComponent = root.childById(CheckboxComponent::class.java, "night-only")
checkbox.onChanged().subscribe { isChecked ->
    spellNode.condition.nightOnly = isChecked
}
```

`onChanged()` возвращает `EventSource<Consumer<Boolean>>`-подобный поток. Точные сигнатуры зависят от версии lib.

### 6.3. `TextBoxComponent.onChanged(handler)`

```kotlin
val nameBox: TextBoxComponent = root.childById(TextBoxComponent::class.java, "spell-name")
nameBox.onChanged().subscribe { newText ->
    currentSpell.name = newText
}
```

Срабатывает на каждое изменение текста (включая backspace, paste).

### 6.4. `SliderComponent.onChanged(handler)`

```kotlin
val volumeSlider = root.childById(VanillaWidgetComponent.Slider::class.java, "volume")
volumeSlider.onChanged().subscribe { newValue ->
    AudioConfig.volume = newValue
}
```

### 6.5. `SlimSliderComponent.onChanged(handler)`

То же самое для тонкого слайдера.

```kotlin
val damageSlider = root.childById(SlimSliderComponent::class.java, "damage")
damageSlider.onChanged().subscribe { value ->
    spellNode.params["amount"] = value.toInt()
}
```

### 6.6. `DropdownComponent` — entry callbacks

Dropdown управляется через билдеры в коде:

```kotlin
val dropdown = UIComponents.dropdown(Sizing.content())
    .button(TextComponent.literal("hold")) { spellNode.trigger = "hold" }
    .button(TextComponent.literal("attack")) { spellNode.trigger = "attack" }
    .checkbox(TextComponent.literal("night-only"), false) { checked ->
        spellNode.nightOnly = checked
    }
    .divider()
    .nested(TextComponent.literal("advanced")) { sub ->
        sub.button(TextComponent.literal("tick")) { spellNode.trigger = "tick" }
    }
```

Точная сигнатура — смотри `DropdownComponent` в твоей версии lib.

---

## 7. Mutating tree from handler

Нельзя просто так удалить компонент из обработчика, который сам на нём — может сломать iteration owo-ui.

### 7.1. Безопасно: через `queue { ... }`

```kotlin
deleteBtn.onPress {
    canvas.queue {
        canvas.removeChild(blockComponent)
    }
}
```

`ParentComponent.queue { ... }` откладывает операцию до конца текущего event pass'а. После того, как все handler'ы отработали, owo-ui выполняет очередь.

### 7.2. Когда без `queue` — безопасно

- Добавление детей (`canvas.child(c)`) — обычно ок, layout пересчитается
- Изменение свойств (color, sizing, padding) — ок
- Изменение `id`, navigation параметров — ок

### 7.3. Когда `queue` обязателен

- `removeChild(this)` (компонент удаляет сам себя)
- `clearChildren()` контейнера, в котором сейчас итерируется событие
- Перепарентинг (move) — потому что это `removeChild` + `child`

---

## 8. Cancel subscription

`subscribe` возвращает `EventSource<T>.Subscription`:

```kotlin
val sub = myComponent.mouseDown().subscribe(MouseDown { _, _ -> false })

// потом, когда хочешь отписаться:
sub.cancel()
```

### 8.1. Когда отписываться

- Когда компонент **уничтожается** (например, перепарентится в другое место и логика становится неактуальной)
- Когда подписка **временная** (например, ловишь следующее `mouseUp` для drag-эффекта, потом сразу отписываешься)

Если компонент не пересоздаётся за время жизни экрана — отписываться не нужно. owo-ui чистит всё при `removed()`.

### 8.2. Пример: одноразовый mouseUp listener

```kotlin
fun startDragSnap(block: SpellBlockComponent) {
    val rootSub = root.mouseUp().subscribe(MouseUp { click ->
        snapBlockToNearestAnchor(block, click.x(), click.y())
        true
    })

    // отписываемся после первого срабатывания, чтобы не ловить следующие mouseUp'ы
    val savedSub = rootSub
    val wrapped = MouseUp { click ->
        savedSub.cancel()
        snapBlockToNearestAnchor(block, click.x(), click.y())
        true
    }
    // (упрощённый код; в реальности нужно сохранять Subscription до подписки)
}
```

Более аккуратный вариант — хранить `var sub: Subscription? = null` в поле и присваивать после `subscribe`:

```kotlin
private var pendingDragSub: EventSource<MouseUp>.Subscription? = null

fun startDragSnap(block: SpellBlockComponent) {
    pendingDragSub = root.mouseUp().subscribe(MouseUp { click ->
        pendingDragSub?.cancel()
        pendingDragSub = null
        snapBlockToNearestAnchor(block, click.x(), click.y())
        true
    })
}
```

---

## 9. Antipatterns

### ❌ Подписка в `draw`/`render`

`draw` вызывается каждый кадр. Если в нём `mouseDown().subscribe(...)` — каждый кадр добавляется новая подписка, утечка обработчиков.

**Подписки делаются только в `build(rootComponent)` или в setup-методах screen'а, вызываемых однократно.**

### ❌ Изменение state'а из `mouseEnter` без проверки

```kotlin
block.mouseEnter().subscribe {
    block.surface(Surface.PANEL.and(Surface.outline(0xffffff00.toInt())))
}
```

Если `mouseEnter` срабатывает несколько раз подряд (флаппинг при движении курсора у границы) — surface присваивается каждый раз. Это **не утечка** (присваивание идемпотентно), но если внутри лямбды есть аллокации (создание нового `Surface`) — мусор копится.

Лучше:
```kotlin
private val highlightedSurface = Surface.PANEL.and(Surface.outline(0xffffff00.toInt()))
block.mouseEnter().subscribe { block.surface(highlightedSurface) }
block.mouseLeave().subscribe { block.surface(Surface.PANEL) }
```

### ❌ Капчура `this` от composable виджета

Если у тебя кастомный компонент-наследник `DraggableContainer`, и его handler ссылается на field'ы инстанса — это нормально. Но если этот компонент удаляется из дерева, а подписка живёт — held reference. Лечится `Subscription.cancel()` в `dismount()`.

### ❌ `requestFocusInRoot()` в каждом кадре

То же, что и подписка в `draw` — крадёт focus постоянно. Делается единожды.

### ❌ Игнорировать `consume` в drag-handler'ах

Если drag-handler возвращает `false`, родительский scroll начнёт прокручиваться при попытке перетащить блок. Drag всегда consume'ит mouseDrag.

```kotlin
draggable.mouseDrag().subscribe(MouseDrag { _, _, _ -> true })   // обязательно true
```

---

## Cross-links

- [03. Code API](03-code-api.md) — как достать компонент по `id`, чтобы подписаться
- [07. Drag and drop](07-drag-and-drop.md) — реальное использование `mouseDown`/`mouseUp` для Scratch-style snap
- [09. Spell editor walkthrough](09-spell-editor-walkthrough.md) — все обработчики собранного редактора в одном месте
- [10. Troubleshooting](10-troubleshooting.md) — что делать, когда событие не доходит до handler'а

→ Следующий: [06. Layout cookbook](06-layout-cookbook.md).
