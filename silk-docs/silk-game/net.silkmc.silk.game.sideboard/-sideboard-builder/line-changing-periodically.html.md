[silk-game](../../index.html)/[net.silkmc.silk.game.sideboard](../index.html)/[SideboardBuilder](index.html)/lineChangingPeriodically

# lineChangingPeriodically

fun [lineChangingPeriodically](line-changing-periodically.html)(period: [Long](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-long/index.html), block: suspend () -> Component)([source](https://github.com/SilkMC/silk/tree/main/silk-game/src/main/kotlin/net/silkmc/silk/game/sideboard/SideboardBuilder.kt#L150))

### Deprecated

This function has been replaced with "updatingLine"

#### Replace with

```
import kotlin.time.Duration.Companion.milliseconds
```

Content copied to clipboard

```
updatingLine(period.milliseconds) { block() }
```

Content copied to clipboard

Adds a line where the content is changing / updating periodically.

#### Parameters

period

the period in milliseconds

block

the callback which is executed each time to get the content of the line