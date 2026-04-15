[silk-nbt](../../index.html)/[net.silkmc.silk.nbt.serialization.decoder](../index.html)/NbtByteArrayDecoder

# NbtByteArrayDecoder

@ExperimentalSerializationApi

class [NbtByteArrayDecoder](index.html)(array: ByteArrayTag) : AbstractDecoder([source](https://github.com/SilkMC/silk/tree/main/silk-nbt/src/main/kotlin/net/silkmc/silk/nbt/serialization/decoder/Tag.kt#L169))

Members

## Constructors

[NbtByteArrayDecoder](-nbt-byte-array-decoder.html)

Link copied to clipboard

constructor(array: ByteArrayTag)

## Properties

[serializersModule](serializers-module.html)

Link copied to clipboard

open override val [serializersModule](serializers-module.html): SerializersModule

## Functions

[beginStructure](../-nbt-long-array-decoder/index.html#-368698019%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [beginStructure](../-nbt-long-array-decoder/index.html#-368698019%2FFunctions%2F-958903616)(descriptor: SerialDescriptor): CompositeDecoder

[decodeBoolean](../-nbt-long-array-decoder/index.html#1230405591%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [decodeBoolean](../-nbt-long-array-decoder/index.html#1230405591%2FFunctions%2F-958903616)(): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[decodeBooleanElement](../-nbt-long-array-decoder/index.html#1154532184%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [decodeBooleanElement](../-nbt-long-array-decoder/index.html#1154532184%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[decodeByte](decode-byte.html)

Link copied to clipboard

open override fun [decodeByte](decode-byte.html)(): [Byte](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-byte/index.html)

[decodeByteElement](../-nbt-long-array-decoder/index.html#-1401365196%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [decodeByteElement](../-nbt-long-array-decoder/index.html#-1401365196%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Byte](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-byte/index.html)

[decodeChar](../-nbt-long-array-decoder/index.html#-728880859%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [decodeChar](../-nbt-long-array-decoder/index.html#-728880859%2FFunctions%2F-958903616)(): [Char](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-char/index.html)

[decodeCharElement](../-nbt-long-array-decoder/index.html#-2095209050%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [decodeCharElement](../-nbt-long-array-decoder/index.html#-2095209050%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Char](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-char/index.html)

[decodeCollectionSize](decode-collection-size.html)

Link copied to clipboard

open override fun [decodeCollectionSize](decode-collection-size.html)(descriptor: SerialDescriptor): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[decodeDouble](../-nbt-long-array-decoder/index.html#818030986%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [decodeDouble](../-nbt-long-array-decoder/index.html#818030986%2FFunctions%2F-958903616)(): [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html)

[decodeDoubleElement](../-nbt-long-array-decoder/index.html#981418891%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [decodeDoubleElement](../-nbt-long-array-decoder/index.html#981418891%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html)

[decodeElementIndex](decode-element-index.html)

Link copied to clipboard

open override fun [decodeElementIndex](decode-element-index.html)(descriptor: SerialDescriptor): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[decodeEnum](../-nbt-long-array-decoder/index.html#282610936%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [decodeEnum](../-nbt-long-array-decoder/index.html#282610936%2FFunctions%2F-958903616)(enumDescriptor: SerialDescriptor): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[decodeFloat](../-nbt-long-array-decoder/index.html#549278883%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [decodeFloat](../-nbt-long-array-decoder/index.html#549278883%2FFunctions%2F-958903616)(): [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html)

[decodeFloatElement](../-nbt-long-array-decoder/index.html#-1593052636%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [decodeFloatElement](../-nbt-long-array-decoder/index.html#-1593052636%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html)

[decodeInline](../-nbt-long-array-decoder/index.html#-1467422496%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [decodeInline](../-nbt-long-array-decoder/index.html#-1467422496%2FFunctions%2F-958903616)(descriptor: SerialDescriptor): Decoder

[decodeInlineElement](../-nbt-long-array-decoder/index.html#-744803901%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [decodeInlineElement](../-nbt-long-array-decoder/index.html#-744803901%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): Decoder

[decodeInt](../-nbt-long-array-decoder/index.html#-1754119440%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [decodeInt](../-nbt-long-array-decoder/index.html#-1754119440%2FFunctions%2F-958903616)(): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[decodeIntElement](../-nbt-long-array-decoder/index.html#1722943985%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [decodeIntElement](../-nbt-long-array-decoder/index.html#1722943985%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[decodeLong](../-nbt-int-array-decoder/index.html#-1294226241%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [decodeLong](../-nbt-int-array-decoder/index.html#-1294226241%2FFunctions%2F-958903616)(): [Long](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-long/index.html)

[decodeLongElement](../-nbt-long-array-decoder/index.html#1919548480%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [decodeLongElement](../-nbt-long-array-decoder/index.html#1919548480%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Long](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-long/index.html)

[decodeNotNullMark](../-nbt-long-array-decoder/index.html#-1122349320%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [decodeNotNullMark](../-nbt-long-array-decoder/index.html#-1122349320%2FFunctions%2F-958903616)(): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[decodeNull](../-nbt-long-array-decoder/index.html#1090396180%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [decodeNull](../-nbt-long-array-decoder/index.html#1090396180%2FFunctions%2F-958903616)(): [Nothing](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-nothing/index.html)?

[decodeNullableSerializableElement](../-nbt-long-array-decoder/index.html#688572507%2FFunctions%2F-958903616)

Link copied to clipboard

override fun <[T](../-nbt-long-array-decoder/index.html#688572507%2FFunctions%2F-958903616) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)> [decodeNullableSerializableElement](../-nbt-long-array-decoder/index.html#688572507%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), deserializer: DeserializationStrategy<[T](../-nbt-long-array-decoder/index.html#688572507%2FFunctions%2F-958903616)?>, previousValue: [T](../-nbt-long-array-decoder/index.html#688572507%2FFunctions%2F-958903616)?): [T](../-nbt-long-array-decoder/index.html#688572507%2FFunctions%2F-958903616)?

[decodeNullableSerializableValue](../-nbt-long-array-decoder/index.html#-1990472531%2FFunctions%2F-958903616)

Link copied to clipboard

open fun <[T](../-nbt-long-array-decoder/index.html#-1990472531%2FFunctions%2F-958903616) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)> [decodeNullableSerializableValue](../-nbt-long-array-decoder/index.html#-1990472531%2FFunctions%2F-958903616)(deserializer: DeserializationStrategy<[T](../-nbt-long-array-decoder/index.html#-1990472531%2FFunctions%2F-958903616)?>): [T](../-nbt-long-array-decoder/index.html#-1990472531%2FFunctions%2F-958903616)?

[decodeSequentially](decode-sequentially.html)

Link copied to clipboard

open override fun [decodeSequentially](decode-sequentially.html)(): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[decodeSerializableElement](../-nbt-long-array-decoder/index.html#-197381303%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun <[T](../-nbt-long-array-decoder/index.html#-197381303%2FFunctions%2F-958903616)> [decodeSerializableElement](../-nbt-long-array-decoder/index.html#-197381303%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), deserializer: DeserializationStrategy<[T](../-nbt-long-array-decoder/index.html#-197381303%2FFunctions%2F-958903616)>, previousValue: [T](../-nbt-long-array-decoder/index.html#-197381303%2FFunctions%2F-958903616)?): [T](../-nbt-long-array-decoder/index.html#-197381303%2FFunctions%2F-958903616)

[decodeSerializableValue](../-nbt-long-array-decoder/index.html#1910178398%2FFunctions%2F-958903616)

Link copied to clipboard

open fun <[T](../-nbt-long-array-decoder/index.html#1910178398%2FFunctions%2F-958903616)> [decodeSerializableValue](../-nbt-long-array-decoder/index.html#1910178398%2FFunctions%2F-958903616)(deserializer: DeserializationStrategy<[T](../-nbt-long-array-decoder/index.html#1910178398%2FFunctions%2F-958903616)>, previousValue: [T](../-nbt-long-array-decoder/index.html#1910178398%2FFunctions%2F-958903616)?): [T](../-nbt-long-array-decoder/index.html#1910178398%2FFunctions%2F-958903616)

open fun <[T](../-nbt-long-array-decoder/index.html#-815868476%2FFunctions%2F-958903616)> [decodeSerializableValue](../-nbt-long-array-decoder/index.html#-815868476%2FFunctions%2F-958903616)(deserializer: DeserializationStrategy<[T](../-nbt-long-array-decoder/index.html#-815868476%2FFunctions%2F-958903616)>): [T](../-nbt-long-array-decoder/index.html#-815868476%2FFunctions%2F-958903616)

[decodeShort](../-nbt-long-array-decoder/index.html#1386518147%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [decodeShort](../-nbt-long-array-decoder/index.html#1386518147%2FFunctions%2F-958903616)(): [Short](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-short/index.html)

[decodeShortElement](../-nbt-long-array-decoder/index.html#-1405074428%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [decodeShortElement](../-nbt-long-array-decoder/index.html#-1405074428%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Short](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-short/index.html)

[decodeString](../-nbt-long-array-decoder/index.html#-35549878%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [decodeString](../-nbt-long-array-decoder/index.html#-35549878%2FFunctions%2F-958903616)(): [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)

[decodeStringElement](../-nbt-long-array-decoder/index.html#1875429195%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [decodeStringElement](../-nbt-long-array-decoder/index.html#1875429195%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)

[decodeValue](../-nbt-long-array-decoder/index.html#-247490770%2FFunctions%2F-958903616)

Link copied to clipboard

open fun [decodeValue](../-nbt-long-array-decoder/index.html#-247490770%2FFunctions%2F-958903616)(): [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)

[endStructure](../-nbt-long-array-decoder/index.html#-1401965681%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [endStructure](../-nbt-long-array-decoder/index.html#-1401965681%2FFunctions%2F-958903616)(descriptor: SerialDescriptor)