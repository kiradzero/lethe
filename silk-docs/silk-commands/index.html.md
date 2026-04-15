# silk-commands

A command DSL, built on top of Brigadier - the idea of this DSL is to bring the Kotlin builder style to Brigadier. This DSL does not hide vanilla Brigadier from you.

### Dependency

```
modImplementation("net.silkmc:silk-commands:1.11.5")
```

Content copied to clipboard

## Usage

You first have to create a command instance using the [command](net.silkmc.silk.commands/command.html) or [clientCommand](net.silkmc.silk.commands/client-command.html) function.   
 Have a look at the `commands` package below for more information.

After that, you can register that command instance.   
 Have a look at the `commands.registration` package below to see if you have to do it manually, and if yes, how.

## Packages

[net.silkmc.silk.commands](net.silkmc.silk.commands/index.html)

Link copied to clipboard

jvm

Contains all command builder functions

[net.silkmc.silk.commands.event](net.silkmc.silk.commands.event/index.html)

Link copied to clipboard

jvm

[net.silkmc.silk.commands.registration](net.silkmc.silk.commands.registration/index.html)

Link copied to clipboard

jvm

Utilities for command registration