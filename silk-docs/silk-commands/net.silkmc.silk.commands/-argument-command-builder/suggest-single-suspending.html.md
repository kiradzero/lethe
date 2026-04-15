[silk-commands](../../index.html)/[net.silkmc.silk.commands](../index.html)/[ArgumentCommandBuilder](index.html)/suggestSingleSuspending

# suggestSingleSuspending

inline fun [suggestSingleSuspending](suggest-single-suspending.html)(coroutineScope: CoroutineScope = silkCoroutineScope, crossinline suggestionBuilder: suspend (CommandContext<[Source](index.html)>) -> [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)?): [ArgumentCommandBuilder](index.html)<[Source](index.html), [T](index.html)>([source](https://github.com/SilkMC/silk/tree/main/silk-commands/src/main/kotlin/net/silkmc/silk/commands/CommandBuilder.kt#L378))

Suggest the value which is the result of the [suggestionBuilder](suggest-single-suspending.html).

#### Parameters

coroutineScope

the CoroutineScope where the suggestion should be built in - an async scope by default, but you can change this to a synchronous scope using net.silkmc.silk.core.task.mcCoroutineScope