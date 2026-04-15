[silk-core](../../index.html)/[net.silkmc.silk.core.world.pos](../index.html)/Pos3d

# Pos3d

@Serializable

@SerialName(value = "pos3d")

data class [Pos3d](index.html)(val x: [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html), val y: [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html), val z: [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html)) : [Pos3DimensionalConvertible](../-pos3-dimensional-convertible/index.html)<[Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html), [Pos2d](../-pos2d/index.html), [Pos3d](index.html)> ([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/world/pos/BasicPositions.kt#L174))

A class representing **a triple of x, y and z** (being 3-dimensional **double** coordinates), where y is the height in Minecraft.

Members

## Constructors

[Pos3d](-pos3d.html)

Link copied to clipboard

constructor(x: [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html), y: [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html), z: [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html))

## Properties

[x](x.html)

Link copied to clipboard

open override val [x](x.html): [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html)

Horizontal x-coordinate, equivalent of `x` in a Minecraft world.

[y](y.html)

Link copied to clipboard

open override val [y](y.html): [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html)

Vertical y-coordinate, equivalent of `y` in a Minecraft world. This coordinate represents the **height**.

[z](z.html)

Link copied to clipboard

open override val [z](z.html): [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html)

Horizontal z-coordinate, equivalent of `z` in a Minecraft world. In general maths this would be the y coordinate on a regular 2d plane.

## Functions

[atY](at-y.html)

Link copied to clipboard

open override fun [atY](at-y.html)(y: [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html)): [Pos3d](index.html)

Takes the [x](x.html) and [z](z.html) coordinate and adds them together with the given new [y](at-y.html).

[toBlockPos](../-pos3-dimensional/to-block-pos.html)

Link copied to clipboard

open fun [toBlockPos](../-pos3-dimensional/to-block-pos.html)(): BlockPos

[toMcBlockPos](../-pos3-dimensional/to-mc-block-pos.html)

Link copied to clipboard

open fun [toMcBlockPos](../-pos3-dimensional/to-mc-block-pos.html)(): BlockPos

[toMcVec3](../-pos3-dimensional/to-mc-vec3.html)

Link copied to clipboard

open fun [toMcVec3](../-pos3-dimensional/to-mc-vec3.html)(): Vec3

[toMcVec3i](../-pos3-dimensional/to-mc-vec3i.html)

Link copied to clipboard

open fun [toMcVec3i](../-pos3-dimensional/to-mc-vec3i.html)(): Vec3i

[toMcVector3d](../-pos3-dimensional/to-mc-vector3d.html)

Link copied to clipboard

open fun [toMcVector3d](../-pos3-dimensional/to-mc-vector3d.html)(): Vector3d

[toMcVector3f](../-pos3-dimensional/to-mc-vector3f.html)

Link copied to clipboard

open fun [toMcVector3f](../-pos3-dimensional/to-mc-vector3f.html)(): Vector3f

[toPair](../-i-pos/to-pair.html)

Link copied to clipboard

open fun [toPair](../-i-pos/to-pair.html)(): [Pair](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-pair/index.html)<[Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html), [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html)>

Converts this position to a basic Kotlin [Pair](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-pair/index.html) of [x](../-i-pos/x.html) and [z](../-i-pos/z.html).

[toTriple](../-pos3-dimensional/to-triple.html)

Link copied to clipboard

open fun [toTriple](../-pos3-dimensional/to-triple.html)(): [Triple](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-triple/index.html)<[Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html), [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html), [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html)>

Converts this position to a Kotlin [Triple](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-triple/index.html) of [x](../../../silk-core/net.silkmc.silk.core.world.pos/-pos3-dimensional/x.html), [y](../-pos3-dimensional/y.html) and [z](../../../silk-core/net.silkmc.silk.core.world.pos/-pos3-dimensional/z.html).

[withoutHeight](without-height.html)

Link copied to clipboard

open override fun [withoutHeight](without-height.html)(): [Pos2d](../-pos2d/index.html)

Removes the [y](y.html) coordinate and returns a new instance of [Pos2Dimensional](../-pos2-dimensional/index.html).