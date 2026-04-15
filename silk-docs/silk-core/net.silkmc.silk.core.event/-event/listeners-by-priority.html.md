[silk-core](../../index.html)/[net.silkmc.silk.core.event](../index.html)/[Event](index.html)/listenersByPriority

# listenersByPriority

val [listenersByPriority](listeners-by-priority.html): [List](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-list/index.html)<[MutableList](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-mutable-list/index.html)<([MutableEventScope](../-mutable-event-scope/index.html), [T](index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)>>([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/event/Event.kt#L29))

The listeners added by [listen](listen.html), sorted by [EventPriority](../-event-priority/index.html) via the index in the outer list.