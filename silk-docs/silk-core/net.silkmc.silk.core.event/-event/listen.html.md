[silk-core](../../index.html)/[net.silkmc.silk.core.event](../index.html)/[Event](index.html)/listen

# listen

fun [listen](listen.html)(priority: [EventPriority](../-event-priority/index.html) = EventPriority.NORMAL, register: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = true, callback: ([MutableEventScope](../-mutable-event-scope/index.html), event: [T](index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)): [ListenerInstance](../-listener-instance/index.html)<\*>([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/event/Event.kt#L53))

Listens to this event. The [callback](listen.html) will always be called synchronously. This function is synchronized, so it may be called from any thread.

#### Return

the [ListenerInstance](../-listener-instance/index.html), making it possible to register and unregister the listener later

#### Parameters

priority

specifies the priority with which this listener will be called over the other listeners, see [EventPriority](../-event-priority/index.html) - for listeners which should be invoked synchronously after all mutations have taken place, see [monitor](monitor.html)

register

if true (the default), the listener will be register immediately