[silk-network](../../../index.html)/[net.silkmc.silk.network.packet](../../index.html)/[ClientToClientPacketDefinition](../index.html)/SerializedPacket

# SerializedPacket

@[JvmInline](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.jvm/-jvm-inline/index.html)

value class [SerializedPacket](index.html)(val bytes: [ByteArray](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-byte-array/index.html))([source](https://github.com/SilkMC/silk/tree/main/silk-network/src/main/kotlin/net/silkmc/silk/network/packet/ClientToClientPacketDefinition.kt#L87))

A wrapper around a byte array containing packet data. This wrapper will be used when forwarding packets on the server, since deserialization should only happen when requested.

Members

## Constructors

[SerializedPacket](-serialized-packet.html)

Link copied to clipboard

constructor(bytes: [ByteArray](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-byte-array/index.html))

## Properties

[bytes](bytes.html)

Link copied to clipboard

val [bytes](bytes.html): [ByteArray](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-byte-array/index.html)