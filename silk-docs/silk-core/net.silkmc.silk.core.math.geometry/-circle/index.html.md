[silk-core](../../index.html)/[net.silkmc.silk.core.math.geometry](../index.html)/Circle

# Circle

object [Circle](index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/math/geometry/Circle.kt#L12))

Contains the core circle generator functions.

Members

## Functions

[circlePositionSet](circle-position-set.html)

Link copied to clipboard

fun [circlePositionSet](circle-position-set.html)(radius: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): <Error class: unknown class>

Builds a set using [produceCirclePositions](produce-circle-positions.html).

[filledCirclePositionSet](filled-circle-position-set.html)

Link copied to clipboard

fun [filledCirclePositionSet](filled-circle-position-set.html)(radius: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): <Error class: unknown class>

Builds a set using [produceFilledCirclePositions](produce-filled-circle-positions.html).

[produceCirclePositions](produce-circle-positions.html)

Link copied to clipboard

inline fun [produceCirclePositions](produce-circle-positions.html)(radius: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), crossinline consumer: ([Pos2i](../../net.silkmc.silk.core.world.pos/-pos2i/index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html))

Produces positions for a hollow circle around x=0, z=0.

[produceFilledCirclePositions](produce-filled-circle-positions.html)

Link copied to clipboard

inline fun [produceFilledCirclePositions](produce-filled-circle-positions.html)(radius: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), consumer: ([Pos2i](../../net.silkmc.silk.core.world.pos/-pos2i/index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html))

Produces positions for a filled circle around x=0, z=0.