[silk-core](../../index.html)/[net.silkmc.silk.core.event](../index.html)/[PlayerEvents](index.html)/quitDuringLogin

# quitDuringLogin

val [quitDuringLogin](quit-during-login.html): [AsyncEvent](../-async-event/index.html)<[PlayerEvents.PlayerQuitDuringLoginEvent](-player-quit-during-login-event/index.html)>([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/event/PlayerEvents.kt#L53))

Called when a player disconnects during the login process.

Note: this only applies to the early login phase - for the configuration phase (between login and actual game join) see [quitDuringConfiguration](quit-during-configuration.html)

#### See also

[PlayerEvents.quitDuringConfiguration](quit-during-configuration.html)

[PlayerEvents.preQuit](pre-quit.html)