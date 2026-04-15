[silk-commands](../../index.html)/[net.silkmc.silk.commands](../index.html)/[CommandBuilder](index.html)/runsAsync

# runsAsync

infix inline fun [runsAsync](runs-async.html)(crossinline block: suspend CommandContext<[Source](index.html)>.() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)): <Error class: unknown class>([source](https://github.com/SilkMC/silk/tree/main/silk-commands/src/main/kotlin/net/silkmc/silk/commands/CommandBuilder.kt#L106))

Does the same as [runs](runs.html) (see its docs for more information), but launches the command logic in an async coroutine.

#### See also

[CommandBuilder.runs](runs.html)