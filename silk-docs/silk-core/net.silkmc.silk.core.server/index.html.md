[silk-core](../index.html)/net.silkmc.silk.core.server

# Package-level declarations

General extensions for the Minecraft server

FunctionsProperties

## Properties

[players](players.html)

Link copied to clipboard

val MinecraftServer.[players](players.html): [List](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-list/index.html)<ServerPlayer>

Returns the list of current online players, or an empty list if no players are online.

[serverPath](server-path.html)

Link copied to clipboard

val MinecraftServer.[serverPath](server-path.html): [Path](https://docs.oracle.com/javase/8/docs/api/java/nio/file/Path.html)

Returns the current run directory of the server as an absolute [Path](https://docs.oracle.com/javase/8/docs/api/java/nio/file/Path.html).

## Functions

[executeCommand](execute-command.html)

Link copied to clipboard

fun MinecraftServer.[executeCommand](execute-command.html)(command: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html))

Executes the given [command](execute-command.html) for this server.

fun MinecraftServer.[executeCommand](execute-command.html)(command: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), source: CommandSourceStack)

Executes the given [command](execute-command.html) for the specified [source](execute-command.html).