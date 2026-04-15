[silk-commands](../../../index.html)/[net.silkmc.silk.commands.event](../../index.html)/[CommandEvents](../index.html)/RegisterEvent

# RegisterEvent

class [RegisterEvent](index.html)(val dispatcher: CommandDispatcher<CommandSourceStack>, val context: CommandBuildContext, val selection: Commands.CommandSelection)([source](https://github.com/SilkMC/silk/tree/main/silk-commands/src/main/kotlin/net/silkmc/silk/commands/event/CommandEvents.kt#L21))

Members

## Constructors

[RegisterEvent](-register-event.html)

Link copied to clipboard

constructor(dispatcher: CommandDispatcher<CommandSourceStack>, context: CommandBuildContext, selection: Commands.CommandSelection)

## Properties

[context](context.html)

Link copied to clipboard

val [context](context.html): CommandBuildContext

[dispatcher](dispatcher.html)

Link copied to clipboard

val [dispatcher](dispatcher.html): CommandDispatcher<CommandSourceStack>

[selection](selection.html)

Link copied to clipboard

val [selection](selection.html): Commands.CommandSelection