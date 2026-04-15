[silk-core](../../index.html)/[net.silkmc.silk.core.kotlin](../index.html)/ReadWriteMutex

# ReadWriteMutex

class [ReadWriteMutex](index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/kotlin/ReadWriteMutex.kt#L7))

Members

## Constructors

[ReadWriteMutex](-read-write-mutex.html)

Link copied to clipboard

constructor()

## Functions

[beginRead](begin-read.html)

Link copied to clipboard

suspend fun [beginRead](begin-read.html)()

[beginWrite](begin-write.html)

Link copied to clipboard

suspend fun [beginWrite](begin-write.html)()

[endRead](end-read.html)

Link copied to clipboard

suspend fun [endRead](end-read.html)()

[endWrite](end-write.html)

Link copied to clipboard

fun [endWrite](end-write.html)()

[read](read.html)

Link copied to clipboard

inline suspend fun <[T](read.html)> [read](read.html)(block: () -> [T](read.html)): [T](read.html)

[write](write.html)

Link copied to clipboard

inline suspend fun <[T](write.html)> [write](write.html)(block: () -> [T](write.html)): [T](write.html)