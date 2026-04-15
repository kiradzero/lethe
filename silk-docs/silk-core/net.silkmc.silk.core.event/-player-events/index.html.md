[silk-core](../../index.html)/[net.silkmc.silk.core.event](../index.html)/PlayerEvents

# PlayerEvents

object [PlayerEvents](index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/event/PlayerEvents.kt#L10))

Members

## Types

[PlayerEvent](-player-event/index.html)

Link copied to clipboard

open class [PlayerEvent](-player-event/index.html)<[T](-player-event/index.html) : Player?>(val player: [T](-player-event/index.html))

[PlayerQuitDuringLoginEvent](-player-quit-during-login-event/index.html)

Link copied to clipboard

open class [PlayerQuitDuringLoginEvent](-player-quit-during-login-event/index.html)(val gameProfile: GameProfile?, val reason: Component)

[PlayerQuitEvent](-player-quit-event/index.html)

Link copied to clipboard

open class [PlayerQuitEvent](-player-quit-event/index.html)(player: ServerPlayer, val reason: Component) : [PlayerEvents.PlayerEvent](-player-event/index.html)<ServerPlayer>

## Properties

[postLogin](post-login.html)

Link copied to clipboard

val [postLogin](post-login.html): [AsyncEvent](../-async-event/index.html)<[PlayerEvents.PlayerEvent](-player-event/index.html)<ServerPlayer>>

Called after a player has received all login information from the server.

[preLogin](pre-login.html)

Link copied to clipboard

val [preLogin](pre-login.html): [AsyncEvent](../-async-event/index.html)<[PlayerEvents.PlayerEvent](-player-event/index.html)<ServerPlayer>>

Called before a player receives the login packet from the server.

[preQuit](pre-quit.html)

Link copied to clipboard

val [preQuit](pre-quit.html): [AsyncEvent](../-async-event/index.html)<[PlayerEvents.PlayerQuitEvent](-player-quit-event/index.html)>

Called before a player leaves the server. Will only be called when a player who was fully in-game leaves the server.

[quitDuringConfiguration](quit-during-configuration.html)

Link copied to clipboard

val [quitDuringConfiguration](quit-during-configuration.html): [AsyncEvent](../-async-event/index.html)<[PlayerEvents.PlayerQuitDuringLoginEvent](-player-quit-during-login-event/index.html)>

Called when a player disconnects in the configuration phase. This is the phase between login and actual game join.

[quitDuringLogin](quit-during-login.html)

Link copied to clipboard

val [quitDuringLogin](quit-during-login.html): [AsyncEvent](../-async-event/index.html)<[PlayerEvents.PlayerQuitDuringLoginEvent](-player-quit-during-login-event/index.html)>

Called when a player disconnects during the login process.