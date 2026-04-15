[silk-persistence](../../index.html)/[net.silkmc.silk.persistence](../index.html)/[PersistentCompound](index.html)/getOrPut

# getOrPut

inline fun <[T](get-or-put.html) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)> [getOrPut](get-or-put.html)(key: [CompoundKey](../-compound-key/index.html)<[T](get-or-put.html)>, defaultValue: () -> [T](get-or-put.html)): [T](get-or-put.html)([source](https://github.com/SilkMC/silk/tree/main/silk-persistence/src/main/kotlin/net/silkmc/silk/persistence/PersistentCompound.kt#L122))

Executes the [get](get.html) function. If the result of the [get](get.html) function is null the [defaultValue](get-or-put.html) will be evaluated and put into the compound.

This function won't return null, it either returns the value in already present in the compound, or it will return the evaluated default value, after having stored it as well.

#### See also

[PersistentCompound.get](get.html)