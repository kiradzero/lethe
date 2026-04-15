[silk-game](../../index.html)/[net.silkmc.silk.game.sideboard](../index.html)/[SideboardBuilder](index.html)/line

# line

fun [line](line.html)(line: [SideboardLine](../-sideboard-line/index.html))([source](https://github.com/SilkMC/silk/tree/main/silk-game/src/main/kotlin/net/silkmc/silk/game/sideboard/SideboardBuilder.kt#L64))

Adds any line implementing the [SideboardLine](../-sideboard-line/index.html) interface.

---

fun [line](line.html)(text: Component)([source](https://github.com/SilkMC/silk/tree/main/silk-game/src/main/kotlin/net/silkmc/silk/game/sideboard/SideboardBuilder.kt#L71))

Adds a simple and static line of text.

---

fun [line](line.html)(flow: Flow<Component>)([source](https://github.com/SilkMC/silk/tree/main/silk-game/src/main/kotlin/net/silkmc/silk/game/sideboard/SideboardBuilder.kt#L78))

Shortcut for adding a [SideboardLine.Changing](../-sideboard-line/-changing/index.html).

---

inline fun [line](line.html)(block: () -> Component)([source](https://github.com/SilkMC/silk/tree/main/silk-game/src/main/kotlin/net/silkmc/silk/game/sideboard/SideboardBuilder.kt#L112))

### Deprecated

This function is not useful enough to stay in Silk, therefore it will be removed in the future.

#### Replace with

```
import net.silkmc.silk.game.sideboard.SimpleSideboardLine
```

Content copied to clipboard

```
line(SimpleSideboardLine(block()))
```

Content copied to clipboard

Adds a simple and static line of text. The [block](line.html) parameter can be used to add some additional logic.