[silk-core](../index.html)/[net.silkmc.silk.core.item](index.html)/setSkullPlayer

# setSkullPlayer

fun ItemStack.[setSkullPlayer](set-skull-player.html)(player: ServerPlayer)([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/item/ItemBuilder.kt#L143))

Configures the `minecraft:profile` item component to represent the given player (specified via GameProfile.id in its game profile).

The internal GameProfile.name can be anything, but it *should* match the actual player name.

```
skullStack.setSkullPlayer(server.playerList.getPlayerByName("Notch"))
```

Content copied to clipboard