[silk-nbt](../index.html)/net.silkmc.silk.nbt.serialization

# Package-level declarations

The main and public NBT serialization API

TypesFunctions

## Types

[Nbt](-nbt/index.html)

Link copied to clipboard

sealed class [Nbt](-nbt/index.html)

Instances of this class can encode values to Tags and decode Tags to values.

[NbtBuilder](-nbt-builder/index.html)

Link copied to clipboard

class [NbtBuilder](-nbt-builder/index.html)(from: [Nbt](-nbt/index.html))

[NbtConfig](-nbt-config/index.html)

Link copied to clipboard

data class [NbtConfig](-nbt-config/index.html)(val encodeDefaults: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = false, val ignoreUnknownKeys: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = false)

[UnknownKeyException](-unknown-key-exception/index.html)

Link copied to clipboard

class [UnknownKeyException](-unknown-key-exception/index.html)(val key: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)) : SerializationException

Thrown if [NbtConfig.ignoreUnknownKeys](-nbt-config/ignore-unknown-keys.html) is set to false and an unknown key is present during deserialization.

## Functions

[decodeFromNbtElement](decode-from-nbt-element.html)

Link copied to clipboard

inline fun <[T](decode-from-nbt-element.html)> [Nbt](-nbt/index.html).[decodeFromNbtElement](decode-from-nbt-element.html)(element: Tag): <Error class: unknown class>

Encodes the given [element](decode-from-nbt-element.html) to an instance of the class [T](decode-from-nbt-element.html).

[encodeToNbtElement](encode-to-nbt-element.html)

Link copied to clipboard

inline fun <[T](encode-to-nbt-element.html)> [Nbt](-nbt/index.html).[encodeToNbtElement](encode-to-nbt-element.html)(value: [T](encode-to-nbt-element.html)): Tag

Encodes the given [value](encode-to-nbt-element.html) to an Tag. If the given value of the type [T](encode-to-nbt-element.html) can be represented by a primitive NbtElement, such an element will be the result of this function. Otherwise, an net.minecraft.nbt.CompoundTag will be created.

[Nbt](-nbt.html)

Link copied to clipboard

inline fun [Nbt](-nbt.html)(from: [Nbt](-nbt/index.html) = Nbt.Default, build: [NbtBuilder](-nbt-builder/index.html).() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)): [Nbt](-nbt/index.html)

Creates a new instace of [Nbt](-nbt/index.html). This function allows you to customize the behaviour of NBT serialization and deserialization.