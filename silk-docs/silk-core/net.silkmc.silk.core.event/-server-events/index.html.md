[silk-core](../../index.html)/[net.silkmc.silk.core.event](../index.html)/ServerEvents

# ServerEvents

object [ServerEvents](index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/event/ServerEvents.kt#L7))

Members

## Types

[PreHaltEvent](-pre-halt-event/index.html)

Link copied to clipboard

class [PreHaltEvent](-pre-halt-event/index.html)(val server: MinecraftServer) : [ServerEvents.ServerEvent](-server-event/index.html), [Cancellable](../-cancellable/index.html)

[ServerEvent](-server-event/index.html)

Link copied to clipboard

open class [ServerEvent](-server-event/index.html)(val server: MinecraftServer)

## Properties

[postStart](post-start.html)

Link copied to clipboard

val [postStart](post-start.html): [AsyncEvent](../-async-event/index.html)<[ServerEvents.ServerEvent](-server-event/index.html)>

Called after the server has successfully started.

[postStop](post-stop.html)

Link copied to clipboard

val [postStop](post-stop.html): [AsyncEvent](../-async-event/index.html)<[ServerEvents.ServerEvent](-server-event/index.html)>

Called after the server has successfully stopped.

[preHalt](pre-halt.html)

Link copied to clipboard

val [preHalt](pre-halt.html): [AsyncEvent](../-async-event/index.html)<[ServerEvents.PreHaltEvent](-pre-halt-event/index.html)>

Called before the game loop is stopped (running set to false).

[preStart](pre-start.html)

Link copied to clipboard

val [preStart](pre-start.html): [AsyncEvent](../-async-event/index.html)<[ServerEvents.ServerEvent](-server-event/index.html)>

Called before the server is initialized.

[preStop](pre-stop.html)

Link copied to clipboard

val [preStop](pre-stop.html): [AsyncEvent](../-async-event/index.html)<[ServerEvents.ServerEvent](-server-event/index.html)>

Called before the server begins to shut down.