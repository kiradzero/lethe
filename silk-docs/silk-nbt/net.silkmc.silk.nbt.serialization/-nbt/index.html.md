[silk-nbt](../../index.html)/[net.silkmc.silk.nbt.serialization](../index.html)/Nbt

# Nbt

sealed class [Nbt](index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-nbt/src/main/kotlin/net/silkmc/silk/nbt/serialization/NbtSerialization.kt#L15))

Instances of this class can encode values to Tags and decode Tags to values.

#### Inheritors

[Default](-default/index.html)

MembersMembers & Extensions

## Types

[Default](-default/index.html)

Link copied to clipboard

object [Default](-default/index.html) : [Nbt](index.html)

## Properties

[config](config.html)

Link copied to clipboard

val [config](config.html): [NbtConfig](../-nbt-config/index.html)

[serializersModule](serializers-module.html)

Link copied to clipboard

val [serializersModule](serializers-module.html): SerializersModule

## Functions

[decodeFromNbtElement](decode-from-nbt-element.html)

Link copied to clipboard

fun <[T](decode-from-nbt-element.html)> [decodeFromNbtElement](decode-from-nbt-element.html)(deserializer: DeserializationStrategy<[T](decode-from-nbt-element.html)>, element: Tag): [T](decode-from-nbt-element.html)

[decodeFromNbtElement](../decode-from-nbt-element.html)

Link copied to clipboard

inline fun <[T](../decode-from-nbt-element.html)> [Nbt](index.html).[decodeFromNbtElement](../decode-from-nbt-element.html)(element: Tag): <Error class: unknown class>

Encodes the given [element](../decode-from-nbt-element.html) to an instance of the class [T](../decode-from-nbt-element.html).

[encodeToNbtElement](encode-to-nbt-element.html)

Link copied to clipboard

fun <[T](encode-to-nbt-element.html)> [encodeToNbtElement](encode-to-nbt-element.html)(serializer: SerializationStrategy<[T](encode-to-nbt-element.html)>, value: [T](encode-to-nbt-element.html)): Tag

[encodeToNbtElement](../encode-to-nbt-element.html)

Link copied to clipboard

inline fun <[T](../encode-to-nbt-element.html)> [Nbt](index.html).[encodeToNbtElement](../encode-to-nbt-element.html)(value: [T](../encode-to-nbt-element.html)): Tag

Encodes the given [value](../encode-to-nbt-element.html) to an Tag. If the given value of the type [T](../encode-to-nbt-element.html) can be represented by a primitive NbtElement, such an element will be the result of this function. Otherwise, an net.minecraft.nbt.CompoundTag will be created.