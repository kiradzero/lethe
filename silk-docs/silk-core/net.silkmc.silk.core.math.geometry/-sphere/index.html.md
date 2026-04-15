[silk-core](../../index.html)/[net.silkmc.silk.core.math.geometry](../index.html)/Sphere

# Sphere

object [Sphere](index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/math/geometry/Sphere.kt#L12))

Contains the core sphere generator functions.

Members

## Functions

[filledSpherePositionSet](filled-sphere-position-set.html)

Link copied to clipboard

fun [filledSpherePositionSet](filled-sphere-position-set.html)(radius: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): <Error class: unknown class>

Builds a set using [produceFilledSpherePositions](produce-filled-sphere-positions.html).

[produceFilledSpherePositions](produce-filled-sphere-positions.html)

Link copied to clipboard

inline fun [produceFilledSpherePositions](produce-filled-sphere-positions.html)(radius: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), consumer: ([Pos3i](../../net.silkmc.silk.core.world.pos/-pos3i/index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html))

Produces positions for a filled sphere around x=0, y=0, z=0.