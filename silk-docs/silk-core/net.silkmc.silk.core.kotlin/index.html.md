[silk-core](../index.html)/net.silkmc.silk.core.kotlin

# Package-level declarations

Utilities related to the Kotlin language itself

TypesFunctionsProperties

## Types

[LimitedAccessWrapper](-limited-access-wrapper/index.html)

Link copied to clipboard

class [LimitedAccessWrapper](-limited-access-wrapper/index.html)<[T](-limited-access-wrapper/index.html)>(value: [T](-limited-access-wrapper/index.html))

Protects access to the given [value](../../silk-core/net.silkmc.silk.core.kotlin/-limited-access-wrapper/value.html) by wrapping it in this class and only exposing it via the [access](-limited-access-wrapper/access.html) function, which will only be executed in a context where the internal Mutex is locked.

[ReadWriteMutex](-read-write-mutex/index.html)

Link copied to clipboard

class [ReadWriteMutex](-read-write-mutex/index.html)

## Properties

[max](max.html)

Link copied to clipboard

val <[T](max.html) : [Comparable](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-comparable/index.html)<[T](max.html)>> [Pair](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-pair/index.html)<[T](max.html), [T](max.html)>.[max](max.html): [T](max.html)

[min](min.html)

Link copied to clipboard

val <[T](min.html) : [Comparable](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-comparable/index.html)<[T](min.html)>> [Pair](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-pair/index.html)<[T](min.html), [T](min.html)>.[min](min.html): [T](min.html)

[ticks](ticks.html)

Link copied to clipboard

val [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html).[ticks](ticks.html): [Duration](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.time/-duration/index.html)

Returns a [kotlin.time.Duration](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.time/-duration/index.html) for the time the given amount of ticks would take *in an ideal scenario*.

## Functions

[asKotlinRandom](as-kotlin-random.html)

Link copied to clipboard

fun RandomSource.[asKotlinRandom](as-kotlin-random.html)(): [Random](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.random/-random/index.html)

Returns a Kotlin [Random](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.random/-random/index.html) wrapping this RandomSource. This gives you access to the much more polished Kotlin random API.

[asMinecraftRandom](as-minecraft-random.html)

Link copied to clipboard

fun [Random](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.random/-random/index.html).[asMinecraftRandom](as-minecraft-random.html)(): RandomSource

Returns a Minecraft RandomSource wrapped this Kotlin [Random](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.random/-random/index.html).