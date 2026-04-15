[silk-network](../../index.html)/[net.silkmc.silk.network.packet](../index.html)/ServerToClientPacketDefinition

# ServerToClientPacketDefinition

class [ServerToClientPacketDefinition](index.html)<[T](index.html) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)>(id: Identifier, binaryFormat: BinaryFormat, deserializer: KSerializer<[T](index.html)>) : [AbstractPacketDefinition](../-abstract-packet-definition/index.html)<[T](index.html), [ClientPacketContext](../-client-packet-context/index.html)> ([source](https://github.com/SilkMC/silk/tree/main/silk-network/src/main/kotlin/net/silkmc/silk/network/packet/ServerToClientPacketDefinition.kt#L14))

See [s2cPacket](../s2c-packet.html) function, which constructs this packet definition class.

Members

## Constructors

[ServerToClientPacketDefinition](-server-to-client-packet-definition.html)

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

[receiveOnClient](receive-on-client.html)

Link copied to clipboard

fun [receiveOnClient](receive-on-client.html)(receiver: suspend (packet: [T](index.html), context: [ClientPacketContext](../-client-packet-context/index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html))

Executes the given [receiver](receive-on-client.html) as a callback when this packet is received on the client-side.

[send](send.html)

Link copied to clipboard

fun [send](send.html)(value: [T](index.html), player: ServerPlayer)

Sends the given [value](send.html) to the given [player](send.html). This will result in the serialization of the given value.

[sendToAll](send-to-all.html)

Link copied to clipboard

fun [sendToAll](send-to-all.html)(value: [T](index.html))

Sends the given [value](send-to-all.html) to **all** players on the server. This will result the serialization of the given value.