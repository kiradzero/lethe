[silk-core](../index.html)/[net.silkmc.silk.core.entity](index.html)/touchedBlock

# touchedBlock

val Entity.[touchedBlock](touched-block.html): [BlockInfo](../net.silkmc.silk.core.world.block/-block-info/index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/entity/StateExtensions.kt#L63))

Returns an instance of [BlockInfo](../net.silkmc.silk.core.world.block/-block-info/index.html) of the block the entity is currently standing on or swimming in, else it will be the [BlockInfo](../net.silkmc.silk.core.world.block/-block-info/index.html) of air - use [touchedBlockNoAir](touched-block-no-air.html) if you don't need any info about air.