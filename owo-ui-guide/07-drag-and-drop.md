# 07. Drag and drop — перетаскивание и Scratch-style snap

> **Критический раздел.** Native owo-lib даёт только базовый drag через `DraggableContainer` — без snap, auto-attach, drop-zones, валидации совместимости. Здесь — полный разбор, как это устроено, и как поверх собрать **Scratch-style auto-attach** для редактора заклинаний.

## Оглавление

1. [Анатомия `DraggableContainer` (полный разбор source)](#1-анатомия-draggablecontainer)
2. [Базовое использование: XML и Kotlin](#2-базовое-использование)
3. [«Forehead» — drag-handle](#3-forehead--drag-handle)
4. [Координатная модель: baseX/baseY vs xOffset/yOffset](#4-координатная-модель)
5. [Drag из палитры → клон на canvas](#5-drag-из-палитры--клон-на-canvas)
6. [Scratch-style snap/auto-attach: архитектура](#6-scratch-style-snap-архитектура)
7. [Реализация: `SpellBlockComponent`](#7-реализация-spellblockcomponent)
8. [Подсветка целевого anchor'а во время drag'а](#8-подсветка-целевого-anchora)
9. [Проверка совместимости фаз](#9-проверка-совместимости-фаз)
10. [Удаление: drag за пределы canvas](#10-удаление-drag-за-пределы-canvas)

---

## 1. Анатомия `DraggableContainer`

Полный source — [99 строк](../../thirdparty/owo-lib/src/main/java/io/wispforest/owo/ui/container/DraggableContainer.java). Разберём ключевое:

### 1.1. Сигнатура

```java
public class DraggableContainer<C extends UIComponent> extends WrappingParentUIComponent<C> {
    protected int foreheadSize = 10;
    protected int baseX = 0, baseY = 0;
    protected double xOffset = 0, yOffset = 0;
}
```

- `WrappingParentUIComponent<C>` — обёртка вокруг **одного** ребёнка `C` (это и есть «то, что таскается»)
- `foreheadSize` — высота полоски сверху, по которой можно «зацепить» компонент мышью (по умолчанию 10 px)
- `baseX/baseY` — позиция, рассчитанная layout-движком (ровно там, где компонент **должен быть** по логике родителя)
- `xOffset/yOffset` — накопленный сдвиг от drag'а

### 1.2. `onMouseDrag` — что делает drag

```java
@Override
public boolean onMouseDrag(MouseButtonEvent click, double deltaX, double deltaY) {
    this.xOffset += deltaX;
    this.yOffset += deltaY;

    super.updateX((int) (this.baseX + Math.round(this.xOffset)));
    super.updateY((int) (this.baseY + Math.round(this.yOffset)));
    return super.onMouseDrag(click, deltaX, deltaY);
}
```

Каждый event'движения:
1. Аккумулирует сдвиг в `xOffset`/`yOffset`
2. Просит у `super` обновить экранные координаты как `base + offset`
3. Возвращает результат базового обработчика (обычно `true`)

### 1.3. `childAt(x, y)` — почему forehead перехватывает клики

```java
@Override
public @Nullable UIComponent childAt(int x, int y) {
    if (this.isInBoundingBox(x, y) && y - this.y < this.foreheadSize) {
        return this;          // курсор в верхней полосе — захватываем drag
    }
    return super.childAt(x, y);  // иначе — передаём детям
}
```

Если курсор в верхней полоске высотой `foreheadSize` — owo-ui считает «целью клика» **сам контейнер**, а не его внутренних детей. Это даёт «титульную полоску», за которую таскаешь.

> Если внутренний ребёнок — кнопка или text-box, ты можешь кликать по ней (нижняя часть контейнера). Если ставить `foreheadSize=0`, drag захватывает в любом месте, но клик по дочерним элементам тоже сработает.

### 1.4. `updateX/updateY` — как layout перевычисляет позицию

```java
@Override
public void updateX(int x) {
    this.baseX = x;
    super.updateX((int) (x + Math.round(this.xOffset)));
}
```

Когда родитель пересчитывает layout — он вызывает `updateX(N)`. Контейнер **сохраняет** N как `baseX`, но реальная экранная позиция = `baseX + xOffset` (то есть учитывает накопленный drag).

**Следствие:** если перепарентить компонент в новый контейнер — `xOffset/yOffset` остаются ненулевыми, и блок «улетит» относительно новой логической позиции. **Перед перепарентингом** обнули offset:

```kotlin
draggable.xOffset = 0.0
draggable.yOffset = 0.0
```

(Поля `protected`, но из Kotlin-наследника доступны напрямую.)

### 1.5. `padding` и forehead

```java
@Override
public ParentUIComponent padding(Insets padding) {
    return super.padding(Insets.of(padding.top() + this.foreheadSize, ...));
}
```

`foreheadSize` автоматически добавляется к top-padding'у. Это значит: внутренний контент **отодвигается** на `foreheadSize` пикселей от верха, освобождая место для титульной полоски. Не учитывай это вручную.

---

## 2. Базовое использование

### 2.1. XML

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

XSD: [строки 812-824](../../thirdparty/owo-lib/owo-ui.xsd).

**Внимание:** `<draggable>` принимает **один прямой ребёнок** (без `<children>`-обёртки).

### 2.2. Kotlin

```kotlin
import io.wispforest.owo.ui.component.UIComponents
import io.wispforest.owo.ui.container.UIContainers
import net.minecraft.network.chat.Component as TextComponent

val draggable = UIContainers.draggable(
    Sizing.content(),
    Sizing.content(),
    UIContainers.verticalFlow(Sizing.content(), Sizing.content())
        .child(UIComponents.label(TextComponent.literal("I can be dragged")))
        .padding(Insets.of(4))
        .surface(Surface.PANEL)
).foreheadSize(10)

canvas.child(draggable)
```

> **Имена факторий: `UIContainers` / `UIComponents`** — не `Containers`/`Components`. Это распространённая опечатка.

---

## 3. «Forehead» — drag-handle

| `foreheadSize` | Поведение |
|---|---|
| `0` | drag захватывает в **любой точке** компонента. Клики по дочерним кнопкам/полям — работают (потому что приоритет у детей). Удобно для блоков без интерактивных детей. |
| `10` (default) | верхняя полоса 10 px — drag-handle. Под ней — обычный hit-test для детей. |
| `> высоты блока` | весь блок — drag-handle. То же, что `0` практически. |

В редакторе заклинаний удобно ставить `foreheadSize=0` — таскать можно за всю карточку, поскольку в карточке нет других кликабельных элементов кроме самой карточки.

---

## 4. Координатная модель

```
                       Окно Minecraft (0,0 — top-left)
       ┌────────────────────────────────────────────────────────┐
       │                                                        │
       │   Canvas (parent, baseX/baseY определяет layout)      │
       │   ┌──────────────────────────────────────────┐        │
       │   │                                          │        │
       │   │  baseX = 100  ← где блок «должен» быть   │        │
       │   │       ┌─────────┐                        │        │
       │   │       │ Block A │  ← layout-position     │        │
       │   │       └─────────┘                        │        │
       │   │                                          │        │
       │   │  baseX + xOffset = 180 (после drag'а)   │        │
       │   │              ┌─────────┐                 │        │
       │   │              │ Block A │  ← visual      │        │
       │   │              └─────────┘                 │        │
       │   │                                          │        │
       │   └──────────────────────────────────────────┘        │
       └────────────────────────────────────────────────────────┘
```

Хочешь узнать **визуальное** положение блока — `block.x()`, `block.y()`. Хочешь узнать **где он по logic'е родителя** — `block.baseX()`, `block.baseY()`.

В большинстве кейсов snap-логики достаточно `block.x()` / `block.y()`.

---

## 5. Drag из палитры → клон на canvas

В Scratch есть приём: блок в палитре «не двигается»; при попытке drag'а — рождается **клон**, который оказывается под курсором и продолжает drag.

### 5.1. Стратегия

1. Палитра содержит обычные не-drag'аемые компоненты (просто карточки)
2. На каждой карточке `mouseDown().subscribe(...)` → создание `DraggableContainer`-клона на canvas в позиции курсора
3. Сразу же на новом draggable вызываем «начать drag», передавая эстафету event'у

### 5.2. Реализация

```kotlin
private fun makePaletteEntry(nt: NodeType): UIComponent {
    val card = UIContainers.horizontalFlow(Sizing.content(4), Sizing.content(4))
        .child(UIComponents.box(Sizing.fixed(4), Sizing.fill(100))
            .color(phaseColor(nt.phase))
            .fill(true))
        .child(UIComponents.label(TextComponent.literal(nt.id)))
        .gap(4)
        .padding(Insets.of(2))
        .surface(Surface.PANEL)
        .cursorStyle(CursorStyle.HAND)

    card.mouseDown().subscribe(MouseDown { click, doubled ->
        if (click.button() != 0) return@MouseDown false

        // создаём клон на canvas
        val clone = makeCanvasBlock(nt)
        canvas.child(clone)

        // позиционируем клон под курсор (compute relative to canvas)
        val cx = click.x().toInt() - canvas.x() - 8  // x() возвращает double
        val cy = click.y().toInt() - canvas.y() - 8
        clone.positioning(Positioning.absolute(cx, cy))

        // переводим focus и продолжаем drag
        clone.requestFocusInRoot()

        // owo-ui сам начнёт принимать mouseDrag для clone, потому что фокус на нём
        true
    })

    return card
}

private fun makeCanvasBlock(nt: NodeType): SpellBlockComponent {
    val block = SpellBlockComponent(nt, canvas)
    return block
}
```

> **Цвет фазы.** В Lethe `NodePhase` не несёт цвет — заведи локальную таблицу `PHASE_COLORS: Map<NodePhase, Int>` в companion object и обращайся через `phaseColor(nt.phase)` (см. финальный код в §7).

> **Важно:** клон должен быть `SpellBlockComponent` (наследник `DraggableContainer`), чтобы поддерживать snap. Сама палитра — обычные компоненты.

### 5.3. Альтернатива: hand-off через положение клона

Иногда стандартного `requestFocusInRoot()` недостаточно — owo-ui не сразу подхватывает drag. Универсальный fallback: палитра-карточка сама — `DraggableContainer`, но в `mouseUp` она **возвращается на место** (если была брошена не на canvas) или клонируется в canvas (если на canvas):

```kotlin
val draggable = UIContainers.draggable(Sizing.content(), Sizing.content(), card)
draggable.mouseUp().subscribe(MouseUp { click ->
    if (canvas.isInBoundingBox(click.x().toInt(), click.y().toInt())) {
        // создать клон на canvas в том же месте
        val clone = makeCanvasBlock(nt)
        clone.positioning(Positioning.absolute(
            click.x().toInt() - canvas.x() - 8,
            click.y().toInt() - canvas.y() - 8
        ))
        canvas.child(clone)
    }
    // вернуть оригинал на место
    draggable.xOffset = 0.0
    draggable.yOffset = 0.0
    draggable.updateX(draggable.baseX)
    draggable.updateY(draggable.baseY)
    true
})
```

Этот вариант проще и надёжнее.

---

## 6. Scratch-style snap: архитектура

### 6.1. Концепции

- **Anchor** — точка на блоке, к которой **другие блоки могут прицепиться**. Чаще всего «нижний край» (next-block) и «правый край» (input-arg).
- **Snap distance** — пороговое расстояние (~15 px), в пределах которого происходит auto-attach.
- **Snap target** — anchor другого блока, ближайший к anchor'у нашего блока.

```
   ┌─────────────┐
   │  block A    │
   │             │     ←── anchor A.next (нижний край)
   ├─────────────┤
        ↑
        | если drop'аем block B в эту зону → snap
        ↓
   ┌─────────────┐
   │  block B    │
   │             │
   └─────────────┘
```

### 6.2. Алгоритм

```
ON mouseUp каждого draggable spell-block:
    1. Собрать все spell-block'и на canvas
    2. Для каждого — посчитать anchor'ы (top, bottom, [side])
    3. Для нашего блока — anchor "top"
    4. Найти ближайший к нашему top'у `bottom` другого блока
    5. Если distance < SNAP_THRESHOLD:
        a. Проверить совместимость фаз (см. §9)
        b. Если ок — перепарентить наш блок в "слот" под целевым (или
           установить positioning так, чтобы он встал точно под целевым)
        c. Сбросить xOffset/yOffset
        d. Обновить логическую модель Spell
    6. Иначе — оставить блок на свободной позиции
```

### 6.3. Структура данных на canvas

Здесь две стратегии:

#### 6.3.1. Свободные блоки + спарсить связи по позиции

Все блоки — свободные `DraggableContainer`'ы прямо в canvas. Связи определяются геометрически в момент сериализации (соседние блоки = связаны).

**Плюсы:** просто реализовать.
**Минусы:** хрупко при автоматическом layout'е, неочевидные глюки при пересчёте.

#### 6.3.2. Snap = реальное перепарентирование в Phase-цепочки

Каждая последовательность блоков одной фазы — отдельный `<flow-layout direction="vertical">`. Snap = `removeChild(this)` + `child(N, this)` в нужный flow.

**Плюсы:** структура отображения = структура данных. Легко сериализовать.
**Минусы:** больше кода.

**Рекомендация:** начни с **6.3.2** — это надёжнее.

---

## 7. Реализация: `SpellBlockComponent`

Кастомный наследник `DraggableContainer`, специализированный под Lethe.

```kotlin
package com.dzero.lethe.client.gui

import com.dzero.lethe.spell.NodePhase
import com.dzero.lethe.spell.NodeType
import io.wispforest.owo.ui.component.UIComponents
import io.wispforest.owo.ui.container.UIContainers
import io.wispforest.owo.ui.container.DraggableContainer
import io.wispforest.owo.ui.container.FlowLayout
import io.wispforest.owo.ui.core.Color
import io.wispforest.owo.ui.core.Insets
import io.wispforest.owo.ui.core.Positioning
import io.wispforest.owo.ui.core.Sizing
import io.wispforest.owo.ui.core.Surface
import io.wispforest.owo.ui.core.UIComponent
import io.wispforest.owo.ui.event.MouseUp
import net.minecraft.network.chat.Component
import java.util.UUID

class SpellBlockComponent(
    val nodeType: NodeType,
    val canvas: FlowLayout,
    val onSnap: (block: SpellBlockComponent, target: SpellBlockComponent?) -> Unit = { _, _ -> },
) : DraggableContainer<FlowLayout>(
    Sizing.content(),
    Sizing.content(),
    buildContent(nodeType),
) {

    val blockUuid: UUID = UUID.randomUUID()
    val params: MutableMap<String, Int> = mutableMapOf()

    var attachedBelow: SpellBlockComponent? = null   // следующий блок в цепочке
    var attachedAbove: SpellBlockComponent? = null   // предыдущий

    init {
        foreheadSize(0)        // тащить за весь блок
        surface(Surface.PANEL)
        padding(Insets.of(3))

        mouseUp().subscribe(MouseUp { click ->
            allBlocksOnCanvas().forEach { it.surface(Surface.PANEL) }
            // isInBoundingBox(double, double) — click.x()/y() уже double
            if (!canvas.isInBoundingBox(click.x(), click.y())) {
                detachAndRemove()
            } else {
                handleSnapOnDrop()
            }
            true
        })
    }

    fun allBlocksOnCanvas(): List<SpellBlockComponent> {
        // collectDescendants(ArrayList) — accumulator pattern, не filter by Class
        val acc = ArrayList<UIComponent>()
        canvas.collectDescendants(acc)
        return acc.filterIsInstance<SpellBlockComponent>()
    }

    private fun detachAndRemove() {
        attachedAbove?.attachedBelow = null
        attachedBelow?.let { below -> below.attachedAbove = null }
        canvas.queue { canvas.removeChild(this) }
    }

    private fun handleSnapOnDrop() {
        val target = findNearestSnapTarget()
        if (target != null) {
            performSnap(target)
        }
        onSnap(this, target)
    }

    private fun findNearestSnapTarget(): SpellBlockComponent? {
        // anchor нашего блока: верхняя середина
        val myTopX = this.x() + this.width() / 2
        val myTopY = this.y()

        var best: SpellBlockComponent? = null
        var bestDist = SNAP_THRESHOLD.toDouble() + 1.0

        allBlocksOnCanvas().forEach { other ->
            if (other === this || other.attachedBelow != null) return@forEach   // уже занят

            // anchor цели: нижняя середина
            val targetX = other.x() + other.width() / 2
            val targetY = other.y() + other.height()

            val dist = Math.hypot(
                (myTopX - targetX).toDouble(),
                (myTopY - targetY).toDouble(),
            )
            if (dist < bestDist && phasesCompatible(other.nodeType.phase, this.nodeType.phase)) {
                best = other
                bestDist = dist
            }
        }

        return best
    }

    private fun performSnap(target: SpellBlockComponent) {
        // 1. отвязать от старого «выше»
        attachedAbove?.attachedBelow = null

        // 2. установить новые связи
        this.attachedAbove = target
        target.attachedBelow = this

        // 3. позиционировать визуально под target'ом
        xOffset = 0.0
        yOffset = 0.0
        positioning(
            Positioning.absolute(
                target.baseX(),
                target.baseY() + target.height() + 2,
            ),
        )
    }

    companion object {
        const val SNAP_THRESHOLD = 15

        // NodePhase в Lethe не несёт color — таблица локально:
        private val PHASE_COLORS: Map<NodePhase, Int> = mapOf(
            NodePhase.TRIGGER     to 0xFFE74C3C.toInt(),
            NodePhase.CONDITION   to 0xFFF1C40F.toInt(),
            NodePhase.EFFECT      to 0xFF3498DB.toInt(),
            NodePhase.TARGET      to 0xFF2ECC71.toInt(),
            NodePhase.TERMINATION to 0xFF9B59B6.toInt(),
        )

        private fun phaseColor(phase: NodePhase): Color =
            Color.ofArgb(PHASE_COLORS.getValue(phase))

        // у NodeType только id ("lethe:fire_damage") и description; displayName нет
        private fun displayLabel(nt: NodeType): String =
            nt.id.substringAfter(':')

        private fun buildContent(nt: NodeType): FlowLayout =
            // apply { } сохраняет тип FlowLayout — иначе .padding() сужает результат
            // до ParentUIComponent (BaseParentUIComponent.padding возвращает интерфейс)
            UIContainers.horizontalFlow(Sizing.content(), Sizing.content()).apply {
                gap(4)
                padding(Insets.of(3))
                child(
                    UIComponents.box(Sizing.fixed(4), Sizing.fill(100))
                        .color(phaseColor(nt.phase))
                        .fill(true),
                )
                child(
                    UIComponents.label(Component.literal(displayLabel(nt)))
                        .shadow(true),
                )
            }

        private fun phasesCompatible(targetPhase: NodePhase, droppedPhase: NodePhase): Boolean {
            val t = targetPhase.order
            val d = droppedPhase.order
            return d == t || d == t + 1
        }
    }
}
```

> **Шпаргалка по граблям:**
> - `UIContainers` / `UIComponents` (а не `Containers`/`Components`)
> - `MouseUp`-сигнатура: `(click: MouseButtonEvent) -> Boolean` — без `doubled` (он только в `MouseDown`)
> - `MouseButtonEvent.x()/y()` → `double`. Для `isInBoundingBox(double, double)` передавай как есть; для `Positioning.absolute(int, int)` — `.toInt()`
> - `collectDescendants(ArrayList<UIComponent>)` — accumulator (записывает в переданный список), а не filter by Class. Фильтруй потом через `filterIsInstance<T>()`
> - `NodePhase.color` и `NodeType.displayName` — **не существуют** в Lethe. Заведи локально (см. companion)
> - `BaseParentUIComponent.padding(Insets)` возвращает `ParentUIComponent`, а не subclass. Если хочешь сохранить тип `FlowLayout` после chain — оборачивай в `.apply { }` или кастуй `as FlowLayout`

### 7.1. Регистрация на canvas

```kotlin
private fun spawnBlockOnCanvas(nt: NodeType, x: Int, y: Int) {
    val block = SpellBlockComponent(nt, canvas, ::onSpellBlockSnapped)
    block.positioning(Positioning.absolute(x, y))
    canvas.child(block)
}

private fun onSpellBlockSnapped(block: SpellBlockComponent, target: SpellBlockComponent?) {
    if (target != null) {
        println("snapped ${block.nodeType.id} below ${target.nodeType.id}")
    }
    // обновить модель Spell — см. 08-spell-data-binding.md
    rebuildSpellFromCanvas()
}
```

---

## 8. Подсветка целевого anchor'а

Во время drag'а полезно **подсвечивать** место, куда блок прилипнет, если отпустить сейчас.

### 8.1. Подписка на mouseDrag

```kotlin
mouseDrag().subscribe(MouseDrag { _, _, _ ->
    val target = findNearestSnapTarget()
    allBlocksOnCanvas().forEach { other ->
        other.surface(if (other === target) HIGHLIGHT_SURFACE else Surface.PANEL)
    }
    false   // не consume — пусть DraggableContainer.onMouseDrag тоже отработает
})

mouseUp().subscribe(MouseUp { _ ->
    // снять подсветку со всех
    allBlocksOnCanvas().forEach { it.surface(Surface.PANEL) }
    handleSnapOnDrop()
    true
})

companion object {
    val HIGHLIGHT_SURFACE: Surface = Surface.PANEL.and(Surface.outline(0xFFFFAA00.toInt()))
}
```

> `allBlocksOnCanvas()` — это helper из §7, который оборачивает `collectDescendants(ArrayList) → filterIsInstance<SpellBlockComponent>()`. Не путай с несуществующим `collectDescendants(Class)`.

> Возврат `false` из `mouseDrag` важен: иначе `DraggableContainer.onMouseDrag` (родительская реализация) не сработает и блок не сдвинется.

Однако из подписки во **внешнем** subscribe (`mouseDrag().subscribe(...)`) `super.onMouseDrag` вызывается всегда — owo-ui диспатчит подписчиков **до** или **после** override'а в зависимости от типа. На практике: возвращай `false`, чтобы избежать «consume двойного клика».

### 8.2. Альтернатива: рисовать подсветку поверх

Если не хочешь менять `surface` (например, она должна оставаться панелью + outline активного блока), рисуй overlay в `draw`:

```kotlin
override fun draw(graphics: OwoUIGraphics, mouseX: Int, mouseY: Int, partialTicks: Float, delta: Float) {
    super.draw(graphics, mouseX, mouseY, partialTicks, delta)
    if (isHoveredAsSnapTarget) {
        graphics.drawRect(this.x(), this.y(), this.width(), this.height(), 0xffffaa00.toInt())
    }
}
```

(Метод `drawRect` — упрощённый псевдокод; используй `graphics.fill(...)` или `graphics.drawHorizontalLine(...)` в зависимости от actual API в твоей версии lib.)

---

## 9. Проверка совместимости фаз

Spell в Lethe — это DAG из 5 фаз: `TRIGGER → CONDITION → EFFECT → TARGET → TERMINATION`. Snap-валидация:

| Что снап'ит на что | Можно? |
|---|---|
| `TRIGGER` → ничего сверху (root) | ✅ (sets-up chain) |
| `CONDITION` → `TRIGGER`, `CONDITION` | ✅ |
| `EFFECT` → `TRIGGER`, `CONDITION`, `EFFECT` | ✅ |
| `TARGET` → `EFFECT`, `TARGET` | ✅ |
| `TERMINATION` → `TARGET`, `TERMINATION` | ✅ |
| Любое → не-следующая фаза | ❌ |

```kotlin
private fun phasesCompatible(targetPhase: NodePhase, droppedPhase: NodePhase): Boolean {
    val targetOrdinal = targetPhase.ordinal
    val droppedOrdinal = droppedPhase.ordinal
    // снап разрешён, если dropped в той же фазе или строго следующей
    return droppedOrdinal == targetOrdinal || droppedOrdinal == targetOrdinal + 1
}
```

> Альтернативно — таблица allowed transitions, если правила сложнее. Адаптируй к design'у Lethe.

В UI: при drag'е, если найден ближайший target, но фазы несовместимы — подсвечивать его **красным**, не оранжевым:

```kotlin
val highlight = when {
    target == null -> null
    phasesCompatible(target.nodeType.phase, this.nodeType.phase) -> HIGHLIGHT_VALID
    else -> HIGHLIGHT_INVALID
}
```

---

## 10. Удаление: drag за пределы canvas

Если пользователь утаскивает блок за пределы canvas — удалить.

```kotlin
mouseUp().subscribe(MouseUp { click ->
    val mx = click.x().toInt()
    val my = click.y().toInt()

    if (!canvas.isInBoundingBox(mx, my)) {
        // удаление
        attachedAbove?.attachedBelow = null
        attachedBelow?.let { below ->
            // отцепить хвост и оставить его свободным
            below.attachedAbove = null
            below.positioning(Positioning.absolute(below.x(), below.y()))
        }
        canvas.queue {
            canvas.removeChild(this)
        }
    } else {
        handleSnapOnDrop()
    }
    true
})
```

Альтернатива — отдельная зона «корзины» (иконка trash в UI), куда нужно дрэгнуть блок для удаления.

---

## Cross-links

- [03. Code API](03-code-api.md#7-динамическая-мутация-дерева) — `child`, `removeChild`, `queue`
- [05. Events and state](05-events-and-state.md) — `mouseDown`, `mouseDrag`, `mouseUp` сигнатуры
- [08. Spell data binding](08-spell-data-binding.md) — как `SpellBlockComponent` дерево превращается в `Spell` data class
- [09. Spell editor walkthrough](09-spell-editor-walkthrough.md) — где `SpellBlockComponent` интегрируется в финальный screen

→ Следующий: [08. Spell data binding](08-spell-data-binding.md).
