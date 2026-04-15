[silk-game](../../index.html)/[net.silkmc.silk.game.sideboard](../index.html)/ChangingSideboardLine

# ChangingSideboardLine

class [ChangingSideboardLine](index.html)(val textFlow: Flow<Component>) : [SideboardLine](../-sideboard-line/index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-game/src/main/kotlin/net/silkmc/silk/game/sideboard/SideboardLine.kt#L112))

### Deprecated

Use SideboardLine.Changing instead.

#### Replace with

```
SideboardLine.Changing
```

Content copied to clipboard

A sideboard line which does change. Everytime the given [textFlow](text-flow.html) emits a new Text, the sideboard line will be updated for all players currently seeing the [Sideboard](../-sideboard/index.html).

Members

## Constructors

[ChangingSideboardLine](-changing-sideboard-line.html)

Link copied to clipboard

constructor(textFlow: Flow<Component>)

## Properties

[textFlow](text-flow.html)

Link copied to clipboard

open override val [textFlow](text-flow.html): Flow<Component>

The internal text flow, which the sideboard collects in order to receive line updates.