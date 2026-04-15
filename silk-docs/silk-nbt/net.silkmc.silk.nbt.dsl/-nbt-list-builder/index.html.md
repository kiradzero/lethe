[silk-nbt](../../index.html)/[net.silkmc.silk.nbt.dsl](../index.html)/NbtListBuilder

# NbtListBuilder

class [NbtListBuilder](index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-nbt/src/main/kotlin/net/silkmc/silk/nbt/dsl/Dsl.kt#L125))

Builder class for an NBT list.

ListTag determines its type from the first element added, all following elements are required to have the same type, otherwise an [UnsupportedOperationException](https://docs.oracle.com/javase/8/docs/api/java/lang/UnsupportedOperationException.html) is thrown.

Members

## Constructors

[NbtListBuilder](-nbt-list-builder.html)

Link copied to clipboard

constructor()

## Functions

[add](add.html)

Link copied to clipboard

fun [add](add.html)(value: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html))

fun [add](add.html)(value: [Byte](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-byte/index.html))

fun [add](add.html)(value: [Char](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-char/index.html))

fun [add](add.html)(value: [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html))

fun [add](add.html)(value: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html))

fun [add](add.html)(value: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html))

fun [add](add.html)(value: [Long](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-long/index.html))

fun [add](add.html)(value: [Short](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-short/index.html))

fun [add](add.html)(value: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html))

fun [add](add.html)(value: Tag)

[build](build.html)

Link copied to clipboard

fun [build](build.html)(): ListTag

[byteArray](byte-array.html)

Link copied to clipboard

fun [byteArray](byte-array.html)(vararg value: [Byte](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-byte/index.html))

fun [byteArray](byte-array.html)(value: [Collection](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-collection/index.html)<[Byte](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-byte/index.html)>)

[compound](compound.html)

Link copied to clipboard

inline fun [compound](compound.html)(build: [NbtCompoundBuilder](../-nbt-compound-builder/index.html).() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html))

[intArray](int-array.html)

Link copied to clipboard

fun [intArray](int-array.html)(vararg value: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html))

fun [intArray](int-array.html)(value: [Collection](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-collection/index.html)<[Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)>)

[list](list.html)

Link copied to clipboard

inline fun [list](list.html)(build: [NbtListBuilder](index.html).() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html))

  

inline fun <[T](list.html)> [list](list.html)(value: [Iterable](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-iterable/index.html)<[T](list.html)>)

Adds an NBT list (*not* a primitive array) with all elements in `value`.

[longArray](long-array.html)

Link copied to clipboard

fun [longArray](long-array.html)(vararg value: [Long](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-long/index.html))

fun [longArray](long-array.html)(value: [Collection](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-collection/index.html)<[Long](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-long/index.html)>)