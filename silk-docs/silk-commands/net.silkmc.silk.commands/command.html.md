[silk-commands](../index.html)/[net.silkmc.silk.commands](index.html)/command

# command

inline fun [command](command.html)(name: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), register: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = true, builder: [LiteralCommandBuilder](-literal-command-builder/index.html)<CommandSourceStack>.() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html) = {}): [RegistrableCommand](-registrable-command/index.html)<CommandSourceStack>([source](https://github.com/SilkMC/silk/tree/main/silk-commands/src/main/kotlin/net/silkmc/silk/commands/CommandBuilder.kt#L529))

Creates a new command. Opens a [LiteralCommandBuilder](-literal-command-builder/index.html).

#### Parameters

name

the name of the root command

register

if true, the command will automatically be registered