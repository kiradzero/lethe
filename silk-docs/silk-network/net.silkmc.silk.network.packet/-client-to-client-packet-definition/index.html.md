[silk-network](../../index.html)/[net.silkmc.silk.network.packet](../index.html)/ClientToClientPacketDefinition

# ClientToClientPacketDefinition

class [ClientToClientPacketDefinition](index.html)<[T](index.html) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)>(id: Identifier, binaryFormat: BinaryFormat, deserializer: KSerializer<[T](index.html)>) : [AbstractPacketDefinition](../-abstract-packet-definition/index.html)<[T](index.html), [ClientPacketContext](../-client-packet-context/index.html)> ([source](https://github.com/SilkMC/silk/tree/main/silk-network/src/main/kotlin/net/silkmc/silk/network/packet/ClientToClientPacketDefinition.kt#L26))

See [c2cPacket](../c2c-packet.html) function, which constructs this packet definition class.

Members

## Constructors

[ClientToClientPacketDefinition](-client-to-client-packet-definition.html)

Link copied to clipboard

constructor(id: Identifier, binaryFormat: BinaryFormat, deserializer: KSerializer<[T](index.html)>)

## Types

[SerializedPacket](-serialized-packet/index.html)

Link copied to clipboard

@[JvmInline](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.jvm/-jvm-inline/index.html)

value class [SerializedPacket](-serialized-packet/index.html)(val bytes: [ByteArray](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-byte-array/index.html))

A wrapper around a byte array containing packet data. This wrapper will be used when forwarding packets on the server, since deserialization should only happen when requested.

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

[deserialize](deserialize.html)

Link copied to clipboard

fun [ClientToClientPacketDefinition.SerializedPacket](-serialized-packet/index.html).[deserialize](deserialize.html)(): [T](index.html)

Deserializes this serialized packet to an instance of its original class.

[forwardOnServer](forward-on-server.html)

Link copied to clipboard

fun [forwardOnServer](forward-on-server.html)(forwarder: [ServerPacketForwarder](../-server-packet-forwarder/index.html)<[T](index.html)>)

Specifies the forward logic (on the server, as it is the instance which forwards this packet). The returned player will receive the packet. Return null if you do not wish to forward this packet.

[receiveOnClient](receive-on-client.html)

Link copied to clipboard

fun [receiveOnClient](receive-on-client.html)(receiver: suspend (packet: [T](index.html), context: [ClientPacketContext](../-client-packet-context/index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html))

Executes the given [receiver](receive-on-client.html) as a callback when this packet is received on the client-side.

[send](send.html)

Link copied to clipboard

fun [send](send.html)(value: [T](index.html))

Sends the given [value](send.html) as a packet to the server, which will then forward it to players selected by the forwarder. You can specify the forwarder using [forwardOnServer](forward-on-server.html).