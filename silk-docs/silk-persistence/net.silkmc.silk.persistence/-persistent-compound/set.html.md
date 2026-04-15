[silk-persistence](../../index.html)/[net.silkmc.silk.persistence](../index.html)/[PersistentCompound](index.html)/set

# set

operator fun <[T](set.html) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)> [set](set.html)(key: [CompoundKey](../-compound-key/index.html)<[T](set.html)>, value: [T](set.html))([source](https://github.com/SilkMC/silk/tree/main/silk-persistence/src/main/kotlin/net/silkmc/silk/persistence/PersistentCompound.kt#L33))

Puts the given value into the persistent storage.

Values **have to** be serializable. Annotate them with kotlinx.serialization.Serializable to enable support for fast serialization.

An exception to the above are values of the type net.minecraft.nbt.Tag. You can use these to skip serialization and deserialization. It is not as convenient to work with them, but they are faster.