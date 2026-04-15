[silk-core](../../index.html)/[net.silkmc.silk.core.serialization](../index.html)/SilkSerializer

# SilkSerializer

abstract class [SilkSerializer](index.html)<[T](index.html)>(val primitiveKind: PrimitiveKind = PrimitiveKind.STRING) : KSerializer<[T](index.html)> ([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/serialization/SilkSerializer.kt#L7))

#### Inheritors

[IdentifierSerializer](../../net.silkmc.silk.core.serialization.serializers/-identifier-serializer/index.html)

Members

## Constructors

[SilkSerializer](-silk-serializer.html)

Link copied to clipboard

constructor(primitiveKind: PrimitiveKind = PrimitiveKind.STRING)

## Properties

[descriptor](descriptor.html)

Link copied to clipboard

open override val [descriptor](descriptor.html): <Error class: unknown class>

[descriptorName](descriptor-name.html)

Link copied to clipboard

val [descriptorName](descriptor-name.html): <Error class: unknown class>

[primitiveKind](primitive-kind.html)

Link copied to clipboard

val [primitiveKind](primitive-kind.html): PrimitiveKind

## Functions

[deserialize](index.html#1776074307%2FFunctions%2F1209998627)

Link copied to clipboard

abstract fun [deserialize](index.html#1776074307%2FFunctions%2F1209998627)(decoder: Decoder): [T](index.html)

[serialize](index.html#-2007498744%2FFunctions%2F1209998627)

Link copied to clipboard

abstract fun [serialize](index.html#-2007498744%2FFunctions%2F1209998627)(encoder: Encoder, value: [T](index.html))