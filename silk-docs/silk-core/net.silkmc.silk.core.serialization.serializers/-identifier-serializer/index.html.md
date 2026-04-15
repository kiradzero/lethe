[silk-core](../../index.html)/[net.silkmc.silk.core.serialization.serializers](../index.html)/IdentifierSerializer

# IdentifierSerializer

class [IdentifierSerializer](index.html) : [SilkSerializer](../../net.silkmc.silk.core.serialization/-silk-serializer/index.html)<Identifier> ([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/serialization/serializers/IdentifierSerializer.kt#L8))

Members

## Constructors

[IdentifierSerializer](-identifier-serializer.html)

Link copied to clipboard

constructor()

## Properties

[descriptor](../../net.silkmc.silk.core.serialization/-silk-serializer/descriptor.html)

Link copied to clipboard

open override val [descriptor](../../net.silkmc.silk.core.serialization/-silk-serializer/descriptor.html): <Error class: unknown class>

[descriptorName](../../net.silkmc.silk.core.serialization/-silk-serializer/descriptor-name.html)

Link copied to clipboard

val [descriptorName](../../net.silkmc.silk.core.serialization/-silk-serializer/descriptor-name.html): <Error class: unknown class>

[primitiveKind](../../net.silkmc.silk.core.serialization/-silk-serializer/primitive-kind.html)

Link copied to clipboard

val [primitiveKind](../../net.silkmc.silk.core.serialization/-silk-serializer/primitive-kind.html): PrimitiveKind

## Functions

[deserialize](deserialize.html)

Link copied to clipboard

open override fun [deserialize](deserialize.html)(decoder: Decoder): Identifier

[serialize](serialize.html)

Link copied to clipboard

open override fun [serialize](serialize.html)(encoder: Encoder, value: Identifier)