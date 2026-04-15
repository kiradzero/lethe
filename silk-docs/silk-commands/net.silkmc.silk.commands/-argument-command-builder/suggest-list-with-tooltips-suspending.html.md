[silk-commands](../../index.html)/[net.silkmc.silk.commands](../index.html)/[ArgumentCommandBuilder](index.html)/suggestListWithTooltipsSuspending

# suggestListWithTooltipsSuspending

inline fun [suggestListWithTooltipsSuspending](suggest-list-with-tooltips-suspending.html)(coroutineScope: CoroutineScope = silkCoroutineScope, crossinline suggestionsBuilder: (CommandContext<[Source](index.html)>) -> [Iterable](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-iterable/index.html)<[Pair](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-pair/index.html)<[Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)?, Message>?>?): [ArgumentCommandBuilder](index.html)<[Source](index.html), [T](index.html)>([source](https://github.com/SilkMC/silk/tree/main/silk-commands/src/main/kotlin/net/silkmc/silk/commands/CommandBuilder.kt#L459))

Suggest the entries of the iterable which is the result of the [suggestionsBuilder](suggest-list-with-tooltips-suspending.html). Additionaly, a separate tooltip associated with each suggestion will be shown as well.

#### Parameters

coroutineScope

the CoroutineScope where the suggestions should be built in - an async scope by default, but you can change this to a synchronous scope using net.silkmc.silk.core.task.mcCoroutineScope