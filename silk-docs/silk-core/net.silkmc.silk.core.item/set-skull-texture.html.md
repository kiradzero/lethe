[silk-core](../index.html)/[net.silkmc.silk.core.item](index.html)/setSkullTexture

# setSkullTexture

fun ItemStack.[setSkullTexture](set-skull-texture.html)(texture: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)? = null, uuid: [UUID](https://docs.oracle.com/javase/8/docs/api/java/util/UUID.html)? = null, name: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)? = null)([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/item/ItemBuilder.kt#L117))

Configures the `minecraft:profile` item component to have the given texture. It can be provided via [texture](set-skull-texture.html), [uuid](set-skull-texture.html) or [name](set-skull-texture.html). If provided, the [texture](set-skull-texture.html) has to be base64 encoded.

You can find a lot of heads with the associated base64 values on [minecraft-heads.com](https://minecraft-heads.com/).

Possible ways of using this function are:

```
// base64 encoded texture json (this example is truncated)  
skullStack.setSkullTexture(texture = "eyJ0ZXh0dXJlcyI6ey...")  
// or  
skullStack.setSkullTexture(uuid = uuid = UUID.fromString("069a79f4-44e9-4726-a5be-fca90e38aaf5"))  
// or  
skullStack.setSkullTexture(name = "Notch")
```

Content copied to clipboard

Beware that not setting the texture directly will result in an API call to Mojang.