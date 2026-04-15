[silk-persistence](../../index.html)/[net.silkmc.silk.persistence](../index.html)/EmptyPersistentCompound

# EmptyPersistentCompound

object [EmptyPersistentCompound](index.html) : [PersistentCompound](../-persistent-compound/index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-persistence/src/main/kotlin/net/silkmc/silk/persistence/PersistentCompound.kt#L145))

A [PersistentCompound](../-persistent-compound/index.html) which does nothing. Needed for empty holders such as net.minecraft.world.level.chunk.EmptyLevelChunk for example.

Members

## Properties

[isEmpty](../-persistent-compound/is-empty.html)

Link copied to clipboard

val [isEmpty](../-persistent-compound/is-empty.html): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

Returns whether this compound contains no data.

## Functions

[clear](../-persistent-compound/clear.html)

Link copied to clipboard

fun [clear](../-persistent-compound/clear.html)()

Clears all persistent data from this compound.

[get](../-persistent-compound/get.html)

Link copied to clipboard

inline operator fun <[T](../-persistent-compound/get.html) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)> [get](../-persistent-compound/get.html)(key: [CompoundKey](../-compound-key/index.html)<[T](../-persistent-compound/get.html)>): [T](../-persistent-compound/get.html)?

Tries to get the value for the given [key](../-persistent-compound/get.html) and convert it to the given type [T](../-persistent-compound/get.html).

[getAndRemove](../-persistent-compound/get-and-remove.html)

Link copied to clipboard

inline fun <[T](../-persistent-compound/get-and-remove.html) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)> [getAndRemove](../-persistent-compound/get-and-remove.html)(key: [CompoundKey](../-compound-key/index.html)<[T](../-persistent-compound/get-and-remove.html)>): [T](../-persistent-compound/get-and-remove.html)?

Removes the current value associated with the given [key](../-persistent-compound/get-and-remove.html). Additionally, this function returns the value that was removed, **if** one was removed. Otherwise, the return value will be null.

[getOrPut](../-persistent-compound/get-or-put.html)

Link copied to clipboard

inline fun <[T](../-persistent-compound/get-or-put.html) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)> [getOrPut](../-persistent-compound/get-or-put.html)(key: [CompoundKey](../-compound-key/index.html)<[T](../-persistent-compound/get-or-put.html)>, defaultValue: () -> [T](../-persistent-compound/get-or-put.html)): [T](../-persistent-compound/get-or-put.html)

Executes the [get](../-persistent-compound/get.html) function. If the result of the [get](../-persistent-compound/get.html) function is null the [defaultValue](../-persistent-compound/get-or-put.html) will be evaluated and put into the compound.

[minusAssign](../-persistent-compound/minus-assign.html)

Link copied to clipboard

inline operator fun <[T](../-persistent-compound/minus-assign.html) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)> [minusAssign](../-persistent-compound/minus-assign.html)(key: [CompoundKey](../-compound-key/index.html)<[T](../-persistent-compound/minus-assign.html)>)

Removes the current value associated with the given [key](../-persistent-compound/minus-assign.html).

[remove](../-persistent-compound/remove.html)

Link copied to clipboard

fun [remove](../-persistent-compound/remove.html)(key: [CompoundKey](../-compound-key/index.html)<\*>)

Removes the current value associated with the given [key](../-persistent-compound/remove.html).

[set](../-persistent-compound/set.html)

Link copied to clipboard

operator fun <[T](../-persistent-compound/set.html) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)> [set](../-persistent-compound/set.html)(key: [CompoundKey](../-compound-key/index.html)<[T](../-persistent-compound/set.html)>, value: [T](../-persistent-compound/set.html))

Puts the given value into the persistent storage.