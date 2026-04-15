[silk-igui](../../index.html)/[net.silkmc.silk.igui](../index.html)/GuiBuilder

# GuiBuilder

class [GuiBuilder](index.html)(val type: [GuiType](../-gui-type/index.html), val title: Component, val defaultPageKey: [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html))([source](https://github.com/SilkMC/silk/tree/main/silk-igui/src/main/kotlin/net/silkmc/silk/igui/GuiBuilder.kt#L56))

Members

## Constructors

[GuiBuilder](-gui-builder.html)

Link copied to clipboard

constructor(type: [GuiType](../-gui-type/index.html), title: Component, defaultPageKey: [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html))

## Types

[EventHandlerBuilder](-event-handler-builder/index.html)

Link copied to clipboard

class [EventHandlerBuilder](-event-handler-builder/index.html)

[PageBuilder](-page-builder/index.html)

Link copied to clipboard

inner class [PageBuilder](-page-builder/index.html)(val key: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), val number: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html))

## Properties

[defaultPageKey](default-page-key.html)

Link copied to clipboard

val [defaultPageKey](default-page-key.html): [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)

[title](title.html)

Link copied to clipboard

val [title](title.html): Component

[type](type.html)

Link copied to clipboard

val [type](type.html): [GuiType](../-gui-type/index.html)

## Functions

[events](events.html)

Link copied to clipboard

inline fun [events](events.html)(builder: [GuiBuilder.EventHandlerBuilder](-event-handler-builder/index.html).() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html))

Opens a new [EventHandlerBuilder](-event-handler-builder/index.html) to build and set a new [GuiEventHandler](../-gui-event-handler/index.html) for the gui.

[page](page.html)

Link copied to clipboard

inline fun [page](page.html)(key: [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html) = UUID.randomUUID(), number: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html) = pagesByNumber.keys.maxOrNull()?.plus(1) ?: 0, builder: [GuiBuilder.PageBuilder](-page-builder/index.html).() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html))

Add a new page to the gui.