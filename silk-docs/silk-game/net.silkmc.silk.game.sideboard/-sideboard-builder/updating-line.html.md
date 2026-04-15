[silk-game](../../index.html)/[net.silkmc.silk.game.sideboard](../index.html)/[SideboardBuilder](index.html)/updatingLine

# updatingLine

fun [updatingLine](updating-line.html)(period: [Duration](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.time/-duration/index.html), updater: suspend () -> Component)([source](https://github.com/SilkMC/silk/tree/main/silk-game/src/main/kotlin/net/silkmc/silk/game/sideboard/SideboardBuilder.kt#L90))

Adds a line where the content is updated periodically.

#### Parameters

period

the delay duration between each call to [updater](updating-line.html)

updater

the callback which is executed each time to get the content of the line