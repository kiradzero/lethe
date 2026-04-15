[silk-commands](../../index.html)/[net.silkmc.silk.commands](../index.html)/[CommandBuilder](index.html)/requires

# requires

fun [requires](requires.html)(predicate: (source: [Source](index.html)) -> [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)): <Error class: unknown class>([source](https://github.com/SilkMC/silk/tree/main/silk-commands/src/main/kotlin/net/silkmc/silk/commands/CommandBuilder.kt#L220))

Specifies that the given predicate must return true for the [Source](index.html) in order for it to be able to execute this part of the command tree. Use this function on the root command node to secure the whole command.