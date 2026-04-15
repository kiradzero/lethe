[silk-commands](../../index.html)/[net.silkmc.silk.commands](../index.html)/[ArgumentCommandBuilder](index.html)/suggestSingleWithTooltipSuspending

# suggestSingleWithTooltipSuspending

inline fun [suggestSingleWithTooltipSuspending](suggest-single-with-tooltip-suspending.html)(coroutineScope: CoroutineScope = silkCoroutineScope, crossinline suggestionBuilder: suspend (CommandContext<[Source](index.html)>) -> [Pair](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-pair/index.html)<[Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)?, Message>?): [ArgumentCommandBuilder](index.html)<[Source](index.html), [T](index.html)>([source](https://github.com/SilkMC/silk/tree/main/silk-commands/src/main/kotlin/net/silkmc/silk/commands/CommandBuilder.kt#L397))

Suggest the value which is the result of the [suggestionBuilder](suggest-single-with-tooltip-suspending.html). Additionaly, a separate tooltip associated with the suggestion will be shown as well.

#### Parameters

coroutineScope

the CoroutineScope where the suggestion should be built in - an async scope by default, but you can change this to a synchronous scope using net.silkmc.silk.core.task.mcCoroutineScope