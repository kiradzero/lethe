[silk-core](../index.html)/[net.silkmc.silk.core.item](index.html)/setItemName

# setItemName

inline fun ItemStack.[setItemName](set-item-name.html)(baseText: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)? = null, builder: [LiteralTextBuilder](../net.silkmc.silk.core.text/-literal-text-builder/index.html).() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html) = {})([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/item/ItemBuilder.kt#L66))

Opens a [LiteralTextBuilder](../net.silkmc.silk.core.text/-literal-text-builder/index.html) to change the `minecraft:item_name` item component of the item stack. Names set by `minecraft:item_name` would behave as the default name of this item (for example it will not show up when hovering an item frame with this item stack in it). Sets DataComponents.ITEM\_NAME.

#### See also

[literalText](../net.silkmc.silk.core.text/literal-text.html)