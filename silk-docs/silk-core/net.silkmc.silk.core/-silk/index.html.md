[silk-core](../../index.html)/[net.silkmc.silk.core](../index.html)/Silk

# Silk

object [Silk](index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/Silk.kt#L16))

An object containing global values used by Silk.

Members

## Properties

[currentServer](current-server.html)

Link copied to clipboard

val [currentServer](current-server.html): MinecraftServer?

[players](players.html)

Link copied to clipboard

val [players](players.html): [List](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-list/index.html)<ServerPlayer>

Returns the list of current players, or an empty list if no players are online or the server has not been started yet.

[server](server.html)

Link copied to clipboard

var [server](server.html): MinecraftServer?

The current MinecraftServer instance. This property is `null` when being accessed and no server has startet yet.

[serverOrThrow](server-or-throw.html)

Link copied to clipboard

val [serverOrThrow](server-or-throw.html): MinecraftServer

The current MinecraftServer instance. This property throws an [IllegalStateException](https://docs.oracle.com/javase/8/docs/api/java/lang/IllegalStateException.html) when being accessed and no server has startet yet.