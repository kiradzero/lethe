[silk-commands](../index.html)/[net.silkmc.silk.commands](index.html)/clientCommand

# clientCommand

@Environment(value = EnvType.CLIENT)

inline fun [clientCommand](client-command.html)(name: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), register: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = true, builder: [LiteralCommandBuilder](-literal-command-builder/index.html)<[ClientCommandSourceStack](-client-command-source-stack/index.html)>.() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html) = {}): [RegistrableCommand](-registrable-command/index.html)<[ClientCommandSourceStack](-client-command-source-stack/index.html)>([source](https://github.com/SilkMC/silk/tree/main/silk-commands/src/main/kotlin/net/silkmc/silk/commands/CommandBuilder.kt#L548))

Creates a new client command. Opens a [LiteralCommandBuilder](-literal-command-builder/index.html). This command will work on the client, even if the player is connected to a third party server.

#### Parameters

name

the name of the root command

register

if true, the command will automatically be registered