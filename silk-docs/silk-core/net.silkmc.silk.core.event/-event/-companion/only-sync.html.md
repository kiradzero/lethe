[silk-core](../../../index.html)/[net.silkmc.silk.core.event](../../index.html)/[Event](../index.html)/[Companion](index.html)/onlySync

# onlySync

fun <[T](only-sync.html)> [onlySync](only-sync.html)(): [Event](../index.html)<[T](only-sync.html)>([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/event/Event.kt#L113))

Creates a classic [Event](../index.html) without async listener invocation, accepting events of the type [T](only-sync.html). The scope S passed to this function determines what kind of actions can be performed in response to the event.

#### Parameters

scopeSupplier

creates the default scope for this event