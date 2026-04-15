[silk-persistence](../../index.html)/[net.silkmc.silk.persistence](../index.html)/PersistentCompound

# PersistentCompound

abstract class [PersistentCompound](index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-persistence/src/main/kotlin/net/silkmc/silk/persistence/PersistentCompound.kt#L9))

Holds data which can be accessed fast because it is stored in memory. Additionally, the data will be stored persistently to the disk, if the game decides to do so.

#### Inheritors

[EmptyPersistentCompound](../-empty-persistent-compound/index.html)

Members

## Constructors

[PersistentCompound](-persistent-compound.html)

Link copied to clipboard

constructor()

## Properties

[isEmpty](is-empty.html)

Link copied to clipboard

val [isEmpty](is-empty.html): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

Returns whether this compound contains no data.

## Functions

[clear](clear.html)

Link copied to clipboard

fun [clear](clear.html)()

Clears all persistent data from this compound.

[get](get.html)

Link copied to clipboard

inline operator fun <[T](get.html) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)> [get](get.html)(key: [CompoundKey](../-compound-key/index.html)<[T](get.html)>): [T](get.html)?

Tries to get the value for the given [key](get.html) and convert it to the given type [T](get.html).

[getAndRemove](get-and-remove.html)

Link copied to clipboard

inline fun <[T](get-and-remove.html) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)> [getAndRemove](get-and-remove.html)(key: [CompoundKey](../-compound-key/index.html)<[T](get-and-remove.html)>): [T](get-and-remove.html)?

Removes the current value associated with the given [key](get-and-remove.html). Additionally, this function returns the value that was removed, **if** one was removed. Otherwise, the return value will be null.

[getOrPut](get-or-put.html)

Link copied to clipboard

inline fun <[T](get-or-put.html) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)> [getOrPut](get-or-put.html)(key: [CompoundKey](../-compound-key/index.html)<[T](get-or-put.html)>, defaultValue: () -> [T](get-or-put.html)): [T](get-or-put.html)

Executes the [get](get.html) function. If the result of the [get](get.html) function is null the [defaultValue](get-or-put.html) will be evaluated and put into the compound.

[minusAssign](minus-assign.html)

Link copied to clipboard

inline operator fun <[T](minus-assign.html) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)> [minusAssign](minus-assign.html)(key: [CompoundKey](../-compound-key/index.html)<[T](minus-assign.html)>)

Removes the current value associated with the given [key](minus-assign.html).

[remove](remove.html)

Link copied to clipboard

fun [remove](remove.html)(key: [CompoundKey](../-compound-key/index.html)<\*>)

Removes the current value associated with the given [key](remove.html).

[set](set.html)

Link copied to clipboard

operator fun <[T](set.html) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)> [set](set.html)(key: [CompoundKey](../-compound-key/index.html)<[T](set.html)>, value: [T](set.html))

Puts the given value into the persistent storage.