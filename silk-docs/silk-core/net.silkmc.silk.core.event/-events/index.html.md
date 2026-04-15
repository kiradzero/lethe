[silk-core](../../index.html)/[net.silkmc.silk.core.event](../index.html)/Events

# Events

object [Events](index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/event/EventNamespaces.kt#L12))

The base object for discovering events, check the extensions values of this object.

Members & Extensions

## Properties

[Entity](../-entity.html)

Link copied to clipboard

val [Events](index.html).[Entity](../-entity.html): [EntityEvents](../-entity-events/index.html)

Events for net.minecraft.world.entity.Entity. This includes players.

[Player](../-player.html)

Link copied to clipboard

val [Events](index.html).[Player](../-player.html): [PlayerEvents](../-player-events/index.html)

Events for actions specifically related to net.minecraft.world.entity.player.Player. For more general events, see [Events.Entity](../-entity.html).

[Server](../-server.html)

Link copied to clipboard

val [Events](index.html).[Server](../-server.html): [ServerEvents](../-server-events/index.html)

Events related to the net.minecraft.server.MinecraftServer.