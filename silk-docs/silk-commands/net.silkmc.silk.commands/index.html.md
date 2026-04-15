[silk-commands](../index.html)/net.silkmc.silk.commands

# Package-level declarations

Contains all command builder functions

## The command builder DSL

You can also [watch the YouTube Tutorial](https://youtu.be/KPAw8mxwskQ).

### Create a new command

You can create a new command using the [command](command.html) or [clientCommand](client-command.html) function.

```
command("mycommand") {  
    // the command builder body  
}
```

Content copied to clipboard

### Define execution logic

You can use the [runs](-command-builder/runs.html) function.

```
command("mycommand") {  
    runs {  
        // inside the command handler  
    }  
}
```

Content copied to clipboard

[runsAsync](-command-builder/runs-async.html) is an alternative for `runs` and launches the command handler in an async coroutine.

#### The command execution context

The `CommandContext` is passed in to runs as `this`. The most useful value of the context is `source`, which allows you to get information about the caller of the command.

```
runs {  
    val caller = source.player  
}
```

Content copied to clipboard

Note: the above snippet also validates if it really was a player who called this command, you don't have to do this manually

### Add subcommands (literals) to the command

Subcommands can be easily added using the [literal](-command-builder/literal.html) function.

```
command("mycommand") {  
    literal("subcommand") {  
        // the subcommand builder body  
    }  
}
```

Content copied to clipboard

#### Even more nesting

Maybe you now start to see the concept here, all builder functions inside the command builder can be infinitely nested:

```
command("mycommand") {  
    literal("subcommand") {  
        literal("megasubcommand") {  
            // the subcommand builder body  
        }  
    }  
}
```

Content copied to clipboard

#### Using the runs function for subcommands

You can use the runs function in the same way is it is done with the root command (see above). Additionally, a shorter syntax making use of infix functions is also available to you.

```
literal("subcommand") {  
    runs { }  
}  
  
// OR even shorter (if you don't need anything else other than runs)  
  
literal("subcommand") runs { }
```

Content copied to clipboard

### Add arguments

Arguments can be added using one of the [argument](-command-builder/argument.html) functions.

#### Define an argument

For all arguments you have to specify the argument name, which will be displayed to the player as a tooltip above the command prompt if it is not blocked by suggestions.

##### Reified argument type

For all [Kotlin basic types](https://kotlinlang.org/docs/basic-types.html) (except arrays) and a few common Minecraft classes (e.g. net.minecraft.util.Identifier) the argument types are predefined, and you can just pass them as `reified T` to the `argument` function.

```
argument<String>("myargument")
```

Content copied to clipboard

##### Brigadier argument types

This variant of the argument function allows you to specify the argument type in the classical Brigadier way.

```
argument("myargument", StringArgumentType.string())
```

Content copied to clipboard

##### Custom parser, which deserializes the string to your type

If there exists no argument type for your use case, you could implement a custom parser, which converts the user input to the given type `T`

```
argument("testarg", { it.readString() })
```

Content copied to clipboard

#### Using the runs function for arguments

You can use the runs function in the same way is it is done with the root command (see above).

##### Get the argument value inside `runs`

The recommended way to resolve the value of the argument is the following:

```
argument<String>("mystringarg") { stringArg ->  
    runs {  
        source.player.sendText(stringArg())  
    }  
}
```

Content copied to clipboard

So, what is happening here? You are getting a function passed in by the [argument](-command-builder/argument.html) function as `it`, but you can rename it to whatever you want (in this case "stringArg").

This "stringArg" function is only callable in the context of [runs](-command-builder/runs.html) or [runsAsync](-command-builder/runs-async.html), where it will return the current value of the argument, entered by the user.

### Suggestions

#### For subcommands

Subcommands will be suggested automatically.

#### Add argument value suggestions

You can use one the many suggest functions to suggest argument values: [suggestSingle](-argument-command-builder/suggest-single.html) , [suggestSingleWithTooltip](-argument-command-builder/suggest-single-with-tooltip.html) , [suggestSingleSuspending](-argument-command-builder/suggest-single-suspending.html) , [suggestSingleWithTooltipSuspending](-argument-command-builder/suggest-single-with-tooltip-suspending.html) , [suggestList](-argument-command-builder/suggest-list.html) , [suggestListWithTooltips](-argument-command-builder/suggest-list-with-tooltips.html) , [suggestListSuspending](-argument-command-builder/suggest-list-suspending.html) , [suggestListWithTooltipsSuspending](-argument-command-builder/suggest-list-with-tooltips-suspending.html)

An example would be:

```
argument<String>("mystringargument") {  
    suggestList { listOf("Tom", "Apple", "Tiny Potato") }  
}
```

Content copied to clipboard

TypesFunctionsProperties

## Types

[ArgumentCommandBuilder](-argument-command-builder/index.html)

Link copied to clipboard

class [ArgumentCommandBuilder](-argument-command-builder/index.html)<[Source](-argument-command-builder/index.html) : SharedSuggestionProvider, [T](-argument-command-builder/index.html)>(name: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), typeProvider: (CommandBuildContext) -> ArgumentType<[T](-argument-command-builder/index.html)>) : [CommandBuilder](-command-builder/index.html)<[Source](-argument-command-builder/index.html), RequiredArgumentBuilder<[Source](-argument-command-builder/index.html), [T](-argument-command-builder/index.html)>, ArgumentCommandNode<[Source](-argument-command-builder/index.html), [T](-argument-command-builder/index.html)>>

[ArgumentResolver](-argument-resolver/index.html)

Link copied to clipboard

typealias [ArgumentResolver](-argument-resolver/index.html)<[S](-argument-resolver/index.html), [T](-argument-resolver/index.html)> = CommandContext<[S](-argument-resolver/index.html)>.() -> [T](-argument-resolver/index.html)

An argument resolver extracts the argument value out of the current CommandContext.

[BrigadierBuilder](-brigadier-builder/index.html)

Link copied to clipboard

typealias [BrigadierBuilder](-brigadier-builder/index.html)<[Builder](-brigadier-builder/index.html)> = [Builder](-brigadier-builder/index.html).(context: CommandBuildContext) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)

