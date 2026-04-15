[silk-core](../../index.html)/[net.silkmc.silk.core.text](../index.html)/LiteralTextBuilder

# LiteralTextBuilder

class [LiteralTextBuilder](index.html)(baseText: Component?, inheritStyle: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html))([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/text/TextBuilder.kt#L19))

Members

## Constructors

[LiteralTextBuilder](-literal-text-builder.html)

Link copied to clipboard

constructor(text: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)?, inheritStyle: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html))

constructor(baseText: Component?, inheritStyle: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html))

## Properties

[bold](bold.html)

Link copied to clipboard

var [bold](bold.html): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)?

[clickEvent](click-event.html)

Link copied to clipboard

var [clickEvent](click-event.html): ClickEvent?

[color](color.html)

Link copied to clipboard

var [color](color.html): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)?

The text color. As this is an [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html) representing an RGB color, this can be set in the following way:

[currentStyle](current-style.html)

Link copied to clipboard

val [currentStyle](current-style.html): Style

[font](font.html)

Link copied to clipboard

var [font](font.html): FontDescription?

The resource location of the font for this component in the resource pack or mod resources within `assets/<namespace>/font`. Defaults to `minecraft:default`.

[hoverEvent](hover-event.html)

Link copied to clipboard

var [hoverEvent](hover-event.html): HoverEvent?

[insertion](insertion.html)

Link copied to clipboard

var [insertion](insertion.html): [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)?

When the text is shift-clicked by a player, this string is inserted in their chat input. It does not overwrite any existing text the player was writing. This only works in chat messages.

[italic](italic.html)

Link copied to clipboard

var [italic](italic.html): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)?

[obfuscated](obfuscated.html)

Link copied to clipboard

var [obfuscated](obfuscated.html): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)?

[strikethrough](strikethrough.html)

Link copied to clipboard

var [strikethrough](strikethrough.html): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)?

[underline](underline.html)

Link copied to clipboard

var [underline](underline.html): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)?

## Functions

[build](build.html)

Link copied to clipboard

fun [build](build.html)(): MutableComponent

[emptyLine](empty-line.html)

Link copied to clipboard

fun [emptyLine](empty-line.html)()

Adds an empty line.

[newLine](new-line.html)

Link copied to clipboard

fun [newLine](new-line.html)()

Adds a line break.

[text](text.html)

Link copied to clipboard

inline fun [text](text.html)(text: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html) = "", inheritStyle: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = true, crossinline builder: [LiteralTextBuilder](index.html).() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html) = { })

Append text to the parent.

inline fun [text](text.html)(text: Component, inheritStyle: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = true, crossinline builder: [LiteralTextBuilder](index.html).() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html) = { })

Appends a MutableComponent to the parent.