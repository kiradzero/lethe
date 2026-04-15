[silk-core](../../index.html)/[net.silkmc.silk.core.world.pos](../index.html)/IPos

# IPos

@Serializable

sealed interface [IPos](index.html)<[N](index.html) : [Number](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-number/index.html)>([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/world/pos/BasicPositions.kt#L18))

Base interface for position class implementations.

#### Inheritors

[Pos2Dimensional](../-pos2-dimensional/index.html)

[Pos3Dimensional](../-pos3-dimensional/index.html)

Members

## Properties

[x](x.html)

Link copied to clipboard

abstract val [x](x.html): [N](index.html)

Horizontal x-coordinate, equivalent of `x` in a Minecraft world.

[z](z.html)

Link copied to clipboard

abstract val [z](z.html): [N](index.html)

Horizontal z-coordinate, equivalent of `z` in a Minecraft world. In general maths this would be the y coordinate on a regular 2d plane.

## Functions

[toPair](to-pair.html)

Link copied to clipboard

open fun [toPair](to-pair.html)(): [Pair](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-pair/index.html)<[N](index.html), [N](index.html)>

Converts this position to a basic Kotlin [Pair](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-pair/index.html) of [x](x.html) and [z](z.html).