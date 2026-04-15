[silk-core](../index.html)/[net.silkmc.silk.core.text](index.html)/sendText

# sendText

fun CommandSource.[sendText](send-text.html)(text: Component)([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/text/TextExtensions.kt#L45))

fun ServerPlayer.[sendText](send-text.html)(text: Component)([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/text/TextExtensions.kt#L67))

Sends the given Component to the player.

This function currently simply calls the CommandSource.sendSystemMessage function. It exists to provide a more consistent API with the more complex [sendText](send-text.html) builder function. Additionally, it will remain stable in case Minecraft changes the API in the future.

---

inline fun CommandSource.[sendText](send-text.html)(baseText: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)? = null, builder: [LiteralTextBuilder](-literal-text-builder/index.html).() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html) = { })([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/text/TextExtensions.kt#L55))

inline fun ServerPlayer.[sendText](send-text.html)(baseText: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)? = null, builder: [LiteralTextBuilder](-literal-text-builder/index.html).() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html) = { })([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/text/TextExtensions.kt#L77))

Opens a [LiteralTextBuilder](-literal-text-builder/index.html) and sends the resulting MutableComponent to the player.

#### See also

[literalText](literal-text.html)

---

fun MinecraftServer.[sendText](send-text.html)(text: Component)([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/text/TextExtensions.kt#L102))

### Deprecated

The function name sendText is inconsistent, use broadcastText instead.

#### Replace with

```
this.broadcastText(text)
```

Content copied to clipboard