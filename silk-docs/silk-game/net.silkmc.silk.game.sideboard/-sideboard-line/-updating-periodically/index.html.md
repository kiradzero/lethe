[silk-game](../../../index.html)/[net.silkmc.silk.game.sideboard](../../index.html)/[SideboardLine](../index.html)/UpdatingPeriodically

# UpdatingPeriodically

open class [UpdatingPeriodically](index.html)(period: [Duration](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.time/-duration/index.html), updater: suspend () -> Component) : [SideboardLine](../index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-game/src/main/kotlin/net/silkmc/silk/game/sideboard/SideboardLine.kt#L77))

A sideboard line which displays the result of updater, which will be called periodically by the given [Duration](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.time/-duration/index.html) of period.

Members

## Constructors

[UpdatingPeriodically](-updating-periodically.html)

Link copied to clipboard

constructor(period: [Duration](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.time/-duration/index.html), updater: suspend () -> Component)

## Properties

[textFlow](text-flow.html)

Link copied to clipboard

open override val [textFlow](text-flow.html): <Error class: unknown class>

The internal text flow, which the sideboard collects in order to receive line updates.