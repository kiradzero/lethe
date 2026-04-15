[silk-core](../../index.html)/[net.silkmc.silk.core.world.pos](../index.html)/Pos2f

# Pos2f

@Serializable

@SerialName(value = "pos2f")

data class [Pos2f](index.html)(val x: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html), val z: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html)) : [Pos2DimensionalConvertible](../-pos2-dimensional-convertible/index.html)<[Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html), [Pos3f](../-pos3f/index.html), [Pos2f](index.html)> ([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/world/pos/BasicPositions.kt#L132))

A simple class representing **a pair of x and z** (being 2-dimensional **floating point** coordinates). As y would be the height in Minecraft, this two-dimensional class does not contain a y value.

Members

## Constructors

[Pos2f](-pos2f.html)

Link copied to clipboard

constructor(x: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html), z: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html))

## Properties

[x](x.html)

Link copied to clipboard

open override val [x](x.html): [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html)

Horizontal x-coordinate, equivalent of `x` in a Minecraft world.

[z](z.html)

Link copied to clipboard

open override val [z](z.html): [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html)

Horizontal z-coordinate, equivalent of `z` in a Minecraft world. In general maths this would be the y coordinate on a regular 2d plane.

## Functions

[atY](at-y.html)

Link copied to clipboard

open override fun [atY](at-y.html)(y: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html)): [Pos3f](../-pos3f/index.html)

Keeps the [x](x.html) and [z](z.html) coordinate, but puts this position into 3-dimensional space ([Pos3Dimensional](../-pos3-dimensional/index.html)) at the given height [y](at-y.html).

[toBlockPos](index.html#-1882927151%2FFunctions%2F1209998627)

Link copied to clipboard

open fun [toBlockPos](index.html#-1882927151%2FFunctions%2F1209998627)(y: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html)): BlockPos

[toMcVec2](../-pos2-dimensional/to-mc-vec2.html)

Link copied to clipboard

open fun [toMcVec2](../-pos2-dimensional/to-mc-vec2.html)(): Vec2

[toPair](../-i-pos/to-pair.html)

Link copied to clipboard

open fun [toPair](../-i-pos/to-pair.html)(): [Pair](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-pair/index.html)<[Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html), [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html)>

Converts this position to a basic Kotlin [Pair](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-pair/index.html) of [x](../-i-pos/x.html) and [z](../-i-pos/z.html).