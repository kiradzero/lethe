[silk-core](../index.html)/[net.silkmc.silk.core.server](index.html)/executeCommand

# executeCommand

fun MinecraftServer.[executeCommand](execute-command.html)(command: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html))([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/server/ServerExtensions.kt#L14))

Executes the given [command](execute-command.html) for this server.

Note that the [command](execute-command.html) must not contain the slash prefix.

---

fun MinecraftServer.[executeCommand](execute-command.html)(command: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), source: CommandSourceStack)([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/server/ServerExtensions.kt#L23))

Executes the given [command](execute-command.html) for the specified [source](execute-command.html).

Note that the [command](execute-command.html) must not contain the slash prefix.