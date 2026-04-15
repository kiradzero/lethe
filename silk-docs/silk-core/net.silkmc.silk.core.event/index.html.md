[silk-core](../index.html)/net.silkmc.silk.core.event

# Package-level declarations

TypesProperties

## Types

[AsyncEvent](-async-event/index.html)

Link copied to clipboard

open class [AsyncEvent](-async-event/index.html)<[T](-async-event/index.html)>(val clientSide: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)) : [Event](-event/index.html)<[T](-async-event/index.html)>

The same as [Event](-event/index.html) but with additional async collectors (via a flow). This allows you to listen to the event asynchronously in a totally different CoroutineScope, and unregister via cancellation of that scope. To create an event of this type, have a look at the [Event.syncAsync](-event/-companion/sync-async.html) and Event.syncAsyncImmutable functions.

[Cancellable](-cancellable/index.html)

Link copied to clipboard

interface [Cancellable](-cancellable/index.html)

[EntityEvents](-entity-events/index.html)

Link copied to clipboard

object [EntityEvents](-entity-events/index.html)

[Event](-event/index.html)

Link copied to clipboard

open class [Event](-event/index.html)<[T](-event/index.html)>

The base event implementation with synchronous listeners. To create a new event of this type, have a look at the [onlySync](-event/-companion/only-sync.html) and [syncAsync](-event/-companion/sync-async.html) functions in the `companion object`.

[EventPriority](-event-priority/index.html)

Link copied to clipboard

enum [EventPriority](-event-priority/index.html) : [Enum](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-enum/index.html)<[EventPriority](-event-priority/index.html)>

Enum constants representing a priority which an event listener may have over other event listeners. The priority goes from [FIRST](-event-priority/-f-i-r-s-t/index.html) (executed before everything else) to [LAST](-event-priority/-l-a-s-t/index.html) (executed after everything else has finished).

[Events](-events/index.html)

Link copied to clipboard

object [Events](-events/index.html)

The base object for discovering events, check the extensions values of this object.

[EventScopeProperty](-event-scope-property/index.html)

Link copied to clipboard

class [EventScopeProperty](-event-scope-property/index.html)<[V](-event-scope-property/index.html)>(value: [V](-event-scope-property/index.html))

A property which wraps a variable of type [V](-event-scope-property/index.html). Its value can only be mutated inside a [MutableEventScope](-mutable-event-scope/index.html), which protects it from misuse.

[ListenerInstance](-listener-instance/index.html)

Link copied to clipboard

class [ListenerInstance](-listener-instance/index.html)<[L](-listener-instance/index.html)>(lock: [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html), listener: [L](-listener-instance/index.html), list: [MutableList](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-mutable-list/index.html)<[L](-listener-instance/index.html)>)

A simple instance class keeping track of a registered listener and making it possible to unregister it later.

[MutableEventScope](-mutable-event-scope/index.html)

Link copied to clipboard

object [MutableEventScope](-mutable-event-scope/index.html)

A marker which can be passed to event handlers to make the event scope mutable. Functions which mutate the scope will require this marker in the context.

[PlayerEvents](-player-events/index.html)

Link copied to clipboard

object [PlayerEvents](-player-events/index.html)

[ServerEvents](-server-events/index.html)

Link copied to clipboard

object [ServerEvents](-server-events/index.html)

## Properties

[Entity](-entity.html)

Link copied to clipboard

val [Events](-events/index.html).[Entity](-entity.html): [EntityEvents](-entity-events/index.html)

Events for net.minecraft.world.entity.Entity. This includes players.

[Player](-player.html)

Link copied to clipboard

val [Events](-events/index.html).[Player](-player.html): [PlayerEvents](-player-events/index.html)

Events for actions specifically related to net.minecraft.world.entity.player.Player. For more general events, see [Events.Entity](-entity.html).

[Server](-server.html)

Link copied to clipboard

val [Events](-events/index.html).[Server](-server.html): [ServerEvents](-server-events/index.html)

Events related to the net.minecraft.server.MinecraftServer.