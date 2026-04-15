[silk-core](../../index.html)/[net.silkmc.silk.core.world.pos](../index.html)/Pos2DimensionalConvertible

# Pos2DimensionalConvertible

@Serializable

sealed interface [Pos2DimensionalConvertible](index.html)<[N](index.html) : [Number](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-number/index.html), [In3d](index.html) : [Pos3DimensionalConvertible](../-pos3-dimensional-convertible/index.html)<[N](index.html), [Self](index.html), [In3d](index.html)>, [Self](index.html) : [Pos2DimensionalConvertible](index.html)<[N](index.html), [In3d](index.html), [Self](index.html)>> : [Pos2Dimensional](../-pos2-dimensional/index.html)<[N](index.html)> ([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/world/pos/BasicPositions.kt#L88))

#### Inheritors

[Pos2i](../-pos2i/index.html)

[Pos2f](../-pos2f/index.html)

[Pos2d](../-pos2d/index.html)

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

[atY](at-y.html)

Link copied to clipboard

abstract fun [atY](at-y.html)(y: [N](index.html)): [In3d](index.html)

Keeps the [x](../../../silk-core/net.silkmc.silk.core.world.pos/-pos2-dimensional-convertible/x.html) and [z](../../../silk-core/net.silkmc.silk.core.world.pos/-pos2-dimensional-convertible/z.html) coordinate, but puts this position into 3-dimensional space ([Pos3Dimensional](../-pos3-dimensional/index.html)) at the given height [y](at-y.html).

[component1](../-pos2-dimensional/component1.html)

Link copied to clipboard

open operator fun [component1](../-pos2-dimensional/component1.html)(): [N](index.html)

[component2](../-pos2-dimensional/component2.html)

Link copied to clipboard

open operator fun [component2](../-pos2-dimensional/component2.html)(): [N](index.html)

[toBlockPos](../-pos2-dimensional/to-block-pos.html)

Link copied to clipboard

open fun [toBlockPos](../-pos2-dimensional/to-block-pos.html)(y: [N](index.html)): BlockPos

[toMcVec2](../-pos2-dimensional/to-mc-vec2.html)

Link copied to clipboard

open fun [toMcVec2](../-pos2-dimensional/to-mc-vec2.html)(): Vec2

[toPair](../-i-pos/to-pair.html)

Link copied to clipboard

open fun [toPair](../-i-pos/to-pair.html)(): [Pair](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-pair/index.html)<[N](index.html), [N](index.html)>

Converts this position to a basic Kotlin [Pair](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-pair/index.html) of [x](../-i-pos/x.html) and [z](../-i-pos/z.html).