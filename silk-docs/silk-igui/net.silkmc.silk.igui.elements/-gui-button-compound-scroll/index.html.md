[silk-igui](../../index.html)/[net.silkmc.silk.igui.elements](../index.html)/GuiButtonCompoundScroll

# GuiButtonCompoundScroll

class [GuiButtonCompoundScroll](index.html)(val icon: [GuiIcon](../../net.silkmc.silk.igui/-gui-icon/index.html), val compound: [GuiCompound](../../net.silkmc.silk.igui/-gui-compound/index.html)<\*>, val reverse: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html), val speed: [Duration](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.time/-duration/index.html), val scrollDistance: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), val scrollTimes: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)) : [GuiButton](../-gui-button/index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-igui/src/main/kotlin/net/silkmc/silk/igui/elements/GuiButtonCompoundScroll.kt#L9))

Members

## Constructors

[GuiButtonCompoundScroll](-gui-button-compound-scroll.html)

Link copied to clipboard

constructor(icon: [GuiIcon](../../net.silkmc.silk.igui/-gui-icon/index.html), compound: [GuiCompound](../../net.silkmc.silk.igui/-gui-compound/index.html)<\*>, reverse: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html), speed: [Duration](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.time/-duration/index.html), scrollDistance: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), scrollTimes: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html))

## Properties

[compound](compound.html)

Link copied to clipboard

val [compound](compound.html): [GuiCompound](../../net.silkmc.silk.igui/-gui-compound/index.html)<\*>

[icon](../-gui-placeholder/icon.html)

Link copied to clipboard

val [icon](../-gui-placeholder/icon.html): [GuiIcon](../../net.silkmc.silk.igui/-gui-icon/index.html)

[reverse](reverse.html)

Link copied to clipboard

val [reverse](reverse.html): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[scrollDistance](scroll-distance.html)

Link copied to clipboard

val [scrollDistance](scroll-distance.html): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[scrollTimes](scroll-times.html)

Link copied to clipboard

val [scrollTimes](scroll-times.html): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[speed](speed.html)

Link copied to clipboard

val [speed](speed.html): [Duration](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.time/-duration/index.html)

## Functions

[getItemStack](../-gui-placeholder/get-item-stack.html)

Link copied to clipboard

open suspend override fun [getItemStack](../-gui-placeholder/get-item-stack.html)(slotIndex: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): ItemStack

[onClick](../-gui-button/on-click.html)

Link copied to clipboard

open suspend override fun [onClick](../-gui-button/on-click.html)(clickEvent: [GuiClickEvent](../../net.silkmc.silk.igui.events/-gui-click-event/index.html))

[shouldCancel](../-gui-placeholder/should-cancel.html)

Link copied to clipboard

open override fun [shouldCancel](../-gui-placeholder/should-cancel.html)(clickEvent: [GuiClickEvent](../../net.silkmc.silk.igui.events/-gui-click-event/index.html)): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[startUsing](../-gui-placeholder/start-using.html)

Link copied to clipboard

open override fun [startUsing](../-gui-placeholder/start-using.html)(gui: [Gui](../../net.silkmc.silk.igui/-gui/index.html))

[stopUsing](../-gui-placeholder/stop-using.html)

Link copied to clipboard

open override fun [stopUsing](../-gui-placeholder/stop-using.html)(gui: [Gui](../../net.silkmc.silk.igui/-gui/index.html))