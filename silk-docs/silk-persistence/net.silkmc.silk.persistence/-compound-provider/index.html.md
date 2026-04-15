[silk-persistence](../../index.html)/[net.silkmc.silk.persistence](../index.html)/CompoundProvider

# CompoundProvider

interface [CompoundProvider](index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-persistence/src/main/kotlin/net/silkmc/silk/persistence/CompoundProvider.kt#L9))

This class provides a [PersistentCompound](../-persistent-compound/index.html). Providers are classes like net.minecraft.world.level.chunk.ChunkAccess, net.minecraft.world.entity.Entity and more.

#### See also

[CompoundProvider.compound](compound.html)

Members

## Properties

[compound](compound.html)

Link copied to clipboard

abstract val [compound](compound.html): [PersistentCompound](../-persistent-compound/index.html)

Returns a [PersistentCompound](../-persistent-compound/index.html).