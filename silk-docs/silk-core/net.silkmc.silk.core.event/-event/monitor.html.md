[silk-core](../../index.html)/[net.silkmc.silk.core.event](../index.html)/[Event](index.html)/monitor

# monitor

fun [monitor](monitor.html)(register: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = true, callback: ([T](index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)): [ListenerInstance](../-listener-instance/index.html)<\*>([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/event/Event.kt#L67))

Monitors this event. This is the same as [listen](listen.html), but you do not have access to the mutable functions of the event scope. This [callback](monitor.html) will be executed **after** [EventPriority.LAST](../-event-priority/-l-a-s-t/index.html), therefore monitor sees the final state.