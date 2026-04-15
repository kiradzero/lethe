[silk-network](../../index.html)/[net.silkmc.silk.network.packet](../index.html)/AbstractPacketDefinition

# AbstractPacketDefinition

sealed class [AbstractPacketDefinition](index.html)<[T](index.html) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html), [C](index.html)>([source](https://github.com/SilkMC/silk/tree/main/silk-network/src/main/kotlin/net/silkmc/silk/network/packet/PacketDefinition.kt#L24))

Abstraction of server-to-client and client-to-server packets. See [ServerToClientPacketDefinition](../-server-to-client-packet-definition/index.html) and [ClientToServerPacketDefinition](../-client-to-server-packet-definition/index.html). Additionally, this class is partially the basis of [ClientToClientPacketDefinition](../-client-to-client-packet-definition/index.html).

#### Inheritors

[ClientToClientPacketDefinition](../-client-to-client-packet-definition/index.html)

[ClientToServerPacketDefinition](../-client-to-server-packet-definition/index.html)

[ServerToClientPacketDefinition](../-server-to-client-packet-definition/index.html)

Members

## Properties

[binaryFormat](binary-format.html)

Link copied to clipboard

val [binaryFormat](binary-format.html): BinaryFormat

[id](id.html)

Link copied to clipboard

val [id](id.html): Identifier

[streamCodec](stream-codec.html)

Link copied to clipboard

val [streamCodec](stream-codec.html): StreamCodec<FriendlyByteBuf, SilkPacketPayload>

[type](type.html)

Link copied to clipboard

val [type](type.html): CustomPacketPayload.Type<SilkPacketPayload>