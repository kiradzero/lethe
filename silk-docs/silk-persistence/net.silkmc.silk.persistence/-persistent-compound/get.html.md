[silk-persistence](../../index.html)/[net.silkmc.silk.persistence](../index.html)/[PersistentCompound](index.html)/get

# get

inline operator fun <[T](get.html) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)> [get](get.html)(key: [CompoundKey](../-compound-key/index.html)<[T](get.html)>): [T](get.html)?([source](https://github.com/SilkMC/silk/tree/main/silk-persistence/src/main/kotlin/net/silkmc/silk/persistence/PersistentCompound.kt#L50))

Tries to get the value for the given [key](get.html) and convert it to the given type [T](get.html).

The access is fast, as it caches deserialized values. But keep in mind that if a value has been deserialized by the game itself it has to be deserialized by Silk once (lazily) before it can be cached into memory.

Note: this function will only return null if the value is not present, it will still throw an exception if cast or conversion to the given type [T](get.html) failed