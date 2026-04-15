[silk-igui](../../index.html)/[net.silkmc.silk.igui](../index.html)/GuiPage

# GuiPage

class [GuiPage](index.html)(val key: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), val number: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), val content: [Map](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-map/index.html)<[Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), [GuiElement](../-gui-element/index.html)>, val effectTo: [GuiPage.ChangeEffect](-change-effect/index.html)?, val effectFrom: [GuiPage.ChangeEffect](-change-effect/index.html)?) : [GuiUseable](../-gui-useable/index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-igui/src/main/kotlin/net/silkmc/silk/igui/GuiPage.kt#L3))

Members

## Constructors

[GuiPage](-gui-page.html)

Link copied to clipboard

constructor(key: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), number: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), content: [Map](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-map/index.html)<[Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), [GuiElement](../-gui-element/index.html)>, effectTo: [GuiPage.ChangeEffect](-change-effect/index.html)?, effectFrom: [GuiPage.ChangeEffect](-change-effect/index.html)?)

## Types

[ChangeEffect](-change-effect/index.html)

Link copied to clipboard

enum [ChangeEffect](-change-effect/index.html) : [Enum](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-enum/index.html)<[GuiPage.ChangeEffect](-change-effect/index.html)>

## Properties

[content](content.html)

Link copied to clipboard

val [content](content.html): [Map](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-map/index.html)<[Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), [GuiElement](../-gui-element/index.html)>

[effectFrom](effect-from.html)

Link copied to clipboard

val [effectFrom](effect-from.html): [GuiPage.ChangeEffect](-change-effect/index.html)?

[effectTo](effect-to.html)

Link copied to clipboard

val [effectTo](effect-to.html): [GuiPage.ChangeEffect](-change-effect/index.html)?

[inUse](../-gui-useable/in-use.html)

Link copied to clipboard

var [inUse](../-gui-useable/in-use.html): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[key](key.html)

Link copied to clipboard

val [key](key.html): [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)

[number](number.html)

Link copied to clipboard

val [number](number.html): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)