[silk-core](../../index.html)/[net.silkmc.silk.core.world.pos](../index.html)/Pos2Dimensional

# Pos2Dimensional

@Serializable

sealed interface [Pos2Dimensional](index.html)<[N](index.html) : [Number](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-number/index.html)> : [IPos](../-i-pos/index.html)<[N](index.html)> ([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/world/pos/BasicPositions.kt#L40))

#### Inheritors

[Pos2DimensionalConvertible](../-pos2-dimensional-convertible/index.html)

Members

## Properties

[x](../-i-pos/x.html)

Link copied to clipboard

abstract val [x](../-i-pos/x.html): [N](index.html)

Horizontal x-coordinate, equivalent of `x` in a Minecraft world.

[z](../-i-pos/z.html)

Link copied to clipboard

abstract val [z](../-i-pos/z.html): [N](index.html)

Horizontal z-coordinate, equivalent of `z` in a Minecraft world. In general maths this would be the y coordinate on a regular 2d plane.

## Functions

[component1](component1.html)

Link copied to clipboard

open operator fun [component1](component1.html)(): [N](index.html)

[component2](component2.html)

Link copied to clipboard

open operator fun [component2](component2.html)(): [N](index.html)

[toBlockPos](to-block-pos.html)

Link copied to clipboard

open fun [toBlockPos](to-block-pos.html)(y: [N](index.html)): BlockPos

[toMcVec2](to-mc-vec2.html)

Link copied to clipboard

open fun [toMcVec2](to-mc-vec2.html)(): Vec2

[toPair](../-i-pos/to-pair.html)

Link copied to clipboard

open fun [toPair](../-i-pos/to-pair.html)(): [Pair](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-pair/index.html)<[N](index.html), [N](index.html)>

Converts this position to a basic Kotlin [Pair](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-pair/index.html) of [x](../-i-pos/x.html) and [z](../-i-pos/z.html).