[silk-core](../../index.html)/[net.silkmc.silk.core.text](../index.html)/[LiteralTextBuilder](index.html)/text

# text

inline fun [text](text.html)(text: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html) = "", inheritStyle: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = true, crossinline builder: [LiteralTextBuilder](index.html).() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html) = { })([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/text/TextBuilder.kt#L98))

Append text to the parent.

#### Parameters

text

the raw text (without formatting)

inheritStyle

if true, this text will inherit the style from its parent

builder

the builder which can be used to set the style and add child text components

---

inline fun [text](text.html)(text: Component, inheritStyle: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = true, crossinline builder: [LiteralTextBuilder](index.html).() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html) = { })([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/text/TextBuilder.kt#L116))

Appends a MutableComponent to the parent.

#### Parameters

text

the text instance

inheritStyle

if true, this text will inherit the style from its parent

builder

the builder which can be used to set the style and add child text components