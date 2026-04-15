[silk-core](../../../index.html)/[net.silkmc.silk.core.event](../../index.html)/[Event](../index.html)/[Companion](index.html)/syncAsync

# syncAsync

fun <[T](sync-async.html)> [syncAsync](sync-async.html)(clientSide: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = false): [AsyncEvent](../../-async-event/index.html)<[T](sync-async.html)>([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/event/Event.kt#L102))

Creates an [AsyncEvent](../../-async-event/index.html) with synchronous and asynchronous listener invocation, accepting events of the type [T](sync-async.html). The scope S passed to this function determines what kind of actions can be performed in response to the event.

#### Parameters

scopeSupplier

creates the default scope for this event