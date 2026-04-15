[silk-core](../index.html)/net.silkmc.silk.core.world.pos

# Package-level declarations

Contains position classes which are more simple or special and therefore fitting for specific use cases

Types

## Types

[FabrikPosition](-fabrik-position/index.html)

Link copied to clipboard

typealias [FabrikPosition](-fabrik-position/index.html) = [SilkPosition](-silk-position/index.html)

[IPos](-i-pos/index.html)

Link copied to clipboard

@Serializable

sealed interface [IPos](-i-pos/index.html)<[N](-i-pos/index.html) : [Number](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-number/index.html)>

Base interface for position class implementations.

[Pos2d](-pos2d/index.html)

Link copied to clipboard

@Serializable

@SerialName(value = "pos2d")

data class [Pos2d](-pos2d/index.html)(val x: [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html), val z: [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html)) : [Pos2DimensionalConvertible](-pos2-dimensional-convertible/index.html)<[Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html), [Pos3d](-pos3d/index.html), [Pos2d](-pos2d/index.html)>

A simple class representing **a pair of x and z** (being 2-dimensional **double** coordinates). As y would be the height in Minecraft, this two-dimensional class does not contain a y value.

[Pos2Dimensional](-pos2-dimensional/index.html)

Link copied to clipboard

@Serializable

sealed interface [Pos2Dimensional](-pos2-dimensional/index.html)<[N](-pos2-dimensional/index.html) : [Number](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-number/index.html)> : [IPos](-i-pos/index.html)<[N](-pos2-dimensional/index.html)>

[Pos2DimensionalConvertible](-pos2-dimensional-convertible/index.html)

Link copied to clipboard

@Serializable

sealed interface [Pos2DimensionalConvertible](-pos2-dimensional-convertible/index.html)<[N](-pos2-dimensional-convertible/index.html) : [Number](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-number/index.html), [In3d](-pos2-dimensional-convertible/index.html) : [Pos3DimensionalConvertible](-pos3-dimensional-convertible/index.html)<[N](-pos2-dimensional-convertible/index.html), [Self](-pos2-dimensional-convertible/index.html), [In3d](-pos2-dimensional-convertible/index.html)>, [Self](-pos2-dimensional-convertible/index.html) : [Pos2DimensionalConvertible](-pos2-dimensional-convertible/index.html)<[N](-pos2-dimensional-convertible/index.html), [In3d](-pos2-dimensional-convertible/index.html), [Self](-pos2-dimensional-convertible/index.html)>> : [Pos2Dimensional](-pos2-dimensional/index.html)<[N](-pos2-dimensional-convertible/index.html)>

[Pos2f](-pos2f/index.html)

Link copied to clipboard

@Serializable

@SerialName(value = "pos2f")

data class [Pos2f](-pos2f/index.html)(val x: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html), val z: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html)) : [Pos2DimensionalConvertible](-pos2-dimensional-convertible/index.html)<[Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html), [Pos3f](-pos3f/index.html), [Pos2f](-pos2f/index.html)>

A simple class representing **a pair of x and z** (being 2-dimensional **floating point** coordinates). As y would be the height in Minecraft, this two-dimensional class does not contain a y value.

[Pos2i](-pos2i/index.html)

Link copied to clipboard

@Serializable

@SerialName(value = "pos2i")

data class [Pos2i](-pos2i/index.html)(val x: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), val z: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)) : [Pos2DimensionalConvertible](-pos2-dimensional-convertible/index.html)<[Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), [Pos3i](-pos3i/index.html), [Pos2i](-pos2i/index.html)>

A simple class representing **a pair of x and z** (being 2-dimensional **integer** coordinates). As y would be the height in Minecraft, this two-dimensional class does not contain a y value.

[Pos3d](-pos3d/index.html)

Link copied to clipboard

@Serializable

@SerialName(value = "pos3d")

data class [Pos3d](-pos3d/index.html)(val x: [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html), val y: [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html), val z: [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html)) : [Pos3DimensionalConvertible](-pos3-dimensional-convertible/index.html)<[Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html), [Pos2d](-pos2d/index.html), [Pos3d](-pos3d/index.html)>

A class representing **a triple of x, y and z** (being 3-dimensional **double** coordinates), where y is the height in Minecraft.

[Pos3Dimensional](-pos3-dimensional/index.html)

Link copied to clipboard

@Serializable

sealed interface [Pos3Dimensional](-pos3-dimensional/index.html)<[N](-pos3-dimensional/index.html) : [Number](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-number/index.html)> : [IPos](-i-pos/index.html)<[N](-pos3-dimensional/index.html)>

[Pos3DimensionalConvertible](-pos3-dimensional-convertible/index.html)

Link copied to clipboard

@Serializable

sealed interface [Pos3DimensionalConvertible](-pos3-dimensional-convertible/index.html)<[N](-pos3-dimensional-convertible/index.html) : [Number](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-number/index.html), [In2d](-pos3-dimensional-convertible/index.html) : [Pos2DimensionalConvertible](-pos2-dimensional-convertible/index.html)<[N](-pos3-dimensional-convertible/index.html), [Self](-pos3-dimensional-convertible/index.html), [In2d](-pos3-dimensional-convertible/index.html)>, [Self](-pos3-dimensional-convertible/index.html) : [Pos3DimensionalConvertible](-pos3-dimensional-convertible/index.html)<[N](-pos3-dimensional-convertible/index.html), [In2d](-pos3-dimensional-convertible/index.html), [Self](-pos3-dimensional-convertible/index.html)>> : [Pos3Dimensional](-pos3-dimensional/index.html)<[N](-pos3-dimensional-convertible/index.html)>

[Pos3f](-pos3f/index.html)

Link copied to clipboard

@Serializable

@SerialName(value = "pos3f")

data class [Pos3f](-pos3f/index.html)(val x: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html), val y: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html), val z: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html)) : [Pos3DimensionalConvertible](-pos3-dimensional-convertible/index.html)<[Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html), [Pos2f](-pos2f/index.html), [Pos3f](-pos3f/index.html)>

A class representing **a triple of x, y and z** (being 3-dimensional **floating point** coordinates), where y is the height in Minecraft.

[Pos3i](-pos3i/index.html)

Link copied to clipboard

@Serializable

@SerialName(value = "pos3i")

data class [Pos3i](-pos3i/index.html)(val x: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), val y: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), val z: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)) : [Pos3DimensionalConvertible](-pos3-dimensional-convertible/index.html)<[Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), [Pos2i](-pos2i/index.html), [Pos3i](-pos3i/index.html)>

A class representing **a triple of x, y and z** (being 3-dimensional **integer** coordinates), where y is the height in Minecraft.

[PosInChunk](-pos-in-chunk/index.html)

Link copied to clipboard

data class [PosInChunk](-pos-in-chunk/index.html)(val x: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), val y: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), val z: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html))

[SilkPosition](-silk-position/index.html)

Link copied to clipboard

@Serializable

data class [SilkPosition](-silk-position/index.html)(val x: [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html) = 0.0, val y: [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html) = 0.0, val z: [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html) = 0.0, val worldIdentifier: Identifier? = null, val pitch: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html) = 0.0f, val yaw: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html) = 0.0f)

A class which can be initialized with all kinds of positions and has the ability to convert them to nearly every other kind of position.