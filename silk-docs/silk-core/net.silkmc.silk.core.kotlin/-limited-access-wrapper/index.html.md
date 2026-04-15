[silk-core](../../index.html)/[net.silkmc.silk.core.kotlin](../index.html)/LimitedAccessWrapper

# LimitedAccessWrapper

class [LimitedAccessWrapper](index.html)<[T](index.html)>(value: [T](index.html))([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/kotlin/LimitedAccessWrapper.kt#L16))

Protects access to the given [value](../../../silk-core/net.silkmc.silk.core.kotlin/-limited-access-wrapper/value.html) by wrapping it in this class and only exposing it via the [access](access.html) function, which will only be executed in a context where the internal Mutex is locked.

Members

## Constructors

[LimitedAccessWrapper](-limited-access-wrapper.html)

Link copied to clipboard

constructor(value: [T](index.html))

## Functions

[access](access.html)

Link copied to clipboard

inline suspend fun <[R](access.html)> [access](access.html)(crossinline block: suspend ([T](index.html)) -> [R](access.html)): [R](access.html)