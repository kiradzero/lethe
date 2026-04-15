[silk-game](../../../index.html)/[net.silkmc.silk.game.sideboard](../../index.html)/[SideboardLine](../index.html)/Updatable

# Updatable

open class [Updatable](index.html)(initial: Component? = null) : [SideboardLine](../index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-game/src/main/kotlin/net/silkmc/silk/game/sideboard/SideboardLine.kt#L44))

An updatable sideboard line, which might have an initial content, and can be changed at any time.

Members

## Constructors

[Updatable](-updatable.html)

Link copied to clipboard

constructor(initial: Component? = null)

## Properties

[textFlow](text-flow.html)

Link copied to clipboard

open override val [textFlow](text-flow.html): <Error class: unknown class>

The internal text flow, which the sideboard collects in order to receive line updates.

## Functions

[launchUpdate](launch-update.html)

Link copied to clipboard

fun [launchUpdate](launch-update.html)(text: Component)

Launches a new coroutine to execute [update](update.html) in there.

[update](update.html)

Link copied to clipboard

suspend fun [update](update.html)(text: Component)

Emits a new [text](update.html) value to the internal update flow.