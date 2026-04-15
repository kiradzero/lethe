[silk-nbt](../../index.html)/[net.silkmc.silk.nbt.serialization.decoder](../index.html)/NbtRootDecoder

# NbtRootDecoder

@ExperimentalSerializationApi

class [NbtRootDecoder](index.html)(nbt: [Nbt](../../net.silkmc.silk.nbt.serialization/-nbt/index.html), element: Tag) : [NbtTagDecoder](../-nbt-tag-decoder/index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-nbt/src/main/kotlin/net/silkmc/silk/nbt/serialization/decoder/Tag.kt#L104))

Members

## Constructors

[NbtRootDecoder](-nbt-root-decoder.html)

Link copied to clipboard

constructor(nbt: [Nbt](../../net.silkmc.silk.nbt.serialization/-nbt/index.html), element: Tag)

## Properties

[serializersModule](../-nbt-tag-decoder/serializers-module.html)

Link copied to clipboard

open override val [serializersModule](../-nbt-tag-decoder/serializers-module.html): SerializersModule

## Functions

[beginStructure](../-nbt-tag-decoder/begin-structure.html)

Link copied to clipboard

open override fun [beginStructure](../-nbt-tag-decoder/begin-structure.html)(descriptor: SerialDescriptor): CompositeDecoder

[decodeBoolean](../-nbt-tag-decoder/decode-boolean.html)

Link copied to clipboard

open override fun [decodeBoolean](../-nbt-tag-decoder/decode-boolean.html)(): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[decodeBooleanElement](../-nbt-long-array-decoder/index.html#1154532184%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [decodeBooleanElement](../-nbt-long-array-decoder/index.html#1154532184%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[decodeByte](../-nbt-tag-decoder/decode-byte.html)

Link copied to clipboard

open override fun [decodeByte](../-nbt-tag-decoder/decode-byte.html)(): [Byte](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-byte/index.html)

[decodeByteElement](../-nbt-long-array-decoder/index.html#-1401365196%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [decodeByteElement](../-nbt-long-array-decoder/index.html#-1401365196%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Byte](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-byte/index.html)

[decodeChar](../-nbt-tag-decoder/decode-char.html)

Link copied to clipboard

open override fun [decodeChar](../-nbt-tag-decoder/decode-char.html)(): [Char](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-char/index.html)

[decodeCharElement](../-nbt-long-array-decoder/index.html#-2095209050%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [decodeCharElement](../-nbt-long-array-decoder/index.html#-2095209050%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Char](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-char/index.html)

[decodeCollectionSize](index.html#-1090755613%2FFunctions%2F-958903616)

Link copied to clipboard

open fun [decodeCollectionSize](index.html#-1090755613%2FFunctions%2F-958903616)(descriptor: SerialDescriptor): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[decodeDouble](../-nbt-tag-decoder/decode-double.html)

Link copied to clipboard

open override fun [decodeDouble](../-nbt-tag-decoder/decode-double.html)(): [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html)

[decodeDoubleElement](../-nbt-long-array-decoder/index.html#981418891%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [decodeDoubleElement](../-nbt-long-array-decoder/index.html#981418891%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html)

[decodeElementIndex](decode-element-index.html)

Link copied to clipboard

open override fun [decodeElementIndex](decode-element-index.html)(descriptor: SerialDescriptor): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[decodeEnum](../-nbt-tag-decoder/decode-enum.html)

Link copied to clipboard

open override fun [decodeEnum](../-nbt-tag-decoder/decode-enum.html)(enumDescriptor: SerialDescriptor): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[decodeFloat](../-nbt-tag-decoder/decode-float.html)

Link copied to clipboard

open override fun [decodeFloat](../-nbt-tag-decoder/decode-float.html)(): [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html)

[decodeFloatElement](../-nbt-long-array-decoder/index.html#-1593052636%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [decodeFloatElement](../-nbt-long-array-decoder/index.html#-1593052636%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html)

[decodeInline](../-nbt-long-array-decoder/index.html#-1467422496%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [decodeInline](../-nbt-long-array-decoder/index.html#-1467422496%2FFunctions%2F-958903616)(descriptor: SerialDescriptor): Decoder

[decodeInlineElement](../-nbt-long-array-decoder/index.html#-744803901%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [decodeInlineElement](../-nbt-long-array-decoder/index.html#-744803901%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): Decoder

[decodeInt](../-nbt-tag-decoder/decode-int.html)

Link copied to clipboard

open override fun [decodeInt](../-nbt-tag-decoder/decode-int.html)(): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[decodeIntElement](../-nbt-long-array-decoder/index.html#1722943985%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [decodeIntElement](../-nbt-long-array-decoder/index.html#1722943985%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[decodeLong](../-nbt-tag-decoder/decode-long.html)

Link copied to clipboard

open override fun [decodeLong](../-nbt-tag-decoder/decode-long.html)(): [Long](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-long/index.html)

[decodeLongElement](../-nbt-long-array-decoder/index.html#1919548480%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [decodeLongElement](../-nbt-long-array-decoder/index.html#1919548480%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Long](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-long/index.html)

[decodeNotNullMark](../-nbt-tag-decoder/decode-not-null-mark.html)

Link copied to clipboard

open override fun [decodeNotNullMark](../-nbt-tag-decoder/decode-not-null-mark.html)(): <Error class: unknown class>

[decodeNull](../-nbt-tag-decoder/decode-null.html)

Link copied to clipboard

open override fun [decodeNull](../-nbt-tag-decoder/decode-null.html)(): [Nothing](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-nothing/index.html)?

[decodeNullableSerializableElement](../-nbt-long-array-decoder/index.html#688572507%2FFunctions%2F-958903616)

Link copied to clipboard

override fun <[T](../-nbt-long-array-decoder/index.html#688572507%2FFunctions%2F-958903616) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)> [decodeNullableSerializableElement](../-nbt-long-array-decoder/index.html#688572507%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), deserializer: DeserializationStrategy<[T](../-nbt-long-array-decoder/index.html#688572507%2FFunctions%2F-958903616)?>, previousValue: [T](../-nbt-long-array-decoder/index.html#688572507%2FFunctions%2F-958903616)?): [T](../-nbt-long-array-decoder/index.html#688572507%2FFunctions%2F-958903616)?

[decodeNullableSerializableValue](../-nbt-long-array-decoder/index.html#-1990472531%2FFunctions%2F-958903616)

Link copied to clipboard

open fun <[T](../-nbt-long-array-decoder/index.html#-1990472531%2FFunctions%2F-958903616) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)> [decodeNullableSerializableValue](../-nbt-long-array-decoder/index.html#-1990472531%2FFunctions%2F-958903616)(deserializer: DeserializationStrategy<[T](../-nbt-long-array-decoder/index.html#-1990472531%2FFunctions%2F-958903616)?>): [T](../-nbt-long-array-decoder/index.html#-1990472531%2FFunctions%2F-958903616)?

[decodeSequentially](../-nbt-compound-decoder/index.html#-1029032744%2FFunctions%2F-958903616)

Link copied to clipboard

open fun [decodeSequentially](../-nbt-compound-decoder/index.html#-1029032744%2FFunctions%2F-958903616)(): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[decodeSerializableElement](../-nbt-long-array-decoder/index.html#-197381303%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun <[T](../-nbt-long-array-decoder/index.html#-197381303%2FFunctions%2F-958903616)> [decodeSerializableElement](../-nbt-long-array-decoder/index.html#-197381303%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), deserializer: DeserializationStrategy<[T](../-nbt-long-array-decoder/index.html#-197381303%2FFunctions%2F-958903616)>, previousValue: [T](../-nbt-long-array-decoder/index.html#-197381303%2FFunctions%2F-958903616)?): [T](../-nbt-long-array-decoder/index.html#-197381303%2FFunctions%2F-958903616)

[decodeSerializableValue](../-nbt-long-array-decoder/index.html#1910178398%2FFunctions%2F-958903616)

Link copied to clipboard

open fun <[T](../-nbt-long-array-decoder/index.html#1910178398%2FFunctions%2F-958903616)> [decodeSerializableValue](../-nbt-long-array-decoder/index.html#1910178398%2FFunctions%2F-958903616)(deserializer: DeserializationStrategy<[T](../-nbt-long-array-decoder/index.html#1910178398%2FFunctions%2F-958903616)>, previousValue: [T](../-nbt-long-array-decoder/index.html#1910178398%2FFunctions%2F-958903616)?): [T](../-nbt-long-array-decoder/index.html#1910178398%2FFunctions%2F-958903616)

open override fun <[T](../-nbt-tag-decoder/decode-serializable-value.html)> [decodeSerializableValue](../-nbt-tag-decoder/decode-serializable-value.html)(deserializer: DeserializationStrategy<[T](../-nbt-tag-decoder/decode-serializable-value.html)>): [T](../-nbt-tag-decoder/decode-serializable-value.html)

[decodeShort](../-nbt-tag-decoder/decode-short.html)

Link copied to clipboard

open override fun [decodeShort](../-nbt-tag-decoder/decode-short.html)(): [Short](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-short/index.html)

[decodeShortElement](../-nbt-long-array-decoder/index.html#-1405074428%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [decodeShortElement](../-nbt-long-array-decoder/index.html#-1405074428%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Short](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-short/index.html)

[decodeString](../-nbt-tag-decoder/decode-string.html)

Link copied to clipboard

open override fun [decodeString](../-nbt-tag-decoder/decode-string.html)(): [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)

[decodeStringElement](../-nbt-long-array-decoder/index.html#1875429195%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [decodeStringElement](../-nbt-long-array-decoder/index.html#1875429195%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)

[decodeValue](../-nbt-long-array-decoder/index.html#-247490770%2FFunctions%2F-958903616)

Link copied to clipboard

open fun [decodeValue](../-nbt-long-array-decoder/index.html#-247490770%2FFunctions%2F-958903616)(): [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)

[endStructure](../-nbt-long-array-decoder/index.html#-1401965681%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [endStructure](../-nbt-long-array-decoder/index.html#-1401965681%2FFunctions%2F-958903616)(descriptor: SerialDescriptor)

[next](next.html)

Link copied to clipboard

open override fun [next](next.html)(): Tag