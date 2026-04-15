[silk-commands](../index.html)/net.silkmc.silk.commands.registration

# Package-level declarations

Utilities for command registration

## Command registration

### Automatic registration (Recommended)

Commands created using the [command](../net.silkmc.silk.commands/command.html) or [clientCommand](../net.silkmc.silk.commands/client-command.html) builder function **will be registered automatically** if called during initialization of your mod.

Note: this is only the case if the `register` parameter is set to `true`, which is the default

#### Example for automatic registration

First create the command somewhere

```
val myCommand = command("mycommand") { }
```

Content copied to clipboard

If this value will be initialized during the startup phase of your mod, you are done.

*Otherwise*, you can register the command by mentioning it in the entrypoint of your mod

```
fun init() {  
    myCommand // not needed, if the value is initialized anyways  
}
```

Content copied to clipboard

### Manual registration

If you need to register it manually, call the [setupRegistrationCallback](setup-registration-callback.html) (server-side) or [register](register.html) (client-side) function by yourself.

#### Example for manual registration

First create the command somewhere

```
// note that register is set to false  
val myCommand = command("mycommand", register = false) { }
```

Content copied to clipboard

After that, you can register the command by manually calling the registration function

```
fun init() {  
    myCommand.setupRegistrationCallback()  
}
```

Content copied to clipboard

Functions

## Functions

[register](register.html)

Link copied to clipboard

fun LiteralArgumentBuilder<[ClientCommandSourceStack](../net.silkmc.silk.commands/-client-command-source-stack/index.html)>.[register](register.html)()

fun [RegistrableCommand](../net.silkmc.silk.commands/-registrable-command/index.html)<[ClientCommandSourceStack](../net.silkmc.silk.commands/-client-command-source-stack/index.html)>.[register](register.html)()

[setupRegistrationCallback](setup-registration-callback.html)

Link copied to clipboard

@Environment(value = EnvType.CLIENT)

@[JvmName](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.jvm/-jvm-name/index.html)(name = "setupRegistrationCallbackClient")

fun LiteralArgumentBuilder<[ClientCommandSourceStack](../net.silkmc.silk.commands/-client-command-source-stack/index.html)>.[setupRegistrationCallback](setup-registration-callback.html)()

  

fun LiteralArgumentBuilder<CommandSourceStack>.[setupRegistrationCallback](setup-registration-callback.html)()

fun [RegistrableCommand](../net.silkmc.silk.commands/-registrable-command/index.html)<CommandSourceStack>.[setupRegistrationCallback](setup-registration-callback.html)()

Set up a callback which automatically registers this command on server startup.

@Environment(value = EnvType.CLIENT)

@[JvmName](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.jvm/-jvm-name/index.html)(name = "setupRegistrationCallbackClient")

fun [RegistrableCommand](../net.silkmc.silk.commands/-registrable-command/index.html)<[ClientCommandSourceStack](../net.silkmc.silk.commands/-client-command-source-stack/index.html)>.[setupRegistrationCallback](setup-registration-callback.html)()

Register this command (client-side).