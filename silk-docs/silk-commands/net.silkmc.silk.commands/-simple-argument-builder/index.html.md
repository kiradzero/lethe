[silk-commands](../../index.html)/[net.silkmc.silk.commands](../index.html)/SimpleArgumentBuilder

# SimpleArgumentBuilder

typealias [SimpleArgumentBuilder](index.html)<[Source](index.html), [T](index.html)> = [ArgumentCommandBuilder](../-argument-command-builder/index.html)<[Source](index.html), [T](index.html)>.(argument: [ArgumentResolver](../-argument-resolver/index.html)<[Source](index.html), [T](index.html)>) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-commands/src/main/kotlin/net/silkmc/silk/commands/CommandBuilder.kt#L45))

The simple argument builder is a variant of an [ArgumentCommandBuilder](../-argument-command-builder/index.html) lambda function that supports [ArgumentResolver](../-argument-resolver/index.html) (passed as `it`).