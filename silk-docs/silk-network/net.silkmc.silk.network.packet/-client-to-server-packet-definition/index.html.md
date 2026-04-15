[silk-network](../../index.html)/[net.silkmc.silk.network.packet](../index.html)/ClientToServerPacketDefinition

# ClientToServerPacketDefinition

class [ClientToServerPacketDefinition](index.html)<[T](index.html) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)>(id: Identifier, binaryFormat: BinaryFormat, deserializer: KSerializer<[T](index.html)>) : [AbstractPacketDefinition](../-abstract-packet-definition/index.html)<[T](index.html), [ServerPacketContext](../-server-packet-context/index.html)> ([source](https://github.com/SilkMC/silk/tree/main/silk-network/src/main/kotlin/net/silkmc/silk/network/packet/ClientToServerPacketDefinition.kt#L13))

See [c2sPacket](../c2s-packet.html) function, which constructs this packet definition class.

Members

## Constructors

[ClientToServerPacketDefinition](-client-to-server-packet-definition.html)

Link copied to clipboard

constructor(id: Identifier, binaryFormat: BinaryFormat, deserializer: KSerializer<[T](index.html)>)

## Properties

[binaryFormat](../-abstract-packet-definition/binary-format.html)

Link copied to clipboard

val [binaryFormat](../-abstract-packet-definition/binary-format.html): BinaryFormat

[id](../-abstract-packet-definition/id.html)

Link copied to clipboard

val [id](../-abstract-packet-definition/id.html): Identifier

[streamCodec](../-abstract-packet-definition/stream-codec.html)

Link copied to clipboard

val [streamCodec](../-abstract-packet-definition/stream-codec.html): StreamCodec<FriendlyByteBuf, SilkPacketPayload>

[type](../-abstract-packet-definition/type.html)

Link copied to clipboard

val [type](../-abstract-packet-definition/type.html): CustomPacketPayload.Type<SilkPacketPayload>

## Functions

[receiveOnServer](receive-on-server.html)

Link copied to clipboard

fun [receiveOnServer](receive-on-server.html)(receiver: suspend (packet: [T](index.html), context: [ServerPacketContext](../-server-packet-context/index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html))

Executes the given [receiver](receive-on-server.html) as a callback when this packet is received on the server-side.

[send](send.html)

Link copied to clipboard

fun [send](send.html)(value: [T](index.html))

Sends the given [value](send.html) as a packet to the server.