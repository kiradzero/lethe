[silk-core](../../index.html)/[net.silkmc.silk.core.world.pos](../index.html)/Pos3Dimensional

# Pos3Dimensional

@Serializable

sealed interface [Pos3Dimensional](index.html)<[N](index.html) : [Number](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-number/index.html)> : [IPos](../-i-pos/index.html)<[N](index.html)> ([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/world/pos/BasicPositions.kt#L55))

#### Inheritors

[Pos3DimensionalConvertible](../-pos3-dimensional-convertible/index.html)

Members

## Properties

[x](../-i-pos/x.html)

Link copied to clipboard

abstract val [x](../-i-pos/x.html): [N](index.html)

Horizontal x-coordinate, equivalent of `x` in a Minecraft world.

[y](y.html)

Link copied to clipboard

abstract val [y](y.html): [N](index.html)

Vertical y-coordinate, equivalent of `y` in a Minecraft world. This coordinate represents the **height**.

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

[component3](component3.html)

Link copied to clipboard

open operator fun [component3](component3.html)(): [N](index.html)

[toBlockPos](to-block-pos.html)

Link copied to clipboard

open fun [toBlockPos](to-block-pos.html)(): BlockPos

[toMcBlockPos](to-mc-block-pos.html)

Link copied to clipboard

open fun [toMcBlockPos](to-mc-block-pos.html)(): BlockPos

[toMcVec3](to-mc-vec3.html)

Link copied to clipboard

open fun [toMcVec3](to-mc-vec3.html)(): Vec3

[toMcVec3i](to-mc-vec3i.html)

Link copied to clipboard

open fun [toMcVec3i](to-mc-vec3i.html)(): Vec3i

[toMcVector3d](to-mc-vector3d.html)

Link copied to clipboard

open fun [toMcVector3d](to-mc-vector3d.html)(): Vector3d

[toMcVector3f](to-mc-vector3f.html)

Link copied to clipboard

open fun [toMcVector3f](to-mc-vector3f.html)(): Vector3f

[toPair](../-i-pos/to-pair.html)

Link copied to clipboard

open fun [toPair](../-i-pos/to-pair.html)(): [Pair](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-pair/index.html)<[N](index.html), [N](index.html)>

Converts this position to a basic Kotlin [Pair](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-pair/index.html) of [x](../-i-pos/x.html) and [z](../-i-pos/z.html).

[toTriple](to-triple.html)

Link copied to clipboard

open fun [toTriple](to-triple.html)(): [Triple](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-triple/index.html)<[N](index.html), [N](index.html), [N](index.html)>

Converts this position to a Kotlin [Triple](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-triple/index.html) of [x](../../../silk-core/net.silkmc.silk.core.world.pos/-pos3-dimensional/x.html), [y](y.html) and [z](../../../silk-core/net.silkmc.silk.core.world.pos/-pos3-dimensional/z.html).