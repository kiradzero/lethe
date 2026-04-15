[silk-core](../../index.html)/[net.silkmc.silk.core.event](../index.html)/[AsyncEvent](index.html)/flow

# flow

open val [flow](flow.html): <Error class: unknown class>([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/event/Event.kt#L134))

The internal [flow](flow.html) to which events are emitted. It has no buffer, so new calls to MutableSharedFlow.emit will suspend if the listeners have not finished handling the previous event.