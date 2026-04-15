[silk-game](../../index.html)/[net.silkmc.silk.game.sideboard](../index.html)/Sideboard

# Sideboard

class [Sideboard](index.html)(name: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), displayName: Component, numberFormat: NumberFormat, lines: [List](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-list/index.html)<[SideboardLine](../-sideboard-line/index.html)>)([source](https://github.com/SilkMC/silk/tree/main/silk-game/src/main/kotlin/net/silkmc/silk/game/sideboard/Sideboard.kt#L21))

A sideboard which can be displayed to a variable collection of players using the [displayToPlayer](display-to-player.html) function. A sideboard is an abstraction of Minecraft's server side scoreboards displayed on the right-hand side of the screen.

**Note:** You probably want to build this class using the sideboard builder API. See [sideboard](../sideboard.html)!

Members

## Constructors

[Sideboard](-sideboard.html)

Link copied to clipboard

constructor(name: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), displayName: Component, numberFormat: NumberFormat, lines: [List](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-list/index.html)<[SideboardLine](../-sideboard-line/index.html)>)

## Properties

[scoreboard](scoreboard.html)

Link copied to clipboard

val [scoreboard](scoreboard.html): <Error class: unknown class>

## Functions

[displayToPlayer](display-to-player.html)

Link copied to clipboard

fun [displayToPlayer](display-to-player.html)(player: ServerPlayer)

Shows this sideboard to the given [player](display-to-player.html). This registers the player for receiving updates on the sideboard, until he leaves the server.

[hideFromPlayer](hide-from-player.html)

Link copied to clipboard

fun [hideFromPlayer](hide-from-player.html)(player: ServerPlayer)

Hides this sideboard from the given [player](hide-from-player.html). This also unregisters the player from receiving any further updates on the sideboard.