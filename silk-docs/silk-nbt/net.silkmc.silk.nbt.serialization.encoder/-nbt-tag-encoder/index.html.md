[silk-nbt](../../index.html)/[net.silkmc.silk.nbt.serialization.encoder](../index.html)/NbtTagEncoder

# NbtTagEncoder

@ExperimentalSerializationApi

abstract class [NbtTagEncoder](index.html)(nbt: [Nbt](../../net.silkmc.silk.nbt.serialization/-nbt/index.html)) : AbstractEncoder([source](https://github.com/SilkMC/silk/tree/main/silk-nbt/src/main/kotlin/net/silkmc/silk/nbt/serialization/encoder/Tag.kt#L19))

#### Inheritors

[NbtRootEncoder](../-nbt-root-encoder/index.html)

[NbtCompoundEncoder](../-nbt-compound-encoder/index.html)

[NbtListEncoder](../-nbt-list-encoder/index.html)

Members

## Constructors

[NbtTagEncoder](-nbt-tag-encoder.html)

Link copied to clipboard

constructor(nbt: [Nbt](../../net.silkmc.silk.nbt.serialization/-nbt/index.html))

## Properties

[serializersModule](serializers-module.html)

Link copied to clipboard

open override val [serializersModule](serializers-module.html): SerializersModule

## Functions

[beginCollection](../-nbt-list-encoder/index.html#355314799%2FFunctions%2F-958903616)

Link copied to clipboard

open fun [beginCollection](../-nbt-list-encoder/index.html#355314799%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, collectionSize: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): CompositeEncoder

[beginStructure](begin-structure.html)

Link copied to clipboard

open override fun [beginStructure](begin-structure.html)(descriptor: SerialDescriptor): CompositeEncoder

[consumeStructure](consume-structure.html)

Link copied to clipboard

abstract fun [consumeStructure](consume-structure.html)(element: Tag)

[encodeBoolean](encode-boolean.html)

Link copied to clipboard

open override fun [encodeBoolean](encode-boolean.html)(value: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html))

[encodeBooleanElement](../-nbt-list-encoder/index.html#957465308%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [encodeBooleanElement](../-nbt-list-encoder/index.html#957465308%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), value: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html))

[encodeByte](encode-byte.html)

Link copied to clipboard

open override fun [encodeByte](encode-byte.html)(value: [Byte](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-byte/index.html))

[encodeByteElement](../-nbt-list-encoder/index.html#1446328370%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [encodeByteElement](../-nbt-list-encoder/index.html#1446328370%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), value: [Byte](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-byte/index.html))

[encodeChar](encode-char.html)

Link copied to clipboard

open override fun [encodeChar](encode-char.html)(value: [Char](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-char/index.html))

[encodeCharElement](../-nbt-list-encoder/index.html#11008918%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [encodeCharElement](../-nbt-list-encoder/index.html#11008918%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), value: [Char](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-char/index.html))

[encodeDouble](encode-double.html)

Link copied to clipboard

open override fun [encodeDouble](encode-double.html)(value: [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html))

[encodeDoubleElement](../-nbt-list-encoder/index.html#575175456%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [encodeDoubleElement](../-nbt-list-encoder/index.html#575175456%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), value: [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html))

[encodeElement](../-nbt-list-encoder/index.html#-368233972%2FFunctions%2F-958903616)

Link copied to clipboard

open fun [encodeElement](../-nbt-list-encoder/index.html#-368233972%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

abstract fun [encodeElement](encode-element.html)(element: Tag)

[encodeEnum](encode-enum.html)

Link copied to clipboard

open override fun [encodeEnum](encode-enum.html)(enumDescriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html))

[encodeFloat](encode-float.html)

Link copied to clipboard

open override fun [encodeFloat](encode-float.html)(value: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html))

[encodeFloatElement](../-nbt-list-encoder/index.html#-570516580%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [encodeFloatElement](../-nbt-list-encoder/index.html#-570516580%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), value: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html))

[encodeInline](../-nbt-list-encoder/index.html#-3972464%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [encodeInline](../-nbt-list-encoder/index.html#-3972464%2FFunctions%2F-958903616)(descriptor: SerialDescriptor): Encoder

[encodeInlineElement](../-nbt-list-encoder/index.html#2108465011%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [encodeInlineElement](../-nbt-list-encoder/index.html#2108465011%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): Encoder

[encodeInt](encode-int.html)

Link copied to clipboard

open override fun [encodeInt](encode-int.html)(value: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html))

[encodeIntElement](../-nbt-list-encoder/index.html#-761765764%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [encodeIntElement](../-nbt-list-encoder/index.html#-761765764%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), value: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html))

[encodeLong](encode-long.html)

Link copied to clipboard

open override fun [encodeLong](encode-long.html)(value: [Long](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-long/index.html))

[encodeLongElement](../-nbt-list-encoder/index.html#-803021494%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [encodeLongElement](../-nbt-list-encoder/index.html#-803021494%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), value: [Long](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-long/index.html))

[encodeNotNullMark](encode-not-null-mark.html)

Link copied to clipboard

open override fun [encodeNotNullMark](encode-not-null-mark.html)()

[encodeNull](encode-null.html)

Link copied to clipboard

open override fun [encodeNull](encode-null.html)()

[encodeNullableSerializableElement](../-nbt-list-encoder/index.html#1760601801%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun <[T](../-nbt-list-encoder/index.html#1760601801%2FFunctions%2F-958903616) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)> [encodeNullableSerializableElement](../-nbt-list-encoder/index.html#1760601801%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), serializer: SerializationStrategy<[T](../-nbt-list-encoder/index.html#1760601801%2FFunctions%2F-958903616)>, value: [T](../-nbt-list-encoder/index.html#1760601801%2FFunctions%2F-958903616)?)

[encodeNullableSerializableValue](../-nbt-list-encoder/index.html#-1929440544%2FFunctions%2F-958903616)

Link copied to clipboard

open fun <[T](../-nbt-list-encoder/index.html#-1929440544%2FFunctions%2F-958903616) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)> [encodeNullableSerializableValue](../-nbt-list-encoder/index.html#-1929440544%2FFunctions%2F-958903616)(serializer: SerializationStrategy<[T](../-nbt-list-encoder/index.html#-1929440544%2FFunctions%2F-958903616)>, value: [T](../-nbt-list-encoder/index.html#-1929440544%2FFunctions%2F-958903616)?)

[encodeSerializableElement](../-nbt-list-encoder/index.html#-607508213%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun <[T](../-nbt-list-encoder/index.html#-607508213%2FFunctions%2F-958903616)> [encodeSerializableElement](../-nbt-list-encoder/index.html#-607508213%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), serializer: SerializationStrategy<[T](../-nbt-list-encoder/index.html#-607508213%2FFunctions%2F-958903616)>, value: [T](../-nbt-list-encoder/index.html#-607508213%2FFunctions%2F-958903616))

[encodeSerializableValue](encode-serializable-value.html)

Link copied to clipboard

open override fun <[T](encode-serializable-value.html)> [encodeSerializableValue](encode-serializable-value.html)(serializer: SerializationStrategy<[T](encode-serializable-value.html)>, value: [T](encode-serializable-value.html))

[encodeShort](encode-short.html)

Link copied to clipboard

open override fun [encodeShort](encode-short.html)(value: [Short](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-short/index.html))

[encodeShortElement](../-nbt-list-encoder/index.html#-1833660516%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [encodeShortElement](../-nbt-list-encoder/index.html#-1833660516%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), value: [Short](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-short/index.html))

[encodeString](encode-string.html)

Link copied to clipboard

open override fun [encodeString](encode-string.html)(value: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html))

[encodeStringElement](../-nbt-list-encoder/index.html#283493024%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [encodeStringElement](../-nbt-list-encoder/index.html#283493024%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), value: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html))

[encodeValue](../-nbt-list-encoder/index.html#733233407%2FFunctions%2F-958903616)

Link copied to clipboard

open fun [encodeValue](../-nbt-list-encoder/index.html#733233407%2FFunctions%2F-958903616)(value: [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html))

[endStructure](../-nbt-root-encoder/index.html#578274407%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [endStructure](../-nbt-root-encoder/index.html#578274407%2FFunctions%2F-958903616)(descriptor: SerialDescriptor)

[shouldEncodeElementDefault](../-nbt-list-encoder/index.html#-1741660893%2FFunctions%2F-958903616)

Link copied to clipboard

open fun [shouldEncodeElementDefault](../-nbt-list-encoder/index.html#-1741660893%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)