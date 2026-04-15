[silk-nbt](../../index.html)/[net.silkmc.silk.nbt.serialization](../index.html)/UnknownKeyException

# UnknownKeyException

class [UnknownKeyException](index.html)(val key: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)) : SerializationException([source](https://github.com/SilkMC/silk/tree/main/silk-nbt/src/main/kotlin/net/silkmc/silk/nbt/serialization/NbtSerialization.kt#L70))

Thrown if [NbtConfig.ignoreUnknownKeys](../-nbt-config/ignore-unknown-keys.html) is set to false and an unknown key is present during deserialization.

Members

## Constructors

[UnknownKeyException](-unknown-key-exception.html)

Link copied to clipboard

constructor(key: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html))

## Properties

[cause](index.html#-654012527%2FProperties%2F-958903616)

Link copied to clipboard

open val [cause](index.html#-654012527%2FProperties%2F-958903616): [Throwable](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-throwable/index.html)?

[key](key.html)

Link copied to clipboard

val [key](key.html): [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)

[message](index.html#1824300659%2FProperties%2F-958903616)

Link copied to clipboard

open val [message](index.html#1824300659%2FProperties%2F-958903616): [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)?

## Functions

[addSuppressed](index.html#282858770%2FFunctions%2F-958903616)

Link copied to clipboard

fun [addSuppressed](index.html#282858770%2FFunctions%2F-958903616)(p0: [Throwable](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-throwable/index.html))

[fillInStackTrace](index.html#-1102069925%2FFunctions%2F-958903616)

Link copied to clipboard

open fun [fillInStackTrace](index.html#-1102069925%2FFunctions%2F-958903616)(): [Throwable](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-throwable/index.html)

[getLocalizedMessage](index.html#1043865560%2FFunctions%2F-958903616)

Link copied to clipboard

open fun [getLocalizedMessage](index.html#1043865560%2FFunctions%2F-958903616)(): [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)

[getStackTrace](index.html#2050903719%2FFunctions%2F-958903616)

Link copied to clipboard

open fun [getStackTrace](index.html#2050903719%2FFunctions%2F-958903616)(): [Array](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-array/index.html)<[StackTraceElement](https://docs.oracle.com/javase/8/docs/api/java/lang/StackTraceElement.html)>

[getSuppressed](index.html#672492560%2FFunctions%2F-958903616)

Link copied to clipboard

fun [getSuppressed](index.html#672492560%2FFunctions%2F-958903616)(): [Array](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-array/index.html)<[Throwable](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-throwable/index.html)>

[initCause](index.html#-418225042%2FFunctions%2F-958903616)

Link copied to clipboard

open fun [initCause](index.html#-418225042%2FFunctions%2F-958903616)(p0: [Throwable](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-throwable/index.html)): [Throwable](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-throwable/index.html)

[printStackTrace](index.html#-1769529168%2FFunctions%2F-958903616)

Link copied to clipboard

open fun [printStackTrace](index.html#-1769529168%2FFunctions%2F-958903616)()

open fun [printStackTrace](index.html#1841853697%2FFunctions%2F-958903616)(p0: [PrintStream](https://docs.oracle.com/javase/8/docs/api/java/io/PrintStream.html))

open fun [printStackTrace](index.html#1175535278%2FFunctions%2F-958903616)(p0: [PrintWriter](https://docs.oracle.com/javase/8/docs/api/java/io/PrintWriter.html))

[setStackTrace](index.html#2135801318%2FFunctions%2F-958903616)

Link copied to clipboard

open fun [setStackTrace](index.html#2135801318%2FFunctions%2F-958903616)(p0: [Array](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-array/index.html)<[StackTraceElement](https://docs.oracle.com/javase/8/docs/api/java/lang/StackTraceElement.html)>)