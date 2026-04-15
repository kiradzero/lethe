[silk-persistence](../../index.html)/[net.silkmc.silk.persistence](../index.html)/[CompoundProvider](index.html)/compound

# compound

abstract val [compound](compound.html): [PersistentCompound](../-persistent-compound/index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-persistence/src/main/kotlin/net/silkmc/silk/persistence/CompoundProvider.kt#L19))

Returns a [PersistentCompound](../-persistent-compound/index.html).

Everything you write to this compound will be saved to disk, and can be accessed at any time later.

Even though this compound is persistent, accessing data from it and writing data to it is fast, as this happens in memory.