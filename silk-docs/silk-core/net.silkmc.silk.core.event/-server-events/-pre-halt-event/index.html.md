[silk-core](../../../index.html)/[net.silkmc.silk.core.event](../../index.html)/[ServerEvents](../index.html)/PreHaltEvent

# PreHaltEvent

class [PreHaltEvent](index.html)(val server: MinecraftServer) : [ServerEvents.ServerEvent](../-server-event/index.html), [Cancellable](../../-cancellable/index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/event/ServerEvents.kt#L31))

Members

## Constructors

[PreHaltEvent](-pre-halt-event.html)

Link copied to clipboard

constructor(server: MinecraftServer)

## Properties

[isCancelled](is-cancelled.html)

Link copied to clipboard

open override val [isCancelled](is-cancelled.html): [EventScopeProperty](../../-event-scope-property/index.html)<[Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)>

[server](../-server-event/server.html)

Link copied to clipboard

val [server](../-server-event/server.html): MinecraftServer