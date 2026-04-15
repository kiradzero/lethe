[silk-core](../index.html)/[net.silkmc.silk.core.entity](index.html)/modifyVelocity

# modifyVelocity

fun Entity.[modifyVelocity](modify-velocity.html)(x: [Number](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-number/index.html) = 0.0, y: [Number](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-number/index.html) = 0.0, z: [Number](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-number/index.html) = 0.0, add: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = true)([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/entity/MovementExtensions.kt#L62))

Changes the velocity of this Entity and calls [markVelocityDirty](mark-velocity-dirty.html).

#### Parameters

add

Whether the velocity should be added to the current one or not. Set this to false if you want to overwrite the previous velocity.

---

inline fun Entity.[modifyVelocity](modify-velocity.html)(block: (Vec3) -> Vec3)([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/entity/MovementExtensions.kt#L76))

Changes the velocity of this Entity using the given mutation logic in [block](modify-velocity.html). After that, [markVelocityDirty](mark-velocity-dirty.html) is called.

---

fun Entity.[modifyVelocity](modify-velocity.html)(vec: Vec3)([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/entity/MovementExtensions.kt#L84))

Sets the Entitys velocity to [vec](modify-velocity.html) and calls [markVelocityDirty](mark-velocity-dirty.html).