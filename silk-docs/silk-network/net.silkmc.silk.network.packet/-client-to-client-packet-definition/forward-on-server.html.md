[silk-network](../../index.html)/[net.silkmc.silk.network.packet](../index.html)/[ClientToClientPacketDefinition](index.html)/forwardOnServer

# forwardOnServer

fun [forwardOnServer](forward-on-server.html)(forwarder: [ServerPacketForwarder](../-server-packet-forwarder/index.html)<[T](index.html)>)([source](https://github.com/SilkMC/silk/tree/main/silk-network/src/main/kotlin/net/silkmc/silk/network/packet/ClientToClientPacketDefinition.kt#L68))

Specifies the forward logic (on the server, as it is the instance which forwards this packet). The returned player will receive the packet. Return null if you do not wish to forward this packet.