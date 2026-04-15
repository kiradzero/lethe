[silk-core](../index.html)/net.silkmc.silk.core.item

# Package-level declarations

ItemStack builder and ItemStack modification extensions

Functions

## Functions

[itemStack](item-stack.html)

Link copied to clipboard

inline fun [itemStack](item-stack.html)(item: ItemLike, amount: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html) = 1, builder: ItemStack.() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)): <Error class: unknown class>

A utility function for building complex [item](item-stack.html) stacks with the given [amount](item-stack.html).

[setCustomName](set-custom-name.html)

Link copied to clipboard

inline fun ItemStack.[setCustomName](set-custom-name.html)(baseText: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)? = null, builder: [LiteralTextBuilder](../net.silkmc.silk.core.text/-literal-text-builder/index.html).() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html) = {})

Opens a [LiteralTextBuilder](../net.silkmc.silk.core.text/-literal-text-builder/index.html) to change the custom name of the item stack. Sets DataComponents.CUSTOM\_NAME.

[setItemName](set-item-name.html)

Link copied to clipboard

inline fun ItemStack.[setItemName](set-item-name.html)(baseText: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)? = null, builder: [LiteralTextBuilder](../net.silkmc.silk.core.text/-literal-text-builder/index.html).() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html) = {})

Opens a [LiteralTextBuilder](../net.silkmc.silk.core.text/-literal-text-builder/index.html) to change the `minecraft:item_name` item component of the item stack. Names set by `minecraft:item_name` would behave as the default name of this item (for example it will not show up when hovering an item frame with this item stack in it). Sets DataComponents.ITEM\_NAME.

[setLore](set-lore.html)

Link copied to clipboard

fun ItemStack.[setLore](set-lore.html)(text: [Collection](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-collection/index.html)<Component>)

Sets the item lore, which is displayed below the display name of the item stack. Each element of the [text](set-lore.html) collection represents one line.

[setPotion](set-potion.html)

Link copied to clipboard

fun ItemStack.[setPotion](set-potion.html)(potionHolder: Holder<Potion>)

Sets the given potion for this ItemStack.

fun ItemStack.[setPotion](set-potion.html)(potion: Potion)

[setSkullPlayer](set-skull-player.html)

Link copied to clipboard

fun ItemStack.[setSkullPlayer](set-skull-player.html)(player: ServerPlayer)

Configures the `minecraft:profile` item component to represent the given player (specified via GameProfile.id in its game profile).

[setSkullTexture](set-skull-texture.html)

Link copied to clipboard

fun ItemStack.[setSkullTexture](set-skull-texture.html)(texture: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)? = null, uuid: [UUID](https://docs.oracle.com/javase/8/docs/api/java/util/UUID.html)? = null, name: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)? = null)

Configures the `minecraft:profile` item component to have the given texture. It can be provided via [texture](set-skull-texture.html), [uuid](set-skull-texture.html) or [name](set-skull-texture.html). If provided, the [texture](set-skull-texture.html) has to be base64 encoded.