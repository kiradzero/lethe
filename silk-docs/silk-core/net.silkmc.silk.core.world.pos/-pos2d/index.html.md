[silk-core](../../index.html)/[net.silkmc.silk.core.world.pos](../index.html)/Pos2d

# Pos2d

@Serializable

@SerialName(value = "pos2d")

data class [Pos2d](index.html)(val x: [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html), val z: [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html)) : [Pos2DimensionalConvertible](../-pos2-dimensional-convertible/index.html)<[Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html), [Pos3d](../-pos3d/index.html), [Pos2d](index.html)> ([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/world/pos/BasicPositions.kt#L142))

A simple class representing **a pair of x and z** (being 2-dimensional **double** coordinates). As y would be the height in Minecraft, this two-dimensional class does not contain a y value.

Members

## Constructors

[Pos2d](-pos2d.html)

Link copied to clipboard

constructor(x: [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html), z: [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html))

## Properties

[x](x.html)

Link copied to clipboard

open override val [x](x.html): [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html)

Horizontal x-coordinate, equivalent of `x` in a Minecraft world.

[z](z.html)

Link copied to clipboard

open override val [z](z.html): [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html)

Horizontal z-coordinate, equivalent of `z` in a Minecraft world. In general maths this would be the y coordinate on a regular 2d plane.

## Functions

[atY](at-y.html)

Link copied to clipboard

open override fun [atY](at-y.html)(y: [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html)): [Pos3d](../-pos3d/index.html)

Keeps the [x](x.html) and [z](z.html) coordinate, but puts this position into 3-dimensional space ([Pos3Dimensional](../-pos3-dimensional/index.html)) at the given height [y](at-y.html).

[toBlockPos](index.html#-961932540%2FFunctions%2F1209998627)

Link copied to clipboard

open fun [toBlockPos](index.html#-961932540%2FFunctions%2F1209998627)(y: [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html)): BlockPos

[toMcVec2](../-pos2-dimensional/to-mc-vec2.html)

Link copied to clipboard

open fun [toMcVec2](../-pos2-dimensional/to-mc-vec2.html)(): Vec2

[toPair](../-i-pos/to-pair.html)

Link copied to clipboard

open fun [toPair](../-i-pos/to-pair.html)(): [Pair](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-pair/index.html)<[Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html), [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html)>

Converts this position to a basic Kotlin [Pair](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-pair/index.html) of [x](../-i-pos/x.html) and [z](../-i-pos/z.html).