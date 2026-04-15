[silk-network](../../index.html)/[net.silkmc.silk.network.packet](../index.html)/ServerPacketContext

# ServerPacketContext

class [ServerPacketContext](index.html)(val server: MinecraftServer, val player: ServerPlayer, val handler: ServerGamePacketListenerImpl)([source](https://github.com/SilkMC/silk/tree/main/silk-network/src/main/kotlin/net/silkmc/silk/network/packet/PacketContext.kt#L8))

Members

## Constructors

[ServerPacketContext](-server-packet-context.html)

Link copied to clipboard

constructor(handler: ServerGamePacketListenerImpl)

constructor(server: MinecraftServer, player: ServerPlayer, handler: ServerGamePacketListenerImpl)

## Properties

[handler](handler.html)

Link copied to clipboard

val [handler](handler.html): ServerGamePacketListenerImpl

[player](player.html)

Link copied to clipboard

val [player](player.html): ServerPlayer

[server](server.html)

Link copied to clipboard

val [server](server.html): MinecraftServer