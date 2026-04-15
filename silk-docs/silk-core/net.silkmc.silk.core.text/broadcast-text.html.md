[silk-core](../index.html)/[net.silkmc.silk.core.text](index.html)/broadcastText

# broadcastText

inline fun MinecraftServer.[broadcastText](broadcast-text.html)(baseText: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)? = null, builder: [LiteralTextBuilder](-literal-text-builder/index.html).() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html) = { })([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/text/TextExtensions.kt#L87))

Opens a [LiteralTextBuilder](-literal-text-builder/index.html) and sends the resulting Component to each player on the server.

#### See also

[literalText](literal-text.html)

---

fun MinecraftServer.[broadcastText](broadcast-text.html)(text: Component)([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/text/TextExtensions.kt#L94))

Sends the given Component to each player on the server.