[silk-commands](../../index.html)/[net.silkmc.silk.commands](../index.html)/RegistrableCommand

# RegistrableCommand

class [RegistrableCommand](index.html)<[Source](index.html) : SharedSuggestionProvider>(val commandBuilder: [LiteralCommandBuilder](../-literal-command-builder/index.html)<[Source](index.html)>)([source](https://github.com/SilkMC/silk/tree/main/silk-commands/src/main/kotlin/net/silkmc/silk/commands/CommandBuilder.kt#L518))

A wrapper around mutable command builders, which makes sure they don't get mutated anymore and can be registered.

MembersMembers & Extensions

## Constructors

[RegistrableCommand](-registrable-command.html)

Link copied to clipboard

constructor(commandBuilder: [LiteralCommandBuilder](../-literal-command-builder/index.html)<[Source](index.html)>)

## Properties

[commandBuilder](command-builder.html)

Link copied to clipboard

val [commandBuilder](command-builder.html): [LiteralCommandBuilder](../-literal-command-builder/index.html)<[Source](index.html)>

## Functions

[register](../../net.silkmc.silk.commands.registration/register.html)

Link copied to clipboard

fun [RegistrableCommand](index.html)<[ClientCommandSourceStack](../-client-command-source-stack/index.html)>.[register](../../net.silkmc.silk.commands.registration/register.html)()

[setupRegistrationCallback](../../net.silkmc.silk.commands.registration/setup-registration-callback.html)

Link copied to clipboard

@Environment(value = EnvType.CLIENT)

@[JvmName](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.jvm/-jvm-name/index.html)(name = "setupRegistrationCallbackClient")

fun [RegistrableCommand](index.html)<[ClientCommandSourceStack](../-client-command-source-stack/index.html)>.[setupRegistrationCallback](../../net.silkmc.silk.commands.registration/setup-registration-callback.html)()

Register this command (client-side).

fun [RegistrableCommand](index.html)<CommandSourceStack>.[setupRegistrationCallback](../../net.silkmc.silk.commands.registration/setup-registration-callback.html)()

Set up a callback which automatically registers this command on server startup.