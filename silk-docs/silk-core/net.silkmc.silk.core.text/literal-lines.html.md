[silk-core](../index.html)/[net.silkmc.silk.core.text](index.html)/literalLines

# literalLines

inline fun [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html).[literalLines](literal-lines.html)(width: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html) = 40, cutLongWords: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = true, lineBuilder: (line: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)) -> Component = { it.literal }): [List](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-list/index.html)<Component>([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/text/TextExtensions.kt#L30))

Returns a list of Component elements which all do not exceed the given width.

#### Parameters

width

the maximum width of one line

cutLongWords

if true, the maximum width will always be enforced but cutting long words in the middle

lineBuilder

responsible for building the literal of each line