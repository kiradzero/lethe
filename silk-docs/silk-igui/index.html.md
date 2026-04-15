# silk-igui

The Inventory GUI (`igui` in short) provides a high level *server-side* GUI API. You build the GUI using a custom and easy-to-use builder DSL.

The GUI rerenders automatically if the state changes, it provides animations and "compounds" which are an easy-to-use abstraction for listing a lot of elements of the same type.

### Dependency

```
modImplementation("net.silkmc:silk-igui:1.11.5")
```

Content copied to clipboard

## Using the igui builder

### Create a new gui

The [igui](net.silkmc.silk.igui/igui.html) function opens up a new gui builder. Use the [page](net.silkmc.silk.igui/-gui-builder/page.html) function to add a new page to this gui, you can that function as often as you want.

```
igui(GuiType.NINE_BY_SIX, "My cool gui".literal, defaultPageKey = 1) {  
    page(1) {  
        // access to the page builder inside here  
    }  
}
```

Content copied to clipboard

### The page builder

The [page builder](net.silkmc.silk.igui/-gui-builder/-page-builder/index.html) is the most important part of the gui dsl. Inside this builder, you have access [all functions adding elements to the gui](net.silkmc.silk.igui/-gui-builder/-page-builder/index.html).

## Packages

[net.silkmc.silk.igui](net.silkmc.silk.igui/index.html)

Link copied to clipboard

jvm

Contains the GUI builder and all GUI implementation classes

[net.silkmc.silk.igui.elements](net.silkmc.silk.igui.elements/index.html)

Link copied to clipboard

jvm

GUI elements can be rendered by a GUI implementation

[net.silkmc.silk.igui.events](net.silkmc.silk.igui.events/index.html)

Link copied to clipboard

jvm

GUI events are passed to the user of this API for usage in callbacks

[net.silkmc.silk.igui.observable](net.silkmc.silk.igui.observable/index.html)

Link copied to clipboard

jvm

Observable lists and properties which are used by GUI elements to handle non-static content