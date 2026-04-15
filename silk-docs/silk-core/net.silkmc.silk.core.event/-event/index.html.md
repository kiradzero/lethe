[silk-core](../../index.html)/[net.silkmc.silk.core.event](../index.html)/Event

# Event

open class [Event](index.html)<[T](index.html)>([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/event/Event.kt#L22))

The base event implementation with synchronous listeners. To create a new event of this type, have a look at the [onlySync](-companion/only-sync.html) and [syncAsync](-companion/sync-async.html) functions in the `companion object`.

#### Inheritors

[AsyncEvent](../-async-event/index.html)

Members

## Constructors

[Event](-event.html)

Link copied to clipboard

constructor()

## Types

[Companion](-companion/index.html)

Link copied to clipboard

object [Companion](-companion/index.html)

## Properties

[listenersByPriority](listeners-by-priority.html)

Link copied to clipboard

val [listenersByPriority](listeners-by-priority.html): [List](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-list/index.html)<[MutableList](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-mutable-list/index.html)<([MutableEventScope](../-mutable-event-scope/index.html), [T](index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)>>

The listeners added by [listen](listen.html), sorted by [EventPriority](../-event-priority/index.html) via the index in the outer list.

[monitorListeners](monitor-listeners.html)

Link copied to clipboard

val [monitorListeners](monitor-listeners.html): [MutableList](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-mutable-list/index.html)<([T](index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)>

The listeners added by [monitor](monitor.html).

## Functions

[invoke](invoke.html)

Link copied to clipboard

open fun [invoke](invoke.html)(instance: [T](index.html))

Invokes this event. Calling this function will trigger all listeners and collectors.

[listen](listen.html)

Link copied to clipboard

fun [listen](listen.html)(priority: [EventPriority](../-event-priority/index.html) = EventPriority.NORMAL, register: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = true, callback: ([MutableEventScope](../-mutable-event-scope/index.html), event: [T](index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)): [ListenerInstance](../-listener-instance/index.html)<\*>

Listens to this event. The [callback](listen.html) will always be called synchronously. This function is synchronized, so it may be called from any thread.

[monitor](monitor.html)

Link copied to clipboard

fun [monitor](monitor.html)(register: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = true, callback: ([T](index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)): [ListenerInstance](../-listener-instance/index.html)<\*>

Monitors this event. This is the same as [listen](listen.html), but you do not have access to the mutable functions of the event scope. This [callback](monitor.html) will be executed **after** [EventPriority.LAST](../-event-priority/-l-a-s-t/index.html), therefore monitor sees the final state.