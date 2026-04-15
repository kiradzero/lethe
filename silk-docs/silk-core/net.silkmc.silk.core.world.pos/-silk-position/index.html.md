[silk-core](../../index.html)/[net.silkmc.silk.core.world.pos](../index.html)/SilkPosition

# SilkPosition

@Serializable

data class [SilkPosition](index.html)(val x: [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html) = 0.0, val y: [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html) = 0.0, val z: [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html) = 0.0, val worldIdentifier: Identifier? = null, val pitch: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html) = 0.0f, val yaw: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html) = 0.0f)([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/world/pos/SilkPosition.kt#L36))

A class which can be initialized with all kinds of positions and has the ability to convert them to nearly every other kind of position.

Additionally, this class is serializable.

Members

## Constructors

[SilkPosition](-silk-position.html)

Link copied to clipboard

constructor(blockPos: BlockPos, worldIdentifier: Identifier? = null, pitch: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html) = 0.0f, yaw: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html) = 0.0f)

constructor(vec3i: Vec3i, worldIdentifier: Identifier? = null, pitch: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html) = 0.0f, yaw: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html) = 0.0f)

constructor(vec3f: Vector3f, worldIdentifier: Identifier? = null, pitch: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html) = 0.0f, yaw: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html) = 0.0f)

constructor(vec3d: Vec3, worldIdentifier: Identifier? = null, pitch: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html) = 0.0f, yaw: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html) = 0.0f)

constructor(entity: Entity)

constructor(chunkPos: ChunkPos, worldIdentifier: Identifier? = null, pitch: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html) = 0.0f, yaw: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html) = 0.0f)

constructor(chunkSectionPos: SectionPos, worldIdentifier: Identifier? = null, pitch: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html) = 0.0f, yaw: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html) = 0.0f)

constructor(x: [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html) = 0.0, y: [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html) = 0.0, z: [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html) = 0.0, worldIdentifier: Identifier? = null, pitch: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html) = 0.0f, yaw: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html) = 0.0f)

## Properties

[blockPos](block-pos.html)

Link copied to clipboard

val [blockPos](block-pos.html): BlockPos

[chunkPos](chunk-pos.html)

Link copied to clipboard

val [chunkPos](chunk-pos.html): ChunkPos

[chunkSectionPos](chunk-section-pos.html)

Link copied to clipboard

val [chunkSectionPos](chunk-section-pos.html): SectionPos

[pitch](pitch.html)

Link copied to clipboard

val [pitch](pitch.html): [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html) = 0.0f

[posInChunk](pos-in-chunk.html)

Link copied to clipboard

val [posInChunk](pos-in-chunk.html): [PosInChunk](../-pos-in-chunk/index.html)

[roundedBlockPos](rounded-block-pos.html)

Link copied to clipboard

val [roundedBlockPos](rounded-block-pos.html): BlockPos

[vec3d](vec3d.html)

Link copied to clipboard

val [vec3d](vec3d.html): Vec3

[vec3f](vec3f.html)

Link copied to clipboard

val [vec3f](vec3f.html): Vector3f

[vec3i](vec3i.html)

Link copied to clipboard

val [vec3i](vec3i.html): Vec3i

[world](world.html)

Link copied to clipboard

val [world](world.html): Level?

[worldIdentifier](world-identifier.html)

Link copied to clipboard

@Serializable(with = [IdentifierSerializer::class](../../net.silkmc.silk.core.serialization.serializers/-identifier-serializer/index.html))

val [worldIdentifier](world-identifier.html): Identifier? = null

[worldKey](world-key.html)

Link copied to clipboard

val [worldKey](world-key.html): ResourceKey<Level>?

[x](x.html)

Link copied to clipboard

val [x](x.html): [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html) = 0.0

[y](y.html)

Link copied to clipboard

val [y](y.html): [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html) = 0.0

[yaw](yaw.html)

Link copied to clipboard

val [yaw](yaw.html): [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html) = 0.0f

[z](z.html)

Link copied to clipboard

val [z](z.html): [Double](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-double/index.html) = 0.0