[silk-game](../../index.html)/[net.silkmc.silk.game.sideboard](../index.html)/[SideboardBuilder](index.html)/lineChanging

# lineChanging

inline fun [lineChanging](line-changing.html)(crossinline flowBuilder: suspend FlowCollector<Component>.() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html))([source](https://github.com/SilkMC/silk/tree/main/silk-game/src/main/kotlin/net/silkmc/silk/game/sideboard/SideboardBuilder.kt#L132))

### Deprecated

This function is not needed anymore since any flow can just be passed to "line"

#### Replace with

```
line(flow { flowBuilder() })
```

Content copied to clipboard

Adds a line where the content is changing.

To change the content, simply emit a new value to the flow.

This function allows you to add some custom change logic. If you want your line to update / change periodically, use the [lineChangingPeriodically](line-changing-periodically.html) or literalLineChangingPeriodically functions instead.

See flow documention to learn more about flows.