[silk-persistence](../index.html)/[net.silkmc.silk.persistence](index.html)/nbtElementCompoundKey

# nbtElementCompoundKey

inline fun <[T](nbt-element-compound-key.html) : Tag> [nbtElementCompoundKey](nbt-element-compound-key.html)(id: Identifier): [CompoundKey](-compound-key/index.html)<[T](nbt-element-compound-key.html)>([source](https://github.com/SilkMC/silk/tree/main/silk-persistence/src/main/kotlin/net/silkmc/silk/persistence/CompoundKey.kt#L41))

Creates a [CompoundKey](-compound-key/index.html) which can be used to read and write data to a [PersistentCompound](-persistent-compound/index.html) in a typesafe way.

This compound key is meant specifically for values of the type Tag. These can be treated differently, as they don't have to be converted or serialized.

#### Parameters

id

the unique identifier for this key, this should contain your mod id