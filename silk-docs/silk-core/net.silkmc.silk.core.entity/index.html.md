[silk-core](../index.html)/net.silkmc.silk.core.entity

# Package-level declarations

General extensions for entities

FunctionsProperties

## Properties

[blockPos](block-pos.html)

Link copied to clipboard

val Entity.[blockPos](block-pos.html): BlockPos

Shortcut property accessor for Entity.blockPosition.

[directionVector](direction-vector.html)

Link copied to clipboard

val Entity.[directionVector](direction-vector.html): Vec3

Returns a unit-vector pointing in the direction the entity is looking.

[pos](pos.html)

Link copied to clipboard

val Entity.[pos](pos.html): Vec3

Shortcut property accessor for Entity.position.

[posUnder](pos-under.html)

Link copied to clipboard

val Entity.[posUnder](pos-under.html): BlockPos

Returns the pos under the entities "feet".

[serverWorld](server-world.html)

Link copied to clipboard

val ServerPlayer.[serverWorld](server-world.html): ServerLevel

Shortcut property accessor for ServerPlayer.level.

[touchedBlock](touched-block.html)

Link copied to clipboard

val Entity.[touchedBlock](touched-block.html): [BlockInfo](../net.silkmc.silk.core.world.block/-block-info/index.html)

Returns an instance of [BlockInfo](../net.silkmc.silk.core.world.block/-block-info/index.html) of the block the entity is currently standing on or swimming in, else it will be the [BlockInfo](../net.silkmc.silk.core.world.block/-block-info/index.html) of air - use [touchedBlockNoAir](touched-block-no-air.html) if you don't need any info about air.

[touchedBlockNoAir](touched-block-no-air.html)

Link copied to clipboard

val Entity.[touchedBlockNoAir](touched-block-no-air.html): <Error class: unknown class>

Does the same as [touchedBlock](touched-block.html), but returns null if the block is air.

[world](world.html)

Link copied to clipboard

val Entity.[world](world.html): Level

Shortcut property accessor for Entity.level.

## Functions

[changePos](change-pos.html)

Link copied to clipboard

fun Entity.[changePos](change-pos.html)(x: [Number](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-number/index.html) = this.position().x, y: [Number](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-number/index.html) = this.position().y, z: [Number](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-number/index.html) = this.position().z, world: ServerLevel? = null, yaw: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html)? = null, pitch: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html)? = null)

Correctly handles teleports for all kinds of entities. Differentiates between ServerPlayer, LivingEntity and Entity and calls the correct function for each of them. Handles ServerLevel and direction changes.

[executeCommand](execute-command.html)

Link copied to clipboard

fun Player.[executeCommand](execute-command.html)(command: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html))

Executes the given [command](execute-command.html) for this player.

[markVelocityDirty](mark-velocity-dirty.html)

Link copied to clipboard

fun Entity.[markVelocityDirty](mark-velocity-dirty.html)()

Schedules all necessary updates. Packets will be sent to the players to inform them about the new velocity.

[modifyVelocity](modify-velocity.html)

Link copied to clipboard

inline fun Entity.[modifyVelocity](modify-velocity.html)(block: (Vec3) -> Vec3)

Changes the velocity of this Entity using the given mutation logic in [block](modify-velocity.html). After that, [markVelocityDirty](mark-velocity-dirty.html) is called.

fun Entity.[modifyVelocity](modify-velocity.html)(vec: Vec3)

Sets the Entitys velocity to [vec](modify-velocity.html) and calls [markVelocityDirty](mark-velocity-dirty.html).

fun Entity.[modifyVelocity](modify-velocity.html)(x: [Number](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-number/index.html) = 0.0, y: [Number](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-number/index.html) = 0.0, z: [Number](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-number/index.html) = 0.0, add: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = true)

Changes the velocity of this Entity and calls [markVelocityDirty](mark-velocity-dirty.html).