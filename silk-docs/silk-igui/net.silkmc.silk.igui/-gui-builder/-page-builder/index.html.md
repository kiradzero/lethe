[silk-igui](../../../index.html)/[net.silkmc.silk.igui](../../index.html)/[GuiBuilder](../index.html)/PageBuilder

# PageBuilder

inner class [PageBuilder](index.html)(val key: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), val number: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html))([source](https://github.com/SilkMC/silk/tree/main/silk-igui/src/main/kotlin/net/silkmc/silk/igui/GuiBuilder.kt#L73))

Members

## Constructors

[PageBuilder](-page-builder.html)

Link copied to clipboard

constructor(key: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), number: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html))

## Properties

[effectFrom](effect-from.html)

Link copied to clipboard

var [effectFrom](effect-from.html): [GuiPage.ChangeEffect](../../-gui-page/-change-effect/index.html)?

Effect used for transitions from this page. If this is not null and `effectTo` is null, this will be used as a fallback.

[effectTo](effect-to.html)

Link copied to clipboard

var [effectTo](effect-to.html): [GuiPage.ChangeEffect](../../-gui-page/-change-effect/index.html)?

Effect used for transitions to this page. If this is not null, it will always be used even if `effectFrom` is not null aswell.

[key](key.html)

Link copied to clipboard

val [key](key.html): [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)

[number](number.html)

Link copied to clipboard

val [number](number.html): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

## Functions

[button](button.html)

Link copied to clipboard

fun [button](button.html)(slots: [GuiSlotCompound](../../-gui-slot-compound/index.html), icon: [GuiIcon](../../-gui-icon/index.html), onClick: suspend ([GuiClickEvent](../../../net.silkmc.silk.igui.events/-gui-click-event/index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html))

Adds a button. A button has custom onClick logic.

[changePageByKey](change-page-by-key.html)

Link copied to clipboard

fun [changePageByKey](change-page-by-key.html)(slots: [GuiSlotCompound](../../-gui-slot-compound/index.html), icon: [GuiIcon](../../-gui-icon/index.html), pageKey: [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html), shouldChange: suspend ([GuiClickEvent](../../../net.silkmc.silk.igui.events/-gui-click-event/index.html)) -> [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = { true }, onChange: suspend ([GuiClickEvent](../../../net.silkmc.silk.igui.events/-gui-click-event/index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)? = null)

Adds a page change button, which will open the specified page when clicked.

[changePageByNumber](change-page-by-number.html)

Link copied to clipboard

fun [changePageByNumber](change-page-by-number.html)(slots: [GuiSlotCompound](../../-gui-slot-compound/index.html), icon: [GuiIcon](../../-gui-icon/index.html), pageNumber: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), shouldChange: suspend ([GuiClickEvent](../../../net.silkmc.silk.igui.events/-gui-click-event/index.html)) -> [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = { true }, onChange: suspend ([GuiClickEvent](../../../net.silkmc.silk.igui.events/-gui-click-event/index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)? = null)

Adds a page change button, which will open the specified page when clicked.

[compound](compound.html)

Link copied to clipboard

fun <[E](compound.html)> [compound](compound.html)(slots: [GuiSlotCompound.SlotRange.Rectangle](../../-gui-slot-compound/-slot-range/-rectangle/index.html), content: [AbstractGuiList](../../../net.silkmc.silk.igui.observable/-abstract-gui-list/index.html)<[E](compound.html), [List](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-list/index.html)<[E](compound.html)>>, iconGenerator: suspend ([E](compound.html)) -> ItemStack, onClick: suspend (event: [GuiClickEvent](../../../net.silkmc.silk.igui.events/-gui-click-event/index.html), element: [E](compound.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)? = null): [GuiCompound](../../-gui-compound/index.html)<[E](compound.html)>

Creates a new rectangular compound (startSlot and endSlot define the corners of the compound).

[compoundScroll](compound-scroll.html)

Link copied to clipboard

fun [compoundScroll](compound-scroll.html)(slots: [GuiSlotCompound](../../-gui-slot-compound/index.html), icon: [GuiIcon](../../-gui-icon/index.html), compound: [GuiCompound](../../-gui-compound/index.html)<\*>, reverse: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html), speed: [Duration](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.time/-duration/index.html) = 1.ticks, scrollDistance: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html) = compound.compoundWidth, scrollTimes: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html) = compound.compoundHeight)

Adds a compound scroll button.

[compoundScrollBackwards](compound-scroll-backwards.html)

Link copied to clipboard

fun [compoundScrollBackwards](compound-scroll-backwards.html)(slots: [GuiSlotCompound](../../-gui-slot-compound/index.html), icon: [GuiIcon](../../-gui-icon/index.html), compound: [GuiCompound](../../-gui-compound/index.html)<\*>, speed: [Duration](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.time/-duration/index.html) = 1.ticks, scrollTimes: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html) = compound.compoundHeight)

Adds a compound scroll button.

[compoundScrollForwards](compound-scroll-forwards.html)

Link copied to clipboard

fun [compoundScrollForwards](compound-scroll-forwards.html)(slots: [GuiSlotCompound](../../-gui-slot-compound/index.html), icon: [GuiIcon](../../-gui-icon/index.html), compound: [GuiCompound](../../-gui-compound/index.html)<\*>, speed: [Duration](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.time/-duration/index.html) = 1.ticks, scrollTimes: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html) = compound.compoundHeight)

