[silk-persistence](../../index.html)/[net.silkmc.silk.persistence](../index.html)/[PersistentCompound](index.html)/getAndRemove

# getAndRemove

inline fun <[T](get-and-remove.html) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)> [getAndRemove](get-and-remove.html)(key: [CompoundKey](../-compound-key/index.html)<[T](get-and-remove.html)>): [T](get-and-remove.html)?([source](https://github.com/SilkMC/silk/tree/main/silk-persistence/src/main/kotlin/net/silkmc/silk/persistence/PersistentCompound.kt#L81))

Removes the current value associated with the given [key](get-and-remove.html). Additionally, this function returns the value that was removed, **if** one was removed. Otherwise, the return value will be null.

Note: Calling this function may result in deserialization of the value which was deleted from the internal CompoundTag, if the removed value was not loaded into memory.