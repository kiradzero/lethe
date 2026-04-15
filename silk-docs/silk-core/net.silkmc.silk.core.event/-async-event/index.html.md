[silk-core](../../index.html)/[net.silkmc.silk.core.event](../index.html)/AsyncEvent

# AsyncEvent

open class [AsyncEvent](index.html)<[T](index.html)>(val clientSide: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)) : [Event](../-event/index.html)<[T](index.html)> ([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/event/Event.kt#L126))

The same as [Event](../-event/index.html) but with additional async collectors (via a flow). This allows you to listen to the event asynchronously in a totally different CoroutineScope, and unregister via cancellation of that scope. To create an event of this type, have a look at the [Event.syncAsync](../-event/-companion/sync-async.html) and Event.syncAsyncImmutable functions.

Members

## Constructors

[AsyncEvent](-async-event.html)

Link copied to clipboard

constructor(clientSide: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html))

## Properties

[clientSide](client-side.html)

Link copied to clipboard

val [clientSide](client-side.html): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[flow](flow.html)

Link copied to clipboard

open val [flow](flow.html): <Error class: unknown class>

The internal [flow](flow.html) to which events are emitted. It has no buffer, so new calls to MutableSharedFlow.emit will suspend if the listeners have not finished handling the previous event.

[invokeScope](invoke-scope.html)

Link copied to clipboard

val [invokeScope](invoke-scope.html): <Error class: unknown class>

The scope used for emitting events without blocking the current execution.

[listenersByPriority](../-event/listeners-by-priority.html)

Link copied to clipboard

val [listenersByPriority](../-event/listeners-by-priority.html): [List](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-list/index.html)<[MutableList](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-mutable-list/index.html)<([MutableEventScope](../-mutable-event-scope/index.html), [T](index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)>>

The listeners added by [listen](../-event/listen.html), sorted by [EventPriority](../-event-priority/index.html) via the index in the outer list.

[monitorListeners](../-event/monitor-listeners.html)

Link copied to clipboard

val [monitorListeners](../-event/monitor-listeners.html): [MutableList](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-mutable-list/index.html)<([T](index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)>

The listeners added by [monitor](../-event/monitor.html).

## Functions

[collect](collect.html)

Link copied to clipboard

suspend fun [collect](collect.html)(collector: FlowCollector<[T](index.html)>)

Calls SharedFlow.collect on the underlying [flow](flow.html). This way the [collector](collect.html) receives all events. Note that the thread and / or CoroutineScope you call this in decides on which thread you handle the events.

[collectInScope](collect-in-scope.html)

Link copied to clipboard

fun [collectInScope](collect-in-scope.html)(collector: FlowCollector<[T](index.html)>): Job

[collectInScopeSync](collect-in-scope-sync.html)

Link copied to clipboard

fun [collectInScopeSync](collect-in-scope-sync.html)(collector: FlowCollector<[T](index.html)>): Job

[invoke](invoke.html)

Link copied to clipboard

open override fun [invoke](invoke.html)(instance: [T](index.html))

Invokes this event. Calling this function will trigger all listeners and collectors.

[listen](../-event/listen.html)

Link copied to clipboard

fun [listen](../-event/listen.html)(priority: [EventPriority](../-event-priority/index.html) = EventPriority.NORMAL, register: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = true, callback: ([MutableEventScope](../-mutable-event-scope/index.html), event: [T](index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)): [ListenerInstance](../-listener-instance/index.html)<\*>

Listens to this event. The [callback](../-event/listen.html) will always be called synchronously. This function is synchronized, so it may be called from any thread.

[monitor](../-event/monitor.html)

Link copied to clipboard

fun [monitor](../-event/monitor.html)(register: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = true, callback: ([T](index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)): [ListenerInstance](../-listener-instance/index.html)<\*>

Monitors this event. This is the same as [listen](../-event/listen.html), but you do not have access to the mutable functions of the event scope. This [callback](../-event/monitor.html) will be executed **after** [EventPriority.LAST](../-event-priority/-l-a-s-t/index.html), therefore monitor sees the final state.