[silk-network](../../index.html)/[net.silkmc.silk.network.packet](../index.html)/[ClientToServerPacketDefinition](index.html)/receiveOnServer

# receiveOnServer

fun [receiveOnServer](receive-on-server.html)(receiver: suspend (packet: [T](index.html), context: [ServerPacketContext](../-server-packet-context/index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html))([source](https://github.com/SilkMC/silk/tree/main/silk-network/src/main/kotlin/net/silkmc/silk/network/packet/ClientToServerPacketDefinition.kt#L29))

Executes the given [receiver](receive-on-server.html) as a callback when this packet is received on the server-side.