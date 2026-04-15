[silk-nbt](../../index.html)/[net.silkmc.silk.nbt.serialization.encoder](../index.html)/NbtCompoundEncoder

# NbtCompoundEncoder

@ExperimentalSerializationApi

class [NbtCompoundEncoder](index.html)(nbt: [Nbt](../../net.silkmc.silk.nbt.serialization/-nbt/index.html), consumer: (CompoundTag) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)) : [NbtTagEncoder](../-nbt-tag-encoder/index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-nbt/src/main/kotlin/net/silkmc/silk/nbt/serialization/encoder/Tag.kt#L136))

Members

## Constructors

[NbtCompoundEncoder](-nbt-compound-encoder.html)

Link copied to clipboard

constructor(nbt: [Nbt](../../net.silkmc.silk.nbt.serialization/-nbt/index.html), consumer: (CompoundTag) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html))

## Properties

[serializersModule](../-nbt-tag-encoder/serializers-module.html)

Link copied to clipboard

open override val [serializersModule](../-nbt-tag-encoder/serializers-module.html): SerializersModule

## Functions

[beginCollection](../-nbt-list-encoder/index.html#355314799%2FFunctions%2F-958903616)

Link copied to clipboard

open fun [beginCollection](../-nbt-list-encoder/index.html#355314799%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, collectionSize: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): CompositeEncoder

[beginStructure](../-nbt-tag-encoder/begin-structure.html)

Link copied to clipboard

open override fun [beginStructure](../-nbt-tag-encoder/begin-structure.html)(descriptor: SerialDescriptor): CompositeEncoder

[consumeStructure](consume-structure.html)

Link copied to clipboard

open override fun [consumeStructure](consume-structure.html)(element: Tag)

[encodeBoolean](../-nbt-tag-encoder/encode-boolean.html)

Link copied to clipboard

open override fun [encodeBoolean](../-nbt-tag-encoder/encode-boolean.html)(value: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html))

[encodeBooleanElement](../-nbt-list-encoder/index.html#957465308%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [encodeBooleanElement](../-nbt-list-encoder/index.html#957465308%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), value: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html))

[encodeByte](../-nbt-tag-encoder/encode-byte.html)

Link copied to clipboard

open override fun [encodeByte](../-nbt-tag-encoder/encode-byte.html)(value: [Byte](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-byte/index.html))

[encodeByteElement](../-nbt-list-encoder/index.html#1446328370%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [encodeByteElement](../-nbt-list-encoder/index.html#1446328370%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), value: [Byte](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-byte/index.html))

[encodeChar](../-nbt-tag-encoder/encode-char.html)

Link copied to clipboard

open override fun [encodeChar](../-nbt-tag-encoder/encode-char.html)(value: [Char](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-char/index.html))

[encodeCharElement](../-nbt-list-encoder/index.html#11008918%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [encodeCharElement](../-nbt-list-encoder/index.html#11008918%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), value: [Char](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-char/index.html))

[encodeDouble](../-nbt-tag-encoder/encode-double.html)

Link copied to clipboard

open override fun [encodeDouble](../-nbt-tag-encoder/encode-double.html)(value: [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html))

[encodeDoubleElement](../-nbt-list-encoder/index.html#575175456%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [encodeDoubleElement](../-nbt-list-encoder/index.html#575175456%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), value: [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html))

[encodeElement](encode-element.html)

Link copied to clipboard

open override fun [encodeElement](encode-element.html)(element: Tag)

open override fun [encodeElement](encode-element.html)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[encodeEnum](../-nbt-tag-encoder/encode-enum.html)

Link copied to clipboard

open override fun [encodeEnum](../-nbt-tag-encoder/encode-enum.html)(enumDescriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html))

[encodeFloat](../-nbt-tag-encoder/encode-float.html)

Link copied to clipboard

open override fun [encodeFloat](../-nbt-tag-encoder/encode-float.html)(value: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html))

[encodeFloatElement](../-nbt-list-encoder/index.html#-570516580%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [encodeFloatElement](../-nbt-list-encoder/index.html#-570516580%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), value: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html))

[encodeInline](../-nbt-list-encoder/index.html#-3972464%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [encodeInline](../-nbt-list-encoder/index.html#-3972464%2FFunctions%2F-958903616)(descriptor: SerialDescriptor): Encoder

[encodeInlineElement](../-nbt-list-encoder/index.html#2108465011%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [encodeInlineElement](../-nbt-list-encoder/index.html#2108465011%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): Encoder

[encodeInt](../-nbt-tag-encoder/encode-int.html)

Link copied to clipboard

open override fun [encodeInt](../-nbt-tag-encoder/encode-int.html)(value: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html))

[encodeIntElement](../-nbt-list-encoder/index.html#-761765764%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [encodeIntElement](../-nbt-list-encoder/index.html#-761765764%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), value: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html))

[encodeLong](../-nbt-tag-encoder/encode-long.html)

Link copied to clipboard

open override fun [encodeLong](../-nbt-tag-encoder/encode-long.html)(value: [Long](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-long/index.html))

[encodeLongElement](../-nbt-list-encoder/index.html#-803021494%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [encodeLongElement](../-nbt-list-encoder/index.html#-803021494%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), value: [Long](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-long/index.html))

[encodeNotNullMark](../-nbt-tag-encoder/encode-not-null-mark.html)

Link copied to clipboard

open override fun [encodeNotNullMark](../-nbt-tag-encoder/encode-not-null-mark.html)()

[encodeNull](../-nbt-tag-encoder/encode-null.html)

Link copied to clipboard

open override fun [encodeNull](../-nbt-tag-encoder/encode-null.html)()

[encodeNullableSerializableElement](../-nbt-list-encoder/index.html#1760601801%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun <[T](../-nbt-list-encoder/index.html#1760601801%2FFunctions%2F-958903616) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)> [encodeNullableSerializableElement](../-nbt-list-encoder/index.html#1760601801%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), serializer: SerializationStrategy<[T](../-nbt-list-encoder/index.html#1760601801%2FFunctions%2F-958903616)>, value: [T](../-nbt-list-encoder/index.html#1760601801%2FFunctions%2F-958903616)?)

[encodeNullableSerializableValue](../-nbt-list-encoder/index.html#-1929440544%2FFunctions%2F-958903616)

Link copied to clipboard

open fun <[T](../-nbt-list-encoder/index.html#-1929440544%2FFunctions%2F-958903616) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)> [encodeNullableSerializableValue](../-nbt-list-encoder/index.html#-1929440544%2FFunctions%2F-958903616)(serializer: SerializationStrategy<[T](../-nbt-list-encoder/index.html#-1929440544%2FFunctions%2F-958903616)>, value: [T](../-nbt-list-encoder/index.html#-1929440544%2FFunctions%2F-958903616)?)

[encodeSerializableElement](../-nbt-list-encoder/index.html#-607508213%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun <[T](../-nbt-list-encoder/index.html#-607508213%2FFunctions%2F-958903616)> [encodeSerializableElement](../-nbt-list-encoder/index.html#-607508213%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), serializer: SerializationStrategy<[T](../-nbt-list-encoder/index.html#-607508213%2FFunctions%2F-958903616)>, value: [T](../-nbt-list-encoder/index.html#-607508213%2FFunctions%2F-958903616))

[encodeSerializableValue](../-nbt-tag-encoder/encode-serializable-value.html)

Link copied to clipboard

open override fun <[T](../-nbt-tag-encoder/encode-serializable-value.html)> [encodeSerializableValue](../-nbt-tag-encoder/encode-serializable-value.html)(serializer: SerializationStrategy<[T](../-nbt-tag-encoder/encode-serializable-value.html)>, value: [T](../-nbt-tag-encoder/encode-serializable-value.html))

[encodeShort](../-nbt-tag-encoder/encode-short.html)

Link copied to clipboard

open override fun [encodeShort](../-nbt-tag-encoder/encode-short.html)(value: [Short](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-short/index.html))

[encodeShortElement](../-nbt-list-encoder/index.html#-1833660516%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [encodeShortElement](../-nbt-list-encoder/index.html#-1833660516%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), value: [Short](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-short/index.html))

[encodeString](../-nbt-tag-encoder/encode-string.html)

Link copied to clipboard

open override fun [encodeString](../-nbt-tag-encoder/encode-string.html)(value: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html))

[encodeStringElement](../-nbt-list-encoder/index.html#283493024%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [encodeStringElement](../-nbt-list-encoder/index.html#283493024%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), value: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html))

[encodeValue](../-nbt-list-encoder/index.html#733233407%2FFunctions%2F-958903616)

Link copied to clipboard

open fun [encodeValue](../-nbt-list-encoder/index.html#733233407%2FFunctions%2F-958903616)(value: [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html))

[endStructure](end-structure.html)

Link copied to clipboard

open override fun [endStructure](end-structure.html)(descriptor: SerialDescriptor)

[shouldEncodeElementDefault](should-encode-element-default.html)

Link copied to clipboard

open override fun [shouldEncodeElementDefault](should-encode-element-default.html)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)