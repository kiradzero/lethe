[silk-igui](../../../index.html)/[net.silkmc.silk.igui.elements](../../index.html)/[GuiButtonPageChange](../index.html)/Calculator

# Calculator

interface [Calculator](index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-igui/src/main/kotlin/net/silkmc/silk/igui/elements/GuiButtonPageChange.kt#L24))

#### Inheritors

[PreviousPage](-previous-page/index.html)

[NextPage](-next-page/index.html)

[StaticPageNumber](-static-page-number/index.html)

[StaticPageKey](-static-page-key/index.html)

Members

## Types

[NextPage](-next-page/index.html)

Link copied to clipboard

object [NextPage](-next-page/index.html) : [GuiButtonPageChange.Calculator](index.html)

[PreviousPage](-previous-page/index.html)

Link copied to clipboard

object [PreviousPage](-previous-page/index.html) : [GuiButtonPageChange.Calculator](index.html)

[StaticPageKey](-static-page-key/index.html)

Link copied to clipboard

class [StaticPageKey](-static-page-key/index.html)(pageKey: [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)) : [GuiButtonPageChange.Calculator](index.html)

[StaticPageNumber](-static-page-number/index.html)

Link copied to clipboard

class [StaticPageNumber](-static-page-number/index.html)(val pageNumber: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)) : [GuiButtonPageChange.Calculator](index.html)

## Functions

[calculateNewPage](calculate-new-page.html)

Link copied to clipboard

abstract fun [calculateNewPage](calculate-new-page.html)(gui: [Gui](../../../net.silkmc.silk.igui/-gui/index.html)): [GuiPage](../../../net.silkmc.silk.igui/-gui-page/index.html)?