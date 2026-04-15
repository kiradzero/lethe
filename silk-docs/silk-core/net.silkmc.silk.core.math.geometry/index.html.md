[silk-core](../index.html)/net.silkmc.silk.core.math.geometry

# Package-level declarations

Generators for circles, spheres and more

TypesFunctions

## Types

[Circle](-circle/index.html)

Link copied to clipboard

object [Circle](-circle/index.html)

Contains the core circle generator functions.

[Sphere](-sphere/index.html)

Link copied to clipboard

object [Sphere](-sphere/index.html)

Contains the core sphere generator functions.

## Functions

[circlePositionSet](circle-position-set.html)

Link copied to clipboard

fun Vec3i.[circlePositionSet](circle-position-set.html)(radius: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): <Error class: unknown class>

Builds a set using [produceCirclePositions](produce-circle-positions.html).

[filledCirclePositionSet](filled-circle-position-set.html)

Link copied to clipboard

fun Vec3i.[filledCirclePositionSet](filled-circle-position-set.html)(radius: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): <Error class: unknown class>

Builds a set using [produceFilledCirclePositions](produce-filled-circle-positions.html).

[filledSpherePositionSet](filled-sphere-position-set.html)

Link copied to clipboard

fun Vec3i.[filledSpherePositionSet](filled-sphere-position-set.html)(radius: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): <Error class: unknown class>

Builds a set using [produceFilledSpherePositions](produce-filled-sphere-positions.html).

[produceCirclePositions](produce-circle-positions.html)

Link copied to clipboard

inline fun Vec3i.[produceCirclePositions](produce-circle-positions.html)(radius: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), crossinline consumer: (BlockPos) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html))

Produces positions for a hollow circle around this position.

[produceFilledCirclePositions](produce-filled-circle-positions.html)

Link copied to clipboard

inline fun Vec3i.[produceFilledCirclePositions](produce-filled-circle-positions.html)(radius: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), crossinline consumer: (BlockPos) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html))

Produces positions for a filled circle around this position.

[produceFilledSpherePositions](produce-filled-sphere-positions.html)

Link copied to clipboard

inline fun Vec3i.[produceFilledSpherePositions](produce-filled-sphere-positions.html)(radius: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), crossinline consumer: (BlockPos) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html))

Produces positions for a filled sphere around this position.