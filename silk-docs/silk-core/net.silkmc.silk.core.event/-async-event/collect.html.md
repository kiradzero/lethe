[silk-core](../../index.html)/[net.silkmc.silk.core.event](../index.html)/[AsyncEvent](index.html)/collect

# collect

suspend fun [collect](collect.html)(collector: FlowCollector<[T](index.html)>)([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/event/Event.kt#L180))

Calls SharedFlow.collect on the underlying [flow](flow.html). This way the [collector](collect.html) receives all events. Note that the thread and / or CoroutineScope you call this in decides on which thread you handle the events.

This function never completes, read the official collect docs for more info.