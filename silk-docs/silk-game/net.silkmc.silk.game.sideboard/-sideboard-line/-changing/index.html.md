[silk-game](../../../index.html)/[net.silkmc.silk.game.sideboard](../../index.html)/[SideboardLine](../index.html)/Changing

# Changing

open class [Changing](index.html)(flow: Flow<Component>) : [SideboardLine](../index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-game/src/main/kotlin/net/silkmc/silk/game/sideboard/SideboardLine.kt#L36))

Adds a line which changes whenever a new Component is emitted to the flow.

Members

## Constructors

[Changing](-changing.html)

Link copied to clipboard

constructor(flow: Flow<Component>)

## Properties

[textFlow](text-flow.html)

Link copied to clipboard

open override val [textFlow](text-flow.html): Flow<Component>

The internal text flow, which the sideboard collects in order to receive line updates.