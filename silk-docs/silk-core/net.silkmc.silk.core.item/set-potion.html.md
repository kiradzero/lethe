[silk-core](../index.html)/[net.silkmc.silk.core.item](index.html)/setPotion

# setPotion

fun ItemStack.[setPotion](set-potion.html)(potionHolder: Holder<Potion>)([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/item/ItemBuilder.kt#L83))

Sets the given potion for this ItemStack.

If you want to pass a custom potion, make sure to register it in the potion registry first.

Example usage:

```
itemStack(Items.POTION) {  
    setPotion(Potions.HEALING)  
}
```

Content copied to clipboard

---

fun ItemStack.[setPotion](set-potion.html)(potion: Potion)([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/item/ItemBuilder.kt#L89))

### Deprecated

Use the setPotion function with a holder instead. This function searches for the holder in the potion registry for compatibility only!