Adds a compound scroll button.

[element](element.html)

Link copied to clipboard

fun [element](element.html)(guiSlotCompound: [GuiSlotCompound](../../-gui-slot-compound/index.html), element: [GuiElement](../../-gui-element/index.html))

Adds the given element for each given slot to the gui.

[freeSlot](free-slot.html)

Link copied to clipboard

fun [freeSlot](free-slot.html)(slots: [GuiSlotCompound](../../-gui-slot-compound/index.html), onClick: suspend ([GuiClickEvent](../../../net.silkmc.silk.igui.events/-gui-click-event/index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)? = null)

Adds a free slot. A free slot allows player interaction.

[nextPage](next-page.html)

Link copied to clipboard

fun [nextPage](next-page.html)(slots: [GuiSlotCompound](../../-gui-slot-compound/index.html), icon: [GuiIcon](../../-gui-icon/index.html), shouldChange: suspend ([GuiClickEvent](../../../net.silkmc.silk.igui.events/-gui-click-event/index.html)) -> [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = { true }, onChange: suspend ([GuiClickEvent](../../../net.silkmc.silk.igui.events/-gui-click-event/index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)? = null)

Adds a page change button, which will open the next page when clicked.

[placeholder](placeholder.html)

Link copied to clipboard

fun [placeholder](placeholder.html)(slots: [GuiSlotCompound](../../-gui-slot-compound/index.html), icon: [GuiIcon](../../-gui-icon/index.html))

Adds a placeholder. A placeholder ignores any click actions.

[previousPage](previous-page.html)

Link copied to clipboard

fun [previousPage](previous-page.html)(slots: [GuiSlotCompound](../../-gui-slot-compound/index.html), icon: [GuiIcon](../../-gui-icon/index.html), shouldChange: suspend ([GuiClickEvent](../../../net.silkmc.silk.igui.events/-gui-click-event/index.html)) -> [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = { true }, onChange: suspend ([GuiClickEvent](../../../net.silkmc.silk.igui.events/-gui-click-event/index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)? = null)

Adds a page change button, which will open the previous page when clicked.

[setEffect](set-effect.html)

Link copied to clipboard

fun [setEffect](set-effect.html)(effect: [GuiPage.ChangeEffect](../../-gui-page/-change-effect/index.html)?)

Sets both [effectTo](effect-to.html) and [effectFrom](effect-from.html) at the same time.