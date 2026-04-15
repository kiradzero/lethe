[silk-game](../index.html)/net.silkmc.silk.game.sideboard

# Package-level declarations

A sideboard builder (displayed using scoreboards), supporting boards with changing content. The sideboard can be displayed to a selection of players.

## Sideboard management

### Creating a sideboard

Use the top-level [sideboard](sideboard.html) function.

```
val mySideboard = sideboard("My Sideboard".literal) {  
    // build your sideboard here  
}
```

Content copied to clipboard

### Display sideboard to a player

To show the sideboard to a player, you can simply use the [displayToPlayer](-sideboard/display-to-player.html) function.

```
mySideboard.displayToPlayer(player)
```

Content copied to clipboard

To remove a sideboard for a player, just call [hideFromPlayer](-sideboard/hide-from-player.html).

## Sideboard builder

### Basic text line

```
val mySideboard = sideboard("My Sideboard".literal) {  
    line("Hey, this is".literal)  
    line("my cool board!".literal)  
    emptyLine()  
    line(literalText("colors work as well!") {  
        color = 0xFF9658  
    })  
}
```

Content copied to clipboard

See [line](-sideboard-builder/line.html) and [emptyLine](-sideboard-builder/empty-line.html).

### Updatable line

You can create an [updatable line](-sideboard-line/-updatable/index.html) as a normal value everywhere

```
val updatableLine = SideboardLine.Updatable()  
// or optionally pass an initial value  
val updatableLine = SideboardLine.Updatable(initial = "Nothing here".literal)
```

Content copied to clipboard

and then use it in a sideboard builder

```
val mySideboard = sideboard("My Sideboard".literal) {  
    line("The following line".literal)  
    line("is updatable:".literal)  
    line(updatableLine)  
}
```

Content copied to clipboard

To change the value of that updatable line, just call either [launchUpdate](-sideboard-line/-updatable/launch-update.html) or if you are already in a suspending context just call [update](-sideboard-line/-updatable/update.html).

```
updatableLine.update("New line content!".literal)
```

Content copied to clipboard

### Periodically updating line

If you want to update a line periodically, you can easily do so using the [updatingLine](-sideboard-builder/updating-line.html) function of the sideboard builder.

```
val mySideboard = sideboard("My Sideboard".literal) {  
    updatingLine(1.seconds) {  
        literalText("changing color") {  
            color = (0x000000..0xFFFFFF).random()  
        }  
    }  
}
```

Content copied to clipboard

TypesFunctions

## Types

[ChangingSideboardLine](-changing-sideboard-line/index.html)

Link copied to clipboard

class [ChangingSideboardLine](-changing-sideboard-line/index.html)(val textFlow: Flow<Component>) : [SideboardLine](-sideboard-line/index.html)

A sideboard line which does change. Everytime the given [textFlow](-changing-sideboard-line/text-flow.html) emits a new Text, the sideboard line will be updated for all players currently seeing the [Sideboard](-sideboard/index.html).

[Sideboard](-sideboard/index.html)

Link copied to clipboard

class [Sideboard](-sideboard/index.html)(name: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), displayName: Component, numberFormat: NumberFormat, lines: [List](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-list/index.html)<[SideboardLine](-sideboard-line/index.html)>)

A sideboard which can be displayed to a variable collection of players using the [displayToPlayer](-sideboard/display-to-player.html) function. A sideboard is an abstraction of Minecraft's server side scoreboards displayed on the right-hand side of the screen.

[SideboardBuilder](-sideboard-builder/index.html)

Link copied to clipboard

class [SideboardBuilder](-sideboard-builder/index.html)

A helper class which is used to create a [Sideboard](-sideboard/index.html).

[SideboardLine](-sideboard-line/index.html)

Link copied to clipboard

interface [SideboardLine](-sideboard-line/index.html)

This interface represents one line in a [Sideboard](-sideboard/index.html).

[SimpleSideboardLine](-simple-sideboard-line/index.html)

Link copied to clipboard

class [SimpleSideboardLine](-simple-sideboard-line/index.html)(text: Component) : [SideboardLine](-sideboard-line/index.html)

A sideboard line which does not change and always displays the same Text.

## Functions

[showSideboard](show-sideboard.html)

Link copied to clipboard

fun ServerPlayer.[showSideboard](show-sideboard.html)(sideboard: [Sideboard](-sideboard/index.html))

Displays the given [sideboard](show-sideboard.html) to the player. Future updates will be visible to the player as well.

[sideboard](sideboard.html)

Link copied to clipboard

inline fun [sideboard](sideboard.html)(displayName: Component, name: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html) = displayName.string.filter { it.isLetter() }.take(16), numberFormat: NumberFormat = BlankFormat.INSTANCE, builder: [SideboardBuilder](-sideboard-builder/index.html).() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)): [Sideboard](-sideboard/index.html)

Opens a new sideboard [builder](sideboard.html) and returns the final sideboard.