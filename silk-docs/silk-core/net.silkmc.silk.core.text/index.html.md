[silk-core](../index.html)/net.silkmc.silk.core.text

# Package-level declarations

Text builder for building literal text objects

TypesFunctionsProperties

## Types

[LiteralTextBuilder](-literal-text-builder/index.html)

Link copied to clipboard

class [LiteralTextBuilder](-literal-text-builder/index.html)(baseText: Component?, inheritStyle: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html))

## Properties

[literal](literal.html)

Link copied to clipboard

val [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html).[literal](literal.html): MutableComponent

Converts this string to a LiteralText instance.

## Functions

[broadcastText](broadcast-text.html)

Link copied to clipboard

fun MinecraftServer.[broadcastText](broadcast-text.html)(text: Component)

Sends the given Component to each player on the server.

inline fun MinecraftServer.[broadcastText](broadcast-text.html)(baseText: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)? = null, builder: [LiteralTextBuilder](-literal-text-builder/index.html).() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html) = { })

Opens a [LiteralTextBuilder](-literal-text-builder/index.html) and sends the resulting Component to each player on the server.

[literalLines](literal-lines.html)

Link copied to clipboard

inline fun [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html).[literalLines](literal-lines.html)(width: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html) = 40, cutLongWords: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = true, lineBuilder: (line: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)) -> Component = { it.literal }): [List](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-list/index.html)<Component>

Returns a list of Component elements which all do not exceed the given width.

[literalText](literal-text.html)

Link copied to clipboard

inline fun [literalText](literal-text.html)(baseText: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)? = null, builder: [LiteralTextBuilder](-literal-text-builder/index.html).() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html) = { }): <Error class: unknown class>

Opens a [LiteralTextBuilder](-literal-text-builder/index.html).

[sendText](send-text.html)

Link copied to clipboard

fun CommandSource.[sendText](send-text.html)(text: Component)

fun ServerPlayer.[sendText](send-text.html)(text: Component)

Sends the given Component to the player.

fun MinecraftServer.[sendText](send-text.html)(text: Component)

  

inline fun CommandSource.[sendText](send-text.html)(baseText: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)? = null, builder: [LiteralTextBuilder](-literal-text-builder/index.html).() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html) = { })

inline fun ServerPlayer.[sendText](send-text.html)(baseText: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)? = null, builder: [LiteralTextBuilder](-literal-text-builder/index.html).() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html) = { })

Opens a [LiteralTextBuilder](-literal-text-builder/index.html) and sends the resulting MutableComponent to the player.

[serializeToPrettyJson](serialize-to-pretty-json.html)

Link copied to clipboard

fun Component.[serializeToPrettyJson](serialize-to-pretty-json.html)(): [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)

Returns a pretty printed JSON string of this Component in its serialized form.