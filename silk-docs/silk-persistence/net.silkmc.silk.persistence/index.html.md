[silk-persistence](../index.html)/net.silkmc.silk.persistence

# Package-level declarations

Contains compound key creation and access to persistent compounds

TypesFunctionsProperties

## Types

[CompoundKey](-compound-key/index.html)

Link copied to clipboard

abstract class [CompoundKey](-compound-key/index.html)<[T](-compound-key/index.html) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)>(val name: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html))

[CompoundProvider](-compound-provider/index.html)

Link copied to clipboard

interface [CompoundProvider](-compound-provider/index.html)

This class provides a [PersistentCompound](-persistent-compound/index.html). Providers are classes like net.minecraft.world.level.chunk.ChunkAccess, net.minecraft.world.entity.Entity and more.

[EmptyPersistentCompound](-empty-persistent-compound/index.html)

Link copied to clipboard

object [EmptyPersistentCompound](-empty-persistent-compound/index.html) : [PersistentCompound](-persistent-compound/index.html)

A [PersistentCompound](-persistent-compound/index.html) which does nothing. Needed for empty holders such as net.minecraft.world.level.chunk.EmptyLevelChunk for example.

[PersistentCompound](-persistent-compound/index.html)

Link copied to clipboard

abstract class [PersistentCompound](-persistent-compound/index.html)

Holds data which can be accessed fast because it is stored in memory. Additionally, the data will be stored persistently to the disk, if the game decides to do so.

## Properties

[persistentCompound](persistent-compound.html)

Link copied to clipboard

val ServerLevel.[persistentCompound](persistent-compound.html): [PersistentCompound](-persistent-compound/index.html)

val Entity.[persistentCompound](persistent-compound.html): [PersistentCompound](-persistent-compound/index.html)

val ChunkAccess.[persistentCompound](persistent-compound.html): [PersistentCompound](-persistent-compound/index.html)

Returns a persistent [PersistentCompound](-persistent-compound/index.html).

## Functions

[compoundKey](compound-key.html)

Link copied to clipboard

inline fun <[T](compound-key.html) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)> [compoundKey](compound-key.html)(id: Identifier): [CompoundKey](-compound-key/index.html)<[T](compound-key.html)>

Creates a [CompoundKey](-compound-key/index.html) which can be used to read and write data to a [PersistentCompound](-persistent-compound/index.html) in a typesafe way.

[customCompoundKey](custom-compound-key.html)

Link copied to clipboard

inline fun <[T](custom-compound-key.html) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html), [NbtType](custom-compound-key.html) : Tag> [customCompoundKey](custom-compound-key.html)(id: Identifier, crossinline valueToNbt: (value: [T](custom-compound-key.html)) -> [NbtType](custom-compound-key.html), crossinline nbtToValue: (nbtElement: [NbtType](custom-compound-key.html)) -> [T](custom-compound-key.html)): [CompoundKey](-compound-key/index.html)<[T](custom-compound-key.html)>

@[JvmName](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.jvm/-jvm-name/index.html)(name = "customCompoundKeyNbtElement")

inline fun <[T](custom-compound-key.html) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)> [customCompoundKey](custom-compound-key.html)(id: Identifier, crossinline convertValueToNbtElement: (value: [T](custom-compound-key.html)) -> Tag, crossinline convertNbtElementToValue: (nbtElement: Tag) -> [T](custom-compound-key.html)): [CompoundKey](-compound-key/index.html)<[T](custom-compound-key.html)>

Creates a [CompoundKey](-compound-key/index.html) which can be used to read and write data to a [PersistentCompound](-persistent-compound/index.html) in a typesafe way.

[nbtElementCompoundKey](nbt-element-compound-key.html)

Link copied to clipboard

inline fun <[T](nbt-element-compound-key.html) : Tag> [nbtElementCompoundKey](nbt-element-compound-key.html)(id: Identifier): [CompoundKey](-compound-key/index.html)<[T](nbt-element-compound-key.html)>

Creates a [CompoundKey](-compound-key/index.html) which can be used to read and write data to a [PersistentCompound](-persistent-compound/index.html) in a typesafe way.