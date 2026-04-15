[silk-core](../../index.html)/[net.silkmc.silk.core.world.pos](../index.html)/Pos3DimensionalConvertible

# Pos3DimensionalConvertible

@Serializable

sealed interface [Pos3DimensionalConvertible](index.html)<[N](index.html) : [Number](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-number/index.html), [In2d](index.html) : [Pos2DimensionalConvertible](../-pos2-dimensional-convertible/index.html)<[N](index.html), [Self](index.html), [In2d](index.html)>, [Self](index.html) : [Pos3DimensionalConvertible](index.html)<[N](index.html), [In2d](index.html), [Self](index.html)>> : [Pos3Dimensional](../-pos3-dimensional/index.html)<[N](index.html)> ([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/world/pos/BasicPositions.kt#L100))

#### Inheritors

[Pos3i](../-pos3i/index.html)

[Pos3f](../-pos3f/index.html)

[Pos3d](../-pos3d/index.html)

Members

## Properties

[x](../-i-pos/x.html)

Link copied to clipboard

abstract val [x](../-i-pos/x.html): [N](index.html)

Horizontal x-coordinate, equivalent of `x` in a Minecraft world.

[y](../-pos3-dimensional/y.html)

Link copied to clipboard

abstract val [y](../-pos3-dimensional/y.html): [N](index.html)

Vertical y-coordinate, equivalent of `y` in a Minecraft world. This coordinate represents the **height**.

[z](../-i-pos/z.html)

Link copied to clipboard

abstract val [z](../-i-pos/z.html): [N](index.html)

Horizontal z-coordinate, equivalent of `z` in a Minecraft world. In general maths this would be the y coordinate on a regular 2d plane.

## Functions

[atY](at-y.html)

Link copied to clipboard

abstract fun [atY](at-y.html)(y: [N](index.html)): [Self](index.html)

Takes the [x](../../../silk-core/net.silkmc.silk.core.world.pos/-pos3-dimensional-convertible/x.html) and [z](../../../silk-core/net.silkmc.silk.core.world.pos/-pos3-dimensional-convertible/z.html) coordinate and adds them together with the given new [y](at-y.html).

[component1](../-pos3-dimensional/component1.html)

Link copied to clipboard

open operator fun [component1](../-pos3-dimensional/component1.html)(): [N](index.html)

[component2](../-pos3-dimensional/component2.html)

Link copied to clipboard

open operator fun [component2](../-pos3-dimensional/component2.html)(): [N](index.html)

[component3](../-pos3-dimensional/component3.html)

Link copied to clipboard

open operator fun [component3](../-pos3-dimensional/component3.html)(): [N](index.html)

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

open fun [toPair](../-i-pos/to-pair.html)(): [Pair](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-pair/index.html)<[N](index.html), [N](index.html)>

Converts this position to a basic Kotlin [Pair](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-pair/index.html) of [x](../-i-pos/x.html) and [z](../-i-pos/z.html).

[toTriple](../-pos3-dimensional/to-triple.html)

Link copied to clipboard

open fun [toTriple](../-pos3-dimensional/to-triple.html)(): [Triple](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-triple/index.html)<[N](index.html), [N](index.html), [N](index.html)>

Converts this position to a Kotlin [Triple](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-triple/index.html) of [x](../../../silk-core/net.silkmc.silk.core.world.pos/-pos3-dimensional/x.html), [y](../-pos3-dimensional/y.html) and [z](../../../silk-core/net.silkmc.silk.core.world.pos/-pos3-dimensional/z.html).

[withoutHeight](without-height.html)

Link copied to clipboard

abstract fun [withoutHeight](without-height.html)(): [In2d](index.html)

Removes the [y](../../../silk-core/net.silkmc.silk.core.world.pos/-pos3-dimensional-convertible/y.html) coordinate and returns a new instance of [Pos2Dimensional](../-pos2-dimensional/index.html).