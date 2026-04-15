[silk-igui](../../../index.html)/[net.silkmc.silk.igui](../../index.html)/[GuiBuilder](../index.html)/[PageBuilder](index.html)/compoundScroll

# compoundScroll

fun [compoundScroll](compound-scroll.html)(slots: [GuiSlotCompound](../../-gui-slot-compound/index.html), icon: [GuiIcon](../../-gui-icon/index.html), compound: [GuiCompound](../../-gui-compound/index.html)<\*>, reverse: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html), speed: [Duration](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.time/-duration/index.html) = 1.ticks, scrollDistance: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html) = compound.compoundWidth, scrollTimes: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html) = compound.compoundHeight)([source](https://github.com/SilkMC/silk/tree/main/silk-igui/src/main/kotlin/net/silkmc/silk/igui/GuiBuilder.kt#L222))

Adds a compound scroll button.

Used by both [compoundScrollForwards](compound-scroll-forwards.html) and [compoundScrollBackwards](compound-scroll-backwards.html), which are easier to use than this function.