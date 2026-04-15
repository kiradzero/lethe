[silk-network](../../index.html)/[net.silkmc.silk.network.packet](../index.html)/ServerPacketForwarder

# ServerPacketForwarder

typealias [ServerPacketForwarder](index.html)<[T](index.html)> = suspend [ClientToClientPacketDefinition](../-client-to-client-packet-definition/index.html)<[T](index.html)>.(packet: [ClientToClientPacketDefinition.SerializedPacket](../-client-to-client-packet-definition/-serialized-packet/index.html), context: [ServerPacketContext](../-server-packet-context/index.html)) -> [Collection](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-collection/index.html)<ServerPlayer>([source](https://github.com/SilkMC/silk/tree/main/silk-network/src/main/kotlin/net/silkmc/silk/network/packet/ClientToClientPacketDefinition.kt#L18))

Used by the [ClientToClientPacketDefinition](../-client-to-client-packet-definition/index.html), which requires a server-side forwarder.