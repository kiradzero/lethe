[silk-network](../../index.html)/[net.silkmc.silk.network.packet](../index.html)/[ServerToClientPacketDefinition](index.html)/receiveOnClient

# receiveOnClient

fun [receiveOnClient](receive-on-client.html)(receiver: suspend (packet: [T](index.html), context: [ClientPacketContext](../-client-packet-context/index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html))([source](https://github.com/SilkMC/silk/tree/main/silk-network/src/main/kotlin/net/silkmc/silk/network/packet/ServerToClientPacketDefinition.kt#L40))

Executes the given [receiver](receive-on-client.html) as a callback when this packet is received on the client-side.