[silk-network](../index.html)/[net.silkmc.silk.network.packet](index.html)/c2sPacket

# c2sPacket

inline fun <[T](c2s-packet.html) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)> [c2sPacket](c2s-packet.html)(id: Identifier, format: BinaryFormat = Cbor): [ClientToServerPacketDefinition](-client-to-server-packet-definition/index.html)<[T](c2s-packet.html)>([source](https://github.com/SilkMC/silk/tree/main/silk-network/src/main/kotlin/net/silkmc/silk/network/packet/Packets.kt#L31))

Creates a new [ClientToServerPacketDefinition](-client-to-server-packet-definition/index.html). This packet can only be sent from the client to the current server. The packet can only be sent in a typesafe way. The type is specified by [T](c2s-packet.html).

#### Parameters

id

the Identifier allowing communication between server and client as they both know this identifier

format

(optional) the BinaryFormat instance used for serialization and deserialization of this packet (Cbor by default)