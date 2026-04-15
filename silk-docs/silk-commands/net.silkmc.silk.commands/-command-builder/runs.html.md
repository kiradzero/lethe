[silk-commands](../../index.html)/[net.silkmc.silk.commands](../index.html)/[CommandBuilder](index.html)/runs

# runs

infix inline fun [runs](runs.html)(crossinline block: CommandContext<[Source](index.html)>.() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)): <Error class: unknown class>([source](https://github.com/SilkMC/silk/tree/main/silk-commands/src/main/kotlin/net/silkmc/silk/commands/CommandBuilder.kt#L83))

Adds execution logic to this command. The place where this function is called matters, as this defines for which path in the command tree this executor should be called.

possible usage:

```
command("mycommand") {  
    // defining runs in the body:  
    runs { }  
  
    // calling runs as an infix function directly after literal or argument:  
    literal("subcommand") runs { }  
}
```

Content copied to clipboard

Note that this function will always return 1 as the exit code.

#### See also

ArgumentBuilder.executes