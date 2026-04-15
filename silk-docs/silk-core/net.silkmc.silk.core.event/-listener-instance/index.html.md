[silk-core](../../index.html)/[net.silkmc.silk.core.event](../index.html)/ListenerInstance

# ListenerInstance

class [ListenerInstance](index.html)<[L](index.html)>(lock: [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html), listener: [L](index.html), list: [MutableList](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-mutable-list/index.html)<[L](index.html)>)([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/event/ListenerInstance.kt#L7))

A simple instance class keeping track of a registered listener and making it possible to unregister it later.

Members

## Constructors

[ListenerInstance](-listener-instance.html)

Link copied to clipboard

constructor(lock: [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html), listener: [L](index.html), list: [MutableList](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-mutable-list/index.html)<[L](index.html)>)

## Functions

[register](register.html)

Link copied to clipboard

fun [register](register.html)()

Tries to register this listener, if it is not already registered.

[unregister](unregister.html)

Link copied to clipboard

fun [unregister](unregister.html)()

Unregisters this listener, meaning that it won't be called for new event invocations in the future.