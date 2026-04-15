[silk-network](../index.html)/net.silkmc.silk.network.packet

# Package-level declarations

Utilities for creating client-to-server and server-to-client packets

TypesFunctions

## Types

[AbstractPacketDefinition](-abstract-packet-definition/index.html)

Link copied to clipboard

sealed class [AbstractPacketDefinition](-abstract-packet-definition/index.html)<[T](-abstract-packet-definition/index.html) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html), [C](-abstract-packet-definition/index.html)>

Abstraction of server-to-client and client-to-server packets. See [ServerToClientPacketDefinition](-server-to-client-packet-definition/index.html) and [ClientToServerPacketDefinition](-client-to-server-packet-definition/index.html). Additionally, this class is partially the basis of [ClientToClientPacketDefinition](-client-to-client-packet-definition/index.html).

[ClientPacketContext](-client-packet-context/index.html)

Link copied to clipboard

class [ClientPacketContext](-client-packet-context/index.html)(val client: Minecraft = Minecraft.getInstance())

[ClientToClientPacketDefinition](-client-to-client-packet-definition/index.html)

Link copied to clipboard

class [ClientToClientPacketDefinition](-client-to-client-packet-definition/index.html)<[T](-client-to-client-packet-definition/index.html) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)>(id: Identifier, binaryFormat: BinaryFormat, deserializer: KSerializer<[T](-client-to-client-packet-definition/index.html)>) : [AbstractPacketDefinition](-abstract-packet-definition/index.html)<[T](-client-to-client-packet-definition/index.html), [ClientPacketContext](-client-packet-context/index.html)>

See [c2cPacket](c2c-packet.html) function, which constructs this packet definition class.

[ClientToServerPacketDefinition](-client-to-server-packet-definition/index.html)

Link copied to clipboard

class [ClientToServerPacketDefinition](-client-to-server-packet-definition/index.html)<[T](-client-to-server-packet-definition/index.html) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)>(id: Identifier, binaryFormat: BinaryFormat, deserializer: KSerializer<[T](-client-to-server-packet-definition/index.html)>) : [AbstractPacketDefinition](-abstract-packet-definition/index.html)<[T](-client-to-server-packet-definition/index.html), [ServerPacketContext](-server-packet-context/index.html)>

See [c2sPacket](c2s-packet.html) function, which constructs this packet definition class.

[ServerPacketContext](-server-packet-context/index.html)

Link copied to clipboard

class [ServerPacketContext](-server-packet-context/index.html)(val server: MinecraftServer, val player: ServerPlayer, val handler: ServerGamePacketListenerImpl)

[ServerPacketForwarder](-server-packet-forwarder/index.html)

Link copied to clipboard

typealias [ServerPacketForwarder](-server-packet-forwarder/index.html)<[T](-server-packet-forwarder/index.html)> = suspend [ClientToClientPacketDefinition](-client-to-client-packet-definition/index.html)<[T](-server-packet-forwarder/index.html)>.(packet: [ClientToClientPacketDefinition.SerializedPacket](-client-to-client-packet-definition/-serialized-packet/index.html), context: [ServerPacketContext](-server-packet-context/index.html)) -> [Collection](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-collection/index.html)<ServerPlayer>

Used by the [ClientToClientPacketDefinition](-client-to-client-packet-definition/index.html), which requires a server-side forwarder.

[ServerToClientPacketDefinition](-server-to-client-packet-definition/index.html)

Link copied to clipboard

class [ServerToClientPacketDefinition](-server-to-client-packet-definition/index.html)<[T](-server-to-client-packet-definition/index.html) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)>(id: Identifier, binaryFormat: BinaryFormat, deserializer: KSerializer<[T](-server-to-client-packet-definition/index.html)>) : [AbstractPacketDefinition](-abstract-packet-definition/index.html)<[T](-server-to-client-packet-definition/index.html), [ClientPacketContext](-client-packet-context/index.html)>

See [s2cPacket](s2c-packet.html) function, which constructs this packet definition class.

## Functions

[c2cPacket](c2c-packet.html)

Link copied to clipboard

inline fun <[T](c2c-packet.html) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)> [c2cPacket](c2c-packet.html)(id: Identifier, format: BinaryFormat = Cbor): [ClientToClientPacketDefinition](-client-to-client-packet-definition/index.html)<[T](c2c-packet.html)>

Creates a new [ClientToClientPacketDefinition](-client-to-client-packet-definition/index.html). This packet can only be sent from the client to another client. The server will act as the middle man, it is responsible for forwarding this packet. The packet can only be sent in a typesafe way. The type is specified by [T](c2c-packet.html).

[c2sPacket](c2s-packet.html)

Link copied to clipboard

inline fun <[T](c2s-packet.html) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)> [c2sPacket](c2s-packet.html)(id: Identifier, format: BinaryFormat = Cbor): [ClientToServerPacketDefinition](-client-to-server-packet-definition/index.html)<[T](c2s-packet.html)>

Creates a new [ClientToServerPacketDefinition](-client-to-server-packet-definition/index.html). This packet can only be sent from the client to the current server. The packet can only be sent in a typesafe way. The type is specified by [T](c2s-packet.html).

[s2cPacket](s2c-packet.html)

Link copied to clipboard

inline fun <[T](s2c-packet.html) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)> [s2cPacket](s2c-packet.html)(id: Identifier, format: BinaryFormat = Cbor): [ServerToClientPacketDefinition](-server-to-client-packet-definition/index.html)<[T](s2c-packet.html)>

Creates a new [ServerToClientPacketDefinition](-server-to-client-packet-definition/index.html). This packet can only be sent from the server to one or multiple clients. The packet can only be sent in a typesafe way. The type is specified by [T](s2c-packet.html).