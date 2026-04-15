[silk-core](../../../index.html)/[net.silkmc.silk.core.event](../../index.html)/[Event](../index.html)/Companion

# Companion

object [Companion](index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/event/Event.kt#L92))

Members

## Functions

[onlySync](only-sync.html)

Link copied to clipboard

fun <[T](only-sync.html)> [onlySync](only-sync.html)(): [Event](../index.html)<[T](only-sync.html)>

Creates a classic [Event](../index.html) without async listener invocation, accepting events of the type [T](only-sync.html). The scope S passed to this function determines what kind of actions can be performed in response to the event.

[syncAsync](sync-async.html)

Link copied to clipboard

fun <[T](sync-async.html)> [syncAsync](sync-async.html)(clientSide: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = false): [AsyncEvent](../../-async-event/index.html)<[T](sync-async.html)>

Creates an [AsyncEvent](../../-async-event/index.html) with synchronous and asynchronous listener invocation, accepting events of the type [T](sync-async.html). The scope S passed to this function determines what kind of actions can be performed in response to the event.