[silk-core](../index.html)/net.silkmc.silk.core.world.block

# Package-level declarations

Helper functions to get more information from blocks and block states

TypesProperties

## Types

[BlockInfo](-block-info/index.html)

Link copied to clipboard

data class [BlockInfo](-block-info/index.html)(val block: Block, val state: BlockState, val pos: BlockPos)

## Properties

[isCollidable](is-collidable.html)

Link copied to clipboard

val Block.[isCollidable](is-collidable.html): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

Returns true, if the block settings of this block say that this block has a collision box.