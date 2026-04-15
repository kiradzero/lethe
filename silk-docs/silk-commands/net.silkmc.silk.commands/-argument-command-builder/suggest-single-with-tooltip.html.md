[silk-commands](../../index.html)/[net.silkmc.silk.commands](../index.html)/[ArgumentCommandBuilder](index.html)/suggestSingleWithTooltip

# suggestSingleWithTooltip

inline fun [suggestSingleWithTooltip](suggest-single-with-tooltip.html)(crossinline suggestionBuilder: (CommandContext<[Source](index.html)>) -> [Pair](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-pair/index.html)<[Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html), Message>?): [ArgumentCommandBuilder](index.html)<[Source](index.html), [T](index.html)>([source](https://github.com/SilkMC/silk/tree/main/silk-commands/src/main/kotlin/net/silkmc/silk/commands/CommandBuilder.kt#L365))

Suggest the value which is the result of the [suggestionBuilder](suggest-single-with-tooltip.html). Additionaly, a separate tooltip associated with the suggestion will be shown as well.