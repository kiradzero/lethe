[silk-network](../../index.html)/[net.silkmc.silk.network.packet](../index.html)/[ClientToClientPacketDefinition](index.html)/send

# send

fun [send](send.html)(value: [T](index.html))([source](https://github.com/SilkMC/silk/tree/main/silk-network/src/main/kotlin/net/silkmc/silk/network/packet/ClientToClientPacketDefinition.kt#L60))

Sends the given [value](send.html) as a packet to the server, which will then forward it to players selected by the forwarder. You can specify the forwarder using [forwardOnServer](forward-on-server.html).