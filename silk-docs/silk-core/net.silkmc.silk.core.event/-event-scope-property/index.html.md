[silk-core](../../index.html)/[net.silkmc.silk.core.event](../index.html)/EventScopeProperty

# EventScopeProperty

class [EventScopeProperty](index.html)<[V](index.html)>(value: [V](index.html))([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/event/EventScope.kt#L22))

A property which wraps a variable of type [V](index.html). Its value can only be mutated inside a [MutableEventScope](../-mutable-event-scope/index.html), which protects it from misuse.

See [context-receivers/contextual-delegated-properties KEEP](https://github.com/Kotlin/KEEP/blob/master/proposals/context-receivers.md#contextual-delegated-properties) for why this isn't being used as a delegate *yet*.

Members

## Constructors

[EventScopeProperty](-event-scope-property.html)

Link copied to clipboard

constructor(value: [V](index.html))

## Functions

[get](get.html)

Link copied to clipboard

fun [get](get.html)(): [V](index.html)

Returns the current value of this property.

[set](set.html)

Link copied to clipboard

fun [set](set.html)(value: [V](index.html))