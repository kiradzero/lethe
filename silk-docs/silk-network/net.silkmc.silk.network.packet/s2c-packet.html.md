[silk-network](../index.html)/[net.silkmc.silk.network.packet](index.html)/s2cPacket

# s2cPacket

inline fun <[T](s2c-packet.html) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)> [s2cPacket](s2c-packet.html)(id: Identifier, format: BinaryFormat = Cbor): [ServerToClientPacketDefinition](-server-to-client-packet-definition/index.html)<[T](s2c-packet.html)>([source](https://github.com/SilkMC/silk/tree/main/silk-network/src/main/kotlin/net/silkmc/silk/network/packet/Packets.kt#L18))

Creates a new [ServerToClientPacketDefinition](-server-to-client-packet-definition/index.html). This packet can only be sent from the server to one or multiple clients. The packet can only be sent in a typesafe way. The type is specified by [T](s2c-packet.html).

#### Parameters

id

the Identifier allowing communication between server and client as they both know this identifier

format

(optional) the BinaryFormat instance used for serialization and deserialization of this packet (Cbor by default)