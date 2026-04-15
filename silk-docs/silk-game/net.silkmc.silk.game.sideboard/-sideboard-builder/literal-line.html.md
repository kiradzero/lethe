[silk-game](../../index.html)/[net.silkmc.silk.game.sideboard](../index.html)/[SideboardBuilder](index.html)/literalLine

# literalLine

inline fun [literalLine](literal-line.html)(baseText: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)? = null, crossinline builder: [LiteralTextBuilder](../../../silk-core/net.silkmc.silk.core.text/-literal-text-builder/index.html).() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html) = {})([source](https://github.com/SilkMC/silk/tree/main/silk-game/src/main/kotlin/net/silkmc/silk/game/sideboard/SideboardBuilder.kt#L164))

### Deprecated

This function is not useful enough to stay in Silk, therefore it will be removed in the future.

#### Replace with

```
line(literalText(baseText) { builder() })
```

Content copied to clipboard

Adds a simple and static line of text.

The difference to [line](line.html) is that this function immediately opens a literalText builder.