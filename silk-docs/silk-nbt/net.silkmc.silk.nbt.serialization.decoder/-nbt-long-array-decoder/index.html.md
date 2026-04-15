[silk-nbt](../../index.html)/[net.silkmc.silk.nbt.serialization.decoder](../index.html)/NbtLongArrayDecoder

# NbtLongArrayDecoder

@ExperimentalSerializationApi

class [NbtLongArrayDecoder](index.html)(array: LongArrayTag) : AbstractDecoder([source](https://github.com/SilkMC/silk/tree/main/silk-nbt/src/main/kotlin/net/silkmc/silk/nbt/serialization/decoder/Tag.kt#L197))

Members

## Constructors

[NbtLongArrayDecoder](-nbt-long-array-decoder.html)

Link copied to clipboard

constructor(array: LongArrayTag)

## Properties

[serializersModule](serializers-module.html)

Link copied to clipboard

open override val [serializersModule](serializers-module.html): SerializersModule

## Functions

[beginStructure](index.html#-368698019%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [beginStructure](index.html#-368698019%2FFunctions%2F-958903616)(descriptor: SerialDescriptor): CompositeDecoder

[decodeBoolean](index.html#1230405591%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [decodeBoolean](index.html#1230405591%2FFunctions%2F-958903616)(): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[decodeBooleanElement](index.html#1154532184%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [decodeBooleanElement](index.html#1154532184%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[decodeByte](index.html#-769996877%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [decodeByte](index.html#-769996877%2FFunctions%2F-958903616)(): [Byte](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-byte/index.html)

[decodeByteElement](index.html#-1401365196%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [decodeByteElement](index.html#-1401365196%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Byte](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-byte/index.html)

[decodeChar](index.html#-728880859%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [decodeChar](index.html#-728880859%2FFunctions%2F-958903616)(): [Char](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-char/index.html)

[decodeCharElement](index.html#-2095209050%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [decodeCharElement](index.html#-2095209050%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Char](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-char/index.html)

[decodeCollectionSize](decode-collection-size.html)

Link copied to clipboard

open override fun [decodeCollectionSize](decode-collection-size.html)(descriptor: SerialDescriptor): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[decodeDouble](index.html#818030986%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [decodeDouble](index.html#818030986%2FFunctions%2F-958903616)(): [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html)

[decodeDoubleElement](index.html#981418891%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [decodeDoubleElement](index.html#981418891%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html)

[decodeElementIndex](decode-element-index.html)

Link copied to clipboard

open override fun [decodeElementIndex](decode-element-index.html)(descriptor: SerialDescriptor): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[decodeEnum](index.html#282610936%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [decodeEnum](index.html#282610936%2FFunctions%2F-958903616)(enumDescriptor: SerialDescriptor): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[decodeFloat](index.html#549278883%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [decodeFloat](index.html#549278883%2FFunctions%2F-958903616)(): [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html)

[decodeFloatElement](index.html#-1593052636%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [decodeFloatElement](index.html#-1593052636%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html)

[decodeInline](index.html#-1467422496%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [decodeInline](index.html#-1467422496%2FFunctions%2F-958903616)(descriptor: SerialDescriptor): Decoder

[decodeInlineElement](index.html#-744803901%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [decodeInlineElement](index.html#-744803901%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): Decoder

[decodeInt](index.html#-1754119440%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [decodeInt](index.html#-1754119440%2FFunctions%2F-958903616)(): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[decodeIntElement](index.html#1722943985%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [decodeIntElement](index.html#1722943985%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[decodeLong](decode-long.html)

Link copied to clipboard

open override fun [decodeLong](decode-long.html)(): [Long](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-long/index.html)

[decodeLongElement](index.html#1919548480%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [decodeLongElement](index.html#1919548480%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Long](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-long/index.html)

[decodeNotNullMark](index.html#-1122349320%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [decodeNotNullMark](index.html#-1122349320%2FFunctions%2F-958903616)(): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[decodeNull](index.html#1090396180%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [decodeNull](index.html#1090396180%2FFunctions%2F-958903616)(): [Nothing](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-nothing/index.html)?

[decodeNullableSerializableElement](index.html#688572507%2FFunctions%2F-958903616)

Link copied to clipboard

override fun <[T](index.html#688572507%2FFunctions%2F-958903616) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)> [decodeNullableSerializableElement](index.html#688572507%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), deserializer: DeserializationStrategy<[T](index.html#688572507%2FFunctions%2F-958903616)?>, previousValue: [T](index.html#688572507%2FFunctions%2F-958903616)?): [T](index.html#688572507%2FFunctions%2F-958903616)?

[decodeNullableSerializableValue](index.html#-1990472531%2FFunctions%2F-958903616)

Link copied to clipboard

open fun <[T](index.html#-1990472531%2FFunctions%2F-958903616) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)> [decodeNullableSerializableValue](index.html#-1990472531%2FFunctions%2F-958903616)(deserializer: DeserializationStrategy<[T](index.html#-1990472531%2FFunctions%2F-958903616)?>): [T](index.html#-1990472531%2FFunctions%2F-958903616)?

[decodeSequentially](decode-sequentially.html)

Link copied to clipboard

open override fun [decodeSequentially](decode-sequentially.html)(): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[decodeSerializableElement](index.html#-197381303%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun <[T](index.html#-197381303%2FFunctions%2F-958903616)> [decodeSerializableElement](index.html#-197381303%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), deserializer: DeserializationStrategy<[T](index.html#-197381303%2FFunctions%2F-958903616)>, previousValue: [T](index.html#-197381303%2FFunctions%2F-958903616)?): [T](index.html#-197381303%2FFunctions%2F-958903616)

[decodeSerializableValue](index.html#1910178398%2FFunctions%2F-958903616)

Link copied to clipboard

open fun <[T](index.html#1910178398%2FFunctions%2F-958903616)> [decodeSerializableValue](index.html#1910178398%2FFunctions%2F-958903616)(deserializer: DeserializationStrategy<[T](index.html#1910178398%2FFunctions%2F-958903616)>, previousValue: [T](index.html#1910178398%2FFunctions%2F-958903616)?): [T](index.html#1910178398%2FFunctions%2F-958903616)

open fun <[T](index.html#-815868476%2FFunctions%2F-958903616)> [decodeSerializableValue](index.html#-815868476%2FFunctions%2F-958903616)(deserializer: DeserializationStrategy<[T](index.html#-815868476%2FFunctions%2F-958903616)>): [T](index.html#-815868476%2FFunctions%2F-958903616)

[decodeShort](index.html#1386518147%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [decodeShort](index.html#1386518147%2FFunctions%2F-958903616)(): [Short](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-short/index.html)

[decodeShortElement](index.html#-1405074428%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [decodeShortElement](index.html#-1405074428%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Short](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-short/index.html)

[decodeString](index.html#-35549878%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [decodeString](index.html#-35549878%2FFunctions%2F-958903616)(): [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)

[decodeStringElement](index.html#1875429195%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [decodeStringElement](index.html#1875429195%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)

[decodeValue](index.html#-247490770%2FFunctions%2F-958903616)

Link copied to clipboard

open fun [decodeValue](index.html#-247490770%2FFunctions%2F-958903616)(): [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)

[endStructure](index.html#-1401965681%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [endStructure](index.html#-1401965681%2FFunctions%2F-958903616)(descriptor: SerialDescriptor)