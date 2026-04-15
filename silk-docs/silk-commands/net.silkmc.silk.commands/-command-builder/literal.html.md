[silk-commands](../../index.html)/[net.silkmc.silk.commands](../index.html)/[CommandBuilder](index.html)/literal

# literal

inline fun [literal](literal.html)(name: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), builder: [LiteralCommandBuilder](../-literal-command-builder/index.html)<[Source](index.html)>.() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html) = {}): <Error class: unknown class>([source](https://github.com/SilkMC/silk/tree/main/silk-commands/src/main/kotlin/net/silkmc/silk/commands/CommandBuilder.kt#L140))

Adds a new subcommand / literal to this command.

possible usage:

```
command("mycommand") {  
    literal("subcommand") {  
        // the body of the subcommand  
    }  
}
```

Content copied to clipboard

#### Parameters

name

the name of the subcommand