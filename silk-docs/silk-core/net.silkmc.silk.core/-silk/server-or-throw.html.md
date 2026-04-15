[silk-core](../../index.html)/[net.silkmc.silk.core](../index.html)/[Silk](index.html)/serverOrThrow

# serverOrThrow

val [serverOrThrow](server-or-throw.html): MinecraftServer([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/Silk.kt#L31))

The current MinecraftServer instance. This property throws an [IllegalStateException](https://docs.oracle.com/javase/8/docs/api/java/lang/IllegalStateException.html) when being accessed and no server has startet yet.