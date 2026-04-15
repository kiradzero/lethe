[silk-game](../../index.html)/[net.silkmc.silk.game.sideboard](../index.html)/[SideboardBuilder](index.html)/emitLiteralText

# emitLiteralText

inline suspend fun FlowCollector<Component>.[emitLiteralText](emit-literal-text.html)(baseText: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)? = null, crossinline builder: [LiteralTextBuilder](../../../silk-core/net.silkmc.silk.core.text/-literal-text-builder/index.html).() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html) = {})([source](https://github.com/SilkMC/silk/tree/main/silk-game/src/main/kotlin/net/silkmc/silk/game/sideboard/SideboardBuilder.kt#L176))

### Deprecated

This function is not useful enough to stay in Silk, therefore it will be removed in the future.

#### Replace with

```
emit(literalText(baseText) { builder() }
```

Content copied to clipboard

A utility function, allowing you to emit a Text to the flow, which is built by an easy to use literalText builder.