[ClientCommandSourceStack](-client-command-source-stack/index.html)

Link copied to clipboard

typealias [ClientCommandSourceStack](-client-command-source-stack/index.html) = ClientSuggestionProvider

[CommandBuilder](-command-builder/index.html)

Link copied to clipboard

abstract class [CommandBuilder](-command-builder/index.html)<[Source](-command-builder/index.html) : SharedSuggestionProvider, [Builder](-command-builder/index.html) : ArgumentBuilder<[Source](-command-builder/index.html), [Builder](-command-builder/index.html)>, [Node](-command-builder/index.html) : CommandNode<[Source](-command-builder/index.html)>>

[LiteralCommandBuilder](-literal-command-builder/index.html)

Link copied to clipboard

class [LiteralCommandBuilder](-literal-command-builder/index.html)<[Source](-literal-command-builder/index.html) : SharedSuggestionProvider>(name: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)) : [CommandBuilder](-command-builder/index.html)<[Source](-literal-command-builder/index.html), LiteralArgumentBuilder<[Source](-literal-command-builder/index.html)>, LiteralCommandNode<[Source](-literal-command-builder/index.html)>>

[PermissionLevel](-permission-level/index.html)

Link copied to clipboard

enum [PermissionLevel](-permission-level/index.html) : [Enum](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-enum/index.html)<[PermissionLevel](-permission-level/index.html)>

An enum containing known permission levels. Information taken from [the Minecraft wiki](https://minecraft.fandom.com/wiki/Permission_level#Java_Edition)

[RegistrableCommand](-registrable-command/index.html)

Link copied to clipboard

class [RegistrableCommand](-registrable-command/index.html)<[Source](-registrable-command/index.html) : SharedSuggestionProvider>(val commandBuilder: [LiteralCommandBuilder](-literal-command-builder/index.html)<[Source](-registrable-command/index.html)>)

A wrapper around mutable command builders, which makes sure they don't get mutated anymore and can be registered.

[SimpleArgumentBuilder](-simple-argument-builder/index.html)

Link copied to clipboard

typealias [SimpleArgumentBuilder](-simple-argument-builder/index.html)<[Source](-simple-argument-builder/index.html), [T](-simple-argument-builder/index.html)> = [ArgumentCommandBuilder](-argument-command-builder/index.html)<[Source](-simple-argument-builder/index.html), [T](-simple-argument-builder/index.html)>.(argument: [ArgumentResolver](-argument-resolver/index.html)<[Source](-simple-argument-builder/index.html), [T](-simple-argument-builder/index.html)>) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)

The simple argument builder is a variant of an [ArgumentCommandBuilder](-argument-command-builder/index.html) lambda function that supports [ArgumentResolver](-argument-resolver/index.html) (passed as `it`).

## Properties

[connection](connection.html)

Link copied to clipboard

val [ClientCommandSourceStack](-client-command-source-stack/index.html).[connection](connection.html): ClientPacketListener

[level](level.html)

Link copied to clipboard

val [ClientCommandSourceStack](-client-command-source-stack/index.html).[level](level.html): ClientLevel

[minecraft](minecraft.html)

Link copied to clipboard

val [ClientCommandSourceStack](-client-command-source-stack/index.html).[minecraft](minecraft.html): Minecraft

[player](player.html)

Link copied to clipboard

val [ClientCommandSourceStack](-client-command-source-stack/index.html).[player](player.html): LocalPlayer

## Functions

[clientCommand](client-command.html)

Link copied to clipboard

@Environment(value = EnvType.CLIENT)

inline fun [clientCommand](client-command.html)(name: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), register: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = true, builder: [LiteralCommandBuilder](-literal-command-builder/index.html)<[ClientCommandSourceStack](-client-command-source-stack/index.html)>.() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html) = {}): [RegistrableCommand](-registrable-command/index.html)<[ClientCommandSourceStack](-client-command-source-stack/index.html)>

Creates a new client command. Opens a [LiteralCommandBuilder](-literal-command-builder/index.html). This command will work on the client, even if the player is connected to a third party server.

[command](command.html)

Link copied to clipboard

inline fun [command](command.html)(name: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), register: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = true, builder: [LiteralCommandBuilder](-literal-command-builder/index.html)<CommandSourceStack>.() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html) = {}): [RegistrableCommand](-registrable-command/index.html)<CommandSourceStack>

Creates a new command. Opens a [LiteralCommandBuilder](-literal-command-builder/index.html).

[sendFailure](send-failure.html)

Link copied to clipboard

fun [ClientCommandSourceStack](-client-command-source-stack/index.html).[sendFailure](send-failure.html)(message: Component)

[sendSuccess](send-success.html)

Link copied to clipboard

fun [ClientCommandSourceStack](-client-command-source-stack/index.html).[sendSuccess](send-success.html)(message: Component)