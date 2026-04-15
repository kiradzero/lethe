[silk-igui](../../index.html)/[net.silkmc.silk.igui](../index.html)/GuiCompound

# GuiCompound

class [GuiCompound](index.html)<[E](index.html)>(val guiType: [GuiType](../-gui-type/index.html), val slots: [GuiSlotCompound.SlotRange.Rectangle](../-gui-slot-compound/-slot-range/-rectangle/index.html), val content: [AbstractGuiList](../../net.silkmc.silk.igui.observable/-abstract-gui-list/index.html)<[E](index.html), [List](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-list/index.html)<[E](index.html)>>, iconGenerator: suspend ([E](index.html)) -> ItemStack, onClick: suspend (event: [GuiClickEvent](../../net.silkmc.silk.igui.events/-gui-click-event/index.html), element: [E](index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)?) : [GuiUseable](../-gui-useable/index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-igui/src/main/kotlin/net/silkmc/silk/igui/GuiCompound.kt#L7))

Members

## Constructors

[GuiCompound](-gui-compound.html)

Link copied to clipboard

constructor(guiType: [GuiType](../-gui-type/index.html), slots: [GuiSlotCompound.SlotRange.Rectangle](../-gui-slot-compound/-slot-range/-rectangle/index.html), content: [AbstractGuiList](../../net.silkmc.silk.igui.observable/-abstract-gui-list/index.html)<[E](index.html), [List](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-list/index.html)<[E](index.html)>>, iconGenerator: suspend ([E](index.html)) -> ItemStack, onClick: suspend (event: [GuiClickEvent](../../net.silkmc.silk.igui.events/-gui-click-event/index.html), element: [E](index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)?)

## Properties

[compoundHeight](compound-height.html)

Link copied to clipboard

val [compoundHeight](compound-height.html): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[compoundWidth](compound-width.html)

Link copied to clipboard

val [compoundWidth](compound-width.html): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[content](content.html)

Link copied to clipboard

val [content](content.html): [AbstractGuiList](../../net.silkmc.silk.igui.observable/-abstract-gui-list/index.html)<[E](index.html), [List](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-list/index.html)<[E](index.html)>>

[contentSize](content-size.html)

Link copied to clipboard

val [contentSize](content-size.html): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[displayedContent](displayed-content.html)

Link copied to clipboard

var [displayedContent](displayed-content.html): <Error class: unknown class>

[guiType](gui-type.html)

Link copied to clipboard

val [guiType](gui-type.html): [GuiType](../-gui-type/index.html)

[inUse](../-gui-useable/in-use.html)

Link copied to clipboard

var [inUse](../-gui-useable/in-use.html): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[scrollProgress](scroll-progress.html)

Link copied to clipboard

var [scrollProgress](scroll-progress.html): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[slots](slots.html)

Link copied to clipboard

val [slots](slots.html): [GuiSlotCompound.SlotRange.Rectangle](../-gui-slot-compound/-slot-range/-rectangle/index.html)