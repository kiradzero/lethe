[silk-igui](../../index.html)/[net.silkmc.silk.igui](../index.html)/[GuiBuilder](index.html)/page

# page

inline fun [page](page.html)(key: [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html) = UUID.randomUUID(), number: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html) = pagesByNumber.keys.maxOrNull()?.plus(1) ?: 0, builder: [GuiBuilder.PageBuilder](-page-builder/index.html).() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html))([source](https://github.com/SilkMC/silk/tree/main/silk-igui/src/main/kotlin/net/silkmc/silk/igui/GuiBuilder.kt#L282))

Add a new page to the gui.

#### Parameters

key

the unique key of the page