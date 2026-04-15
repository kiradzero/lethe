[silk-network](../index.html)/[net.silkmc.silk.network.packet](index.html)/c2cPacket

# c2cPacket

inline fun <[T](c2c-packet.html) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)> [c2cPacket](c2c-packet.html)(id: Identifier, format: BinaryFormat = Cbor): [ClientToClientPacketDefinition](-client-to-client-packet-definition/index.html)<[T](c2c-packet.html)>([source](https://github.com/SilkMC/silk/tree/main/silk-network/src/main/kotlin/net/silkmc/silk/network/packet/Packets.kt#L45))

Creates a new [ClientToClientPacketDefinition](-client-to-client-packet-definition/index.html). This packet can only be sent from the client to another client. The server will act as the middle man, it is responsible for forwarding this packet. The packet can only be sent in a typesafe way. The type is specified by [T](c2c-packet.html).

#### Parameters

id

the Identifier allowing communication between server and client as they both know this identifier

format

(optional) the BinaryFormat instance used for serialization and deserialization of this packet (Cbor by default)