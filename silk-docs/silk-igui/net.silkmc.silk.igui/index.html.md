[silk-igui](../index.html)/net.silkmc.silk.igui

# Package-level declarations

Contains the GUI builder and all GUI implementation classes

TypesFunctionsProperties

## Types

[Gui](-gui/index.html)

Link copied to clipboard

class [Gui](-gui/index.html)(val guiType: [GuiType](-gui-type/index.html), val title: Component, val pagesByKey: [Map](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-map/index.html)<[String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), [GuiPage](-gui-page/index.html)>, val pagesByNumber: [Map](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-map/index.html)<[Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), [GuiPage](-gui-page/index.html)>, val defaultPageKey: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), val eventHandler: [GuiEventHandler](-gui-event-handler/index.html)) : SimpleContainer, MenuProvider

[GuiActionType](-gui-action-type/index.html)

Link copied to clipboard

enum [GuiActionType](-gui-action-type/index.html) : [Enum](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-enum/index.html)<[GuiActionType](-gui-action-type/index.html)>

[GuiBuilder](-gui-builder/index.html)

Link copied to clipboard

class [GuiBuilder](-gui-builder/index.html)(val type: [GuiType](-gui-type/index.html), val title: Component, val defaultPageKey: [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html))

[GuiCompound](-gui-compound/index.html)

Link copied to clipboard

class [GuiCompound](-gui-compound/index.html)<[E](-gui-compound/index.html)>(val guiType: [GuiType](-gui-type/index.html), val slots: [GuiSlotCompound.SlotRange.Rectangle](-gui-slot-compound/-slot-range/-rectangle/index.html), val content: [AbstractGuiList](../net.silkmc.silk.igui.observable/-abstract-gui-list/index.html)<[E](-gui-compound/index.html), [List](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-list/index.html)<[E](-gui-compound/index.html)>>, iconGenerator: suspend ([E](-gui-compound/index.html)) -> ItemStack, onClick: suspend (event: [GuiClickEvent](../net.silkmc.silk.igui.events/-gui-click-event/index.html), element: [E](-gui-compound/index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)?) : [GuiUseable](-gui-useable/index.html)

[GuiDimensions](-gui-dimensions/index.html)

Link copied to clipboard

data class [GuiDimensions](-gui-dimensions/index.html)(val width: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), val height: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html))

[GuiElement](-gui-element/index.html)

Link copied to clipboard

interface [GuiElement](-gui-element/index.html)

[GuiEvent](-gui-event/index.html)

Link copied to clipboard

interface [GuiEvent](-gui-event/index.html)

[GuiEventHandler](-gui-event-handler/index.html)

Link copied to clipboard

class [GuiEventHandler](-gui-event-handler/index.html)(val onClick: suspend ([GuiClickEvent](../net.silkmc.silk.igui.events/-gui-click-event/index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)?, val onClose: suspend ([GuiCloseEvent](../net.silkmc.silk.igui.events/-gui-close-event/index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)?)

[GuiIcon](-gui-icon/index.html)

Link copied to clipboard

abstract class [GuiIcon](-gui-icon/index.html) : [GuiUseable](-gui-useable/index.html)

[GuiPage](-gui-page/index.html)

Link copied to clipboard

class [GuiPage](-gui-page/index.html)(val key: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), val number: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), val content: [Map](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-map/index.html)<[Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), [GuiElement](-gui-element/index.html)>, val effectTo: [GuiPage.ChangeEffect](-gui-page/-change-effect/index.html)?, val effectFrom: [GuiPage.ChangeEffect](-gui-page/-change-effect/index.html)?) : [GuiUseable](-gui-useable/index.html)

[GuiPlayerEvent](-gui-player-event/index.html)

Link copied to clipboard

interface [GuiPlayerEvent](-gui-player-event/index.html) : [GuiEvent](-gui-event/index.html)

[GuiScreenHandler](-gui-screen-handler/index.html)

Link copied to clipboard

class [GuiScreenHandler](-gui-screen-handler/index.html)(val gui: [Gui](-gui/index.html), syncId: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), inventory: Inventory, container: Container) : ChestMenu

[GuiSlot](-gui-slot/index.html)

Link copied to clipboard

data class [GuiSlot](-gui-slot/index.html)(val row: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), val slotInRow: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)) : [GuiSlotCompound](-gui-slot-compound/index.html), [Comparable](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-comparable/index.html)<[GuiSlot](-gui-slot/index.html)>

[GuiSlotCompound](-gui-slot-compound/index.html)

Link copied to clipboard

interface [GuiSlotCompound](-gui-slot-compound/index.html)

[GuiType](-gui-type/index.html)

Link copied to clipboard

enum [GuiType](-gui-type/index.html) : [Enum](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-enum/index.html)<[GuiType](-gui-type/index.html)>

[GuiUseable](-gui-useable/index.html)

Link copied to clipboard

abstract class [GuiUseable](-gui-useable/index.html)

[Slots](-slots/index.html)

Link copied to clipboard

object [Slots](-slots/index.html)

## Properties

[guiIcon](gui-icon.html)

Link copied to clipboard

val Item.[guiIcon](gui-icon.html): [GuiIcon.StaticIcon](-gui-icon/-static-icon/index.html)

val ItemStack.[guiIcon](gui-icon.html): [GuiIcon.StaticIcon](-gui-icon/-static-icon/index.html)

Creates a static gui icon.

## Functions

[changePage](change-page.html)

Link copied to clipboard

fun [Gui](-gui/index.html).[changePage](change-page.html)(fromPage: [GuiPage](-gui-page/index.html), toPage: [GuiPage](-gui-page/index.html), overrideEffect: [GuiPage.ChangeEffect](-gui-page/-change-effect/index.html)? = null): <Error class: unknown class>

[guiIcon](gui-icon.html)

Link copied to clipboard

fun <[E](gui-icon.html)> [GuiProperty](../net.silkmc.silk.igui.observable/-gui-property/index.html)<[E](gui-icon.html)>.[guiIcon](gui-icon.html)(iconGenerator: ([E](gui-icon.html)) -> ItemStack): [GuiIcon.VariableIcon](-gui-icon/-variable-icon/index.html)<[E](gui-icon.html)>

Creates a gui icon which automatically updates itself if the value of the property changes.

[hrectTo](hrect-to.html)

Link copied to clipboard

infix fun [GuiSlot](-gui-slot/index.html).[hrectTo](hrect-to.html)(slot: [GuiSlot](-gui-slot/index.html)): [GuiSlotCompound.SlotRange.HollowRectangle](-gui-slot-compound/-slot-range/-hollow-rectangle/index.html)

Creates a new slot range.

[igui](igui.html)

Link copied to clipboard

inline fun [igui](igui.html)(type: [GuiType](-gui-type/index.html), title: Component, defaultPageKey: [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html), builder: [GuiBuilder](-gui-builder/index.html).() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)): <Error class: unknown class>

Creates a new gui.

[lineTo](line-to.html)

Link copied to clipboard

infix fun [GuiSlot](-gui-slot/index.html).[lineTo](line-to.html)(slot: [GuiSlot](-gui-slot/index.html)): [GuiSlotCompound.SlotRange.Line](-gui-slot-compound/-slot-range/-line/index.html)

Creates a new slot range.

[openGui](open-gui.html)

Link copied to clipboard

fun ServerPlayer.[openGui](open-gui.html)(gui: [Gui](-gui/index.html), pageKey: [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)? = null): Job

Opens the given gui.

[rectTo](rect-to.html)

Link copied to clipboard

infix fun [GuiSlot](-gui-slot/index.html).[rectTo](rect-to.html)(slot: [GuiSlot](-gui-slot/index.html)): [GuiSlotCompound.SlotRange.Rectangle](-gui-slot-compound/-slot-range/-rectangle/index.html)

Creates a new slot range.

[sl](sl.html)

Link copied to clipboard

infix fun [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html).[sl](sl.html)(slotInRow: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [GuiSlot](-gui-slot/index.html)

Creates a new gui slot.