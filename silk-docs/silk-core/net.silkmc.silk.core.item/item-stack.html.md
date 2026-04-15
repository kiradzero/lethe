[silk-core](../index.html)/[net.silkmc.silk.core.item](index.html)/itemStack

# itemStack

inline fun [itemStack](item-stack.html)(item: ItemLike, amount: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html) = 1, builder: ItemStack.() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)): <Error class: unknown class>([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/item/ItemBuilder.kt#L33))

A utility function for building complex [item](item-stack.html) stacks with the given [amount](item-stack.html).

```
itemStack(Items.FEATHER, amount = 64) {  
    setCustomName("Cool Feather")  
    enchant(Enchantments.FIRE_ASPECT, 1)  
}
```

Content copied to clipboard