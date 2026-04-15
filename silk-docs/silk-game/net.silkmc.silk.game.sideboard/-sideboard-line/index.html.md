[silk-game](../../index.html)/[net.silkmc.silk.game.sideboard](../index.html)/SideboardLine

# SideboardLine

interface [SideboardLine](index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-game/src/main/kotlin/net/silkmc/silk/game/sideboard/SideboardLine.kt#L16))

This interface represents one line in a [Sideboard](../-sideboard/index.html).

#### Inheritors

[Static](-static/index.html)

[Changing](-changing/index.html)

[Updatable](-updatable/index.html)

[UpdatingPeriodically](-updating-periodically/index.html)

[SimpleSideboardLine](../-simple-sideboard-line/index.html)

[ChangingSideboardLine](../-changing-sideboard-line/index.html)

Members

## Types

[Changing](-changing/index.html)

Link copied to clipboard

open class [Changing](-changing/index.html)(flow: Flow<Component>) : [SideboardLine](index.html)

Adds a line which changes whenever a new Component is emitted to the flow.

[Static](-static/index.html)

Link copied to clipboard

class [Static](-static/index.html)(text: Component) : [SideboardLine](index.html)

A sideboard line which always displays the same text.

[Updatable](-updatable/index.html)

Link copied to clipboard

open class [Updatable](-updatable/index.html)(initial: Component? = null) : [SideboardLine](index.html)

An updatable sideboard line, which might have an initial content, and can be changed at any time.

[UpdatingPeriodically](-updating-periodically/index.html)

Link copied to clipboard

open class [UpdatingPeriodically](-updating-periodically/index.html)(period: [Duration](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.time/-duration/index.html), updater: suspend () -> Component) : [SideboardLine](index.html)

A sideboard line which displays the result of updater, which will be called periodically by the given [Duration](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.time/-duration/index.html) of period.

## Properties

[textFlow](text-flow.html)

Link copied to clipboard

abstract val [textFlow](text-flow.html): Flow<Component>

The internal text flow, which the sideboard collects in order to receive line updates.