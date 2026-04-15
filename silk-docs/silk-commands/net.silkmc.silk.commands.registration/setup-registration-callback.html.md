[silk-commands](../index.html)/[net.silkmc.silk.commands.registration](index.html)/setupRegistrationCallback

# setupRegistrationCallback

fun LiteralArgumentBuilder<CommandSourceStack>.[setupRegistrationCallback](setup-registration-callback.html)()([source](https://github.com/SilkMC/silk/tree/main/silk-commands/src/main/kotlin/net/silkmc/silk/commands/registration/CommandRegistration.kt#L15))

fun [RegistrableCommand](../net.silkmc.silk.commands/-registrable-command/index.html)<CommandSourceStack>.[setupRegistrationCallback](setup-registration-callback.html)()([source](https://github.com/SilkMC/silk/tree/main/silk-commands/src/main/kotlin/net/silkmc/silk/commands/registration/CommandRegistration.kt#L24))

Set up a callback which automatically registers this command on server startup.

---

@Environment(value = EnvType.CLIENT)

@[JvmName](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.jvm/-jvm-name/index.html)(name = "setupRegistrationCallbackClient")

fun LiteralArgumentBuilder<[ClientCommandSourceStack](../net.silkmc.silk.commands/-client-command-source-stack/index.html)>.[setupRegistrationCallback](setup-registration-callback.html)()([source](https://github.com/SilkMC/silk/tree/main/silk-commands/src/main/kotlin/net/silkmc/silk/commands/registration/CommandRegistration.kt#L34))

  

---

@Environment(value = EnvType.CLIENT)

@[JvmName](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.jvm/-jvm-name/index.html)(name = "setupRegistrationCallbackClient")

fun [RegistrableCommand](../net.silkmc.silk.commands/-registrable-command/index.html)<[ClientCommandSourceStack](../net.silkmc.silk.commands/-client-command-source-stack/index.html)>.[setupRegistrationCallback](setup-registration-callback.html)()([source](https://github.com/SilkMC/silk/tree/main/silk-commands/src/main/kotlin/net/silkmc/silk/commands/registration/CommandRegistration.kt#L45))

Register this command (client-side).