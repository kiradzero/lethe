[silk-commands](../../index.html)/[net.silkmc.silk.commands](../index.html)/[ArgumentCommandBuilder](index.html)/suggestListWithTooltips

# suggestListWithTooltips

inline fun [suggestListWithTooltips](suggest-list-with-tooltips.html)(crossinline suggestionsBuilder: (CommandContext<[Source](index.html)>) -> [Iterable](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-iterable/index.html)<[Pair](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-pair/index.html)<[Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)?, Message>?>?): [ArgumentCommandBuilder](index.html)<[Source](index.html), [T](index.html)>([source](https://github.com/SilkMC/silk/tree/main/silk-commands/src/main/kotlin/net/silkmc/silk/commands/CommandBuilder.kt#L425))

Suggest the entries of the iterable which is the result of the [suggestionsBuilder](suggest-list-with-tooltips.html). Additionaly, a separate tooltip associated with each suggestion will be shown as well.