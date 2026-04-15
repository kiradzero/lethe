[silk-nbt](../../index.html)/[net.silkmc.silk.nbt.serialization.decoder](../index.html)/NbtTagDecoder

# NbtTagDecoder

@ExperimentalSerializationApi

abstract class [NbtTagDecoder](index.html)(nbt: [Nbt](../../net.silkmc.silk.nbt.serialization/-nbt/index.html)) : AbstractDecoder([source](https://github.com/SilkMC/silk/tree/main/silk-nbt/src/main/kotlin/net/silkmc/silk/nbt/serialization/decoder/Tag.kt#L19))

#### Inheritors

[NbtRootDecoder](../-nbt-root-decoder/index.html)

[NbtCompoundDecoder](../-nbt-compound-decoder/index.html)

[NbtListDecoder](../-nbt-list-decoder/index.html)

Members

## Constructors

[NbtTagDecoder](-nbt-tag-decoder.html)

Link copied to clipboard

constructor(nbt: [Nbt](../../net.silkmc.silk.nbt.serialization/-nbt/index.html))

## Properties

[serializersModule](serializers-module.html)

Link copied to clipboard

open override val [serializersModule](serializers-module.html): SerializersModule

## Functions

[beginStructure](begin-structure.html)

Link copied to clipboard

open override fun [beginStructure](begin-structure.html)(descriptor: SerialDescriptor): CompositeDecoder

[decodeBoolean](decode-boolean.html)

Link copied to clipboard

open override fun [decodeBoolean](decode-boolean.html)(): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[decodeBooleanElement](../-nbt-long-array-decoder/index.html#1154532184%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [decodeBooleanElement](../-nbt-long-array-decoder/index.html#1154532184%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[decodeByte](decode-byte.html)

Link copied to clipboard

open override fun [decodeByte](decode-byte.html)(): [Byte](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-byte/index.html)

[decodeByteElement](../-nbt-long-array-decoder/index.html#-1401365196%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [decodeByteElement](../-nbt-long-array-decoder/index.html#-1401365196%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Byte](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-byte/index.html)

[decodeChar](decode-char.html)

Link copied to clipboard

open override fun [decodeChar](decode-char.html)(): [Char](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-char/index.html)

[decodeCharElement](../-nbt-long-array-decoder/index.html#-2095209050%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [decodeCharElement](../-nbt-long-array-decoder/index.html#-2095209050%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Char](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-char/index.html)

[decodeCollectionSize](../-nbt-root-decoder/index.html#-1090755613%2FFunctions%2F-958903616)

Link copied to clipboard

open fun [decodeCollectionSize](../-nbt-root-decoder/index.html#-1090755613%2FFunctions%2F-958903616)(descriptor: SerialDescriptor): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[decodeDouble](decode-double.html)

Link copied to clipboard

open override fun [decodeDouble](decode-double.html)(): [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html)

[decodeDoubleElement](../-nbt-long-array-decoder/index.html#981418891%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [decodeDoubleElement](../-nbt-long-array-decoder/index.html#981418891%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html)

[decodeElementIndex](index.html#374281676%2FFunctions%2F-958903616)

Link copied to clipboard

abstract fun [decodeElementIndex](index.html#374281676%2FFunctions%2F-958903616)(descriptor: SerialDescriptor): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[decodeEnum](decode-enum.html)

Link copied to clipboard

open override fun [decodeEnum](decode-enum.html)(enumDescriptor: SerialDescriptor): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[decodeFloat](decode-float.html)

Link copied to clipboard

open override fun [decodeFloat](decode-float.html)(): [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html)

[decodeFloatElement](../-nbt-long-array-decoder/index.html#-1593052636%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [decodeFloatElement](../-nbt-long-array-decoder/index.html#-1593052636%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html)

[decodeInline](../-nbt-long-array-decoder/index.html#-1467422496%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [decodeInline](../-nbt-long-array-decoder/index.html#-1467422496%2FFunctions%2F-958903616)(descriptor: SerialDescriptor): Decoder

[decodeInlineElement](../-nbt-long-array-decoder/index.html#-744803901%2FFunctions%2F-958903616)

Link copied to clipboard

open override fun [decodeInlineElement](../-nbt-long-array-decoder/index.html#-744803901%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): Decoder

[decodeInt](decode-int.html)

Link copied to clipboard

open override fun [decodeInt](decode-int.html)(): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[decodeIntElement](../-nbt-long-array-decoder/index.html#1722943985%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [decodeIntElement](../-nbt-long-array-decoder/index.html#1722943985%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[decodeLong](decode-long.html)

Link copied to clipboard

open override fun [decodeLong](decode-long.html)(): [Long](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-long/index.html)

[decodeLongElement](../-nbt-long-array-decoder/index.html#1919548480%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [decodeLongElement](../-nbt-long-array-decoder/index.html#1919548480%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Long](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-long/index.html)

[decodeNotNullMark](decode-not-null-mark.html)

Link copied to clipboard

open override fun [decodeNotNullMark](decode-not-null-mark.html)(): <Error class: unknown class>

[decodeNull](decode-null.html)

Link copied to clipboard

open override fun [decodeNull](decode-null.html)(): [Nothing](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-nothing/index.html)?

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

open override fun <[T](decode-serializable-value.html)> [decodeSerializableValue](decode-serializable-value.html)(deserializer: DeserializationStrategy<[T](decode-serializable-value.html)>): [T](decode-serializable-value.html)

[decodeShort](decode-short.html)

Link copied to clipboard

open override fun [decodeShort](decode-short.html)(): [Short](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-short/index.html)

[decodeShortElement](../-nbt-long-array-decoder/index.html#-1405074428%2FFunctions%2F-958903616)

Link copied to clipboard

override fun [decodeShortElement](../-nbt-long-array-decoder/index.html#-1405074428%2FFunctions%2F-958903616)(descriptor: SerialDescriptor, index: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Short](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-short/index.html)

[decodeString](decode-string.html)

Link copied to clipboard

open override fun [decodeString](decode-string.html)(): [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)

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

abstract fun [next](next.html)(): Tag