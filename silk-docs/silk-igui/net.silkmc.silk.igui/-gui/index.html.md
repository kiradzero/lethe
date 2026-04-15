[silk-igui](../../index.html)/[net.silkmc.silk.igui](../index.html)/Gui

# Gui

class [Gui](index.html)(val guiType: [GuiType](../-gui-type/index.html), val title: Component, val pagesByKey: [Map](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-map/index.html)<[String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), [GuiPage](../-gui-page/index.html)>, val pagesByNumber: [Map](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-map/index.html)<[Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), [GuiPage](../-gui-page/index.html)>, val defaultPageKey: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), val eventHandler: [GuiEventHandler](../-gui-event-handler/index.html)) : SimpleContainer, MenuProvider([source](https://github.com/SilkMC/silk/tree/main/silk-igui/src/main/kotlin/net/silkmc/silk/igui/Gui.kt#L33))

MembersMembers & Extensions

## Constructors

[Gui](-gui.html)

Link copied to clipboard

constructor(guiType: [GuiType](../-gui-type/index.html), title: Component, pagesByKey: [Map](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-map/index.html)<[String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), [GuiPage](../-gui-page/index.html)>, pagesByNumber: [Map](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-map/index.html)<[Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), [GuiPage](../-gui-page/index.html)>, defaultPageKey: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), eventHandler: [GuiEventHandler](../-gui-event-handler/index.html))

## Properties

[accessor](accessor.html)

Link copied to clipboard

val [accessor](accessor.html): SimpleContainerAccessor

[currentPage](current-page.html)

Link copied to clipboard

var [currentPage](current-page.html): <Error class: unknown class>

[defaultPageKey](default-page-key.html)

Link copied to clipboard

val [defaultPageKey](default-page-key.html): [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)

[eventHandler](event-handler.html)

Link copied to clipboard

val [eventHandler](event-handler.html): [GuiEventHandler](../-gui-event-handler/index.html)

[guiType](gui-type.html)

Link copied to clipboard

val [guiType](gui-type.html): [GuiType](../-gui-type/index.html)

[isOffset](is-offset.html)

Link copied to clipboard

var [isOffset](is-offset.html): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[items](index.html#48150380%2FProperties%2F-1174248208)

Link copied to clipboard

val [items](index.html#48150380%2FProperties%2F-1174248208): NonNullList<ItemStack>

[pagesByKey](pages-by-key.html)

Link copied to clipboard

val [pagesByKey](pages-by-key.html): [Map](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-map/index.html)<[String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), [GuiPage](../-gui-page/index.html)>

[pagesByNumber](pages-by-number.html)

Link copied to clipboard

val [pagesByNumber](pages-by-number.html): [Map](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-map/index.html)<[Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), [GuiPage](../-gui-page/index.html)>

[title](title.html)

Link copied to clipboard

val [title](title.html): Component

[views](views.html)

Link copied to clipboard

val [views](views.html): <Error class: unknown class>

## Functions

[addItem](index.html#1954599920%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [addItem](index.html#1954599920%2FFunctions%2F-1174248208)(itemStack: ItemStack): ItemStack

[addListener](index.html#1191083876%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [addListener](index.html#1191083876%2FFunctions%2F-1174248208)(containerListener: ContainerListener)

[canAddItem](index.html#1060598178%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [canAddItem](index.html#1060598178%2FFunctions%2F-1174248208)(itemStack: ItemStack): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[canPlaceItem](index.html#123781315%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [canPlaceItem](index.html#123781315%2FFunctions%2F-1174248208)(i: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), itemStack: ItemStack): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[canTakeItem](index.html#146511577%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [canTakeItem](index.html#146511577%2FFunctions%2F-1174248208)(container: Container, i: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), itemStack: ItemStack): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[changePage](../change-page.html)

Link copied to clipboard

fun [Gui](index.html).[changePage](../change-page.html)(fromPage: [GuiPage](../-gui-page/index.html), toPage: [GuiPage](../-gui-page/index.html), overrideEffect: [GuiPage.ChangeEffect](../-gui-page/-change-effect/index.html)? = null): <Error class: unknown class>

[clearContent](index.html#1387319682%2FFunctions%2F-1174248208)

Link copied to clipboard

open override fun [clearContent](index.html#1387319682%2FFunctions%2F-1174248208)()

[closeForViewers](close-for-viewers.html)

Link copied to clipboard

fun [closeForViewers](close-for-viewers.html)()

Closes this gui for all players viewing it.

[countItem](index.html#1222068586%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [countItem](index.html#1222068586%2FFunctions%2F-1174248208)(item: Item): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[createMenu](create-menu.html)

Link copied to clipboard

open override fun [createMenu](create-menu.html)(syncId: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), inventory: Inventory, player: Player): <Error class: unknown class>

[fillStackedContents](index.html#1513575120%2FFunctions%2F-1174248208)

Link copied to clipboard

open override fun [fillStackedContents](index.html#1513575120%2FFunctions%2F-1174248208)(stackedItemContents: StackedItemContents)

[forEach](index.html#-1920527341%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [forEach](index.html#-1920527341%2FFunctions%2F-1174248208)(p0: [Consumer](https://docs.oracle.com/javase/8/docs/api/java/util/function/Consumer.html)<in ItemStack>)

[fromItemList](index.html#-375724915%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [fromItemList](index.html#-375724915%2FFunctions%2F-1174248208)(typedInputList: ValueInput.TypedInputList<ItemStack>)

[getContainerSize](index.html#6754818%2FFunctions%2F-1174248208)

Link copied to clipboard

open override fun [getContainerSize](index.html#6754818%2FFunctions%2F-1174248208)(): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[getDisplayName](get-display-name.html)

Link copied to clipboard

open override fun [getDisplayName](get-display-name.html)(): Component

[getEntitiesWithContainerOpen](index.html#-861351630%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [getEntitiesWithContainerOpen](index.html#-861351630%2FFunctions%2F-1174248208)(): [MutableList](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-mutable-list/index.html)<ContainerUser>

[getItem](index.html#-899722783%2FFunctions%2F-1174248208)

Link copied to clipboard

open override fun [getItem](index.html#-899722783%2FFunctions%2F-1174248208)(i: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): ItemStack

[getMaxStackSize](index.html#-1853114721%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [getMaxStackSize](index.html#-1853114721%2FFunctions%2F-1174248208)(): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

open fun [getMaxStackSize](index.html#701860407%2FFunctions%2F-1174248208)(itemStack: ItemStack): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[getSlot](index.html#-1291560572%2FFunctions%2F-1174248208)

Link copied to clipboard

open override fun [getSlot](index.html#-1291560572%2FFunctions%2F-1174248208)(i: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): @Nullable SlotAccess

[getSlotsFromRange](index.html#860668401%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [getSlotsFromRange](index.html#860668401%2FFunctions%2F-1174248208)(intList: IntList): SlotCollection

[hasAnyMatching](index.html#364949398%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [hasAnyMatching](index.html#364949398%2FFunctions%2F-1174248208)(predicate: [Predicate](https://docs.oracle.com/javase/8/docs/api/java/util/function/Predicate.html)<ItemStack>): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[hasAnyOf](index.html#1596165121%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [hasAnyOf](index.html#1596165121%2FFunctions%2F-1174248208)(set: [MutableSet](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-mutable-set/index.html)<Item>): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[isEmpty](index.html#-1192552823%2FFunctions%2F-1174248208)

Link copied to clipboard

open override fun [isEmpty](index.html#-1192552823%2FFunctions%2F-1174248208)(): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[iterator](index.html#2074352402%2FFunctions%2F-1174248208)

Link copied to clipboard

open operator override fun [iterator](index.html#2074352402%2FFunctions%2F-1174248208)(): [MutableIterator](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-mutable-iterator/index.html)<ItemStack>

[loadPage](load-page.html)

Link copied to clipboard

suspend fun [loadPage](load-page.html)(page: [GuiPage](../-gui-page/index.html), offsetHorizontally: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html) = 0, offsetVertically: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html) = 0)

Loads the specified page with the specified offset.

[reloadCurrentPage](reload-current-page.html)

Link copied to clipboard

suspend fun [reloadCurrentPage](reload-current-page.html)()

Reloads the current page.

[removeAllItems](index.html#28212043%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [removeAllItems](index.html#28212043%2FFunctions%2F-1174248208)(): [MutableList](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-mutable-list/index.html)<ItemStack>

[removeItem](index.html#1858076040%2FFunctions%2F-1174248208)

Link copied to clipboard

open override fun [removeItem](index.html#1858076040%2FFunctions%2F-1174248208)(i: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), j: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): ItemStack

[removeItemNoUpdate](index.html#-1205910421%2FFunctions%2F-1174248208)

Link copied to clipboard

open override fun [removeItemNoUpdate](index.html#-1205910421%2FFunctions%2F-1174248208)(i: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): ItemStack

[removeItemType](index.html#384456664%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [removeItemType](index.html#384456664%2FFunctions%2F-1174248208)(item: Item, i: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): ItemStack

[removeListener](index.html#-623788795%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [removeListener](index.html#-623788795%2FFunctions%2F-1174248208)(containerListener: ContainerListener)

[setChanged](index.html#-1326205444%2FFunctions%2F-1174248208)

Link copied to clipboard

open override fun [setChanged](index.html#-1326205444%2FFunctions%2F-1174248208)()

[setItem](index.html#-579544414%2FFunctions%2F-1174248208)

Link copied to clipboard

open override fun [setItem](index.html#-579544414%2FFunctions%2F-1174248208)(i: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), itemStack: ItemStack)

[spliterator](index.html#-1387152138%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [spliterator](index.html#-1387152138%2FFunctions%2F-1174248208)(): [Spliterator](https://docs.oracle.com/javase/8/docs/api/java/util/Spliterator.html)<ItemStack>

[startOpen](index.html#968427903%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [startOpen](index.html#968427903%2FFunctions%2F-1174248208)(containerUser: ContainerUser)

[stillValid](index.html#27872649%2FFunctions%2F-1174248208)

Link copied to clipboard

open override fun [stillValid](index.html#27872649%2FFunctions%2F-1174248208)(player: Player): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[stopOpen](stop-open.html)

Link copied to clipboard

open override fun [stopOpen](stop-open.html)(containerUser: ContainerUser)

[storeAsItemList](index.html#1929593054%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [storeAsItemList](index.html#1929593054%2FFunctions%2F-1174248208)(typedOutputList: ValueOutput.TypedOutputList<ItemStack>)

[toGuiList](../../net.silkmc.silk.igui.observable/to-gui-list.html)

Link copied to clipboard

fun <[T](../../net.silkmc.silk.igui.observable/to-gui-list.html)> [Iterable](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-iterable/index.html)<[T](../../net.silkmc.silk.igui.observable/to-gui-list.html)>.[toGuiList](../../net.silkmc.silk.igui.observable/to-gui-list.html)(): <Error class: unknown class>

Creates a new [GuiList](../../net.silkmc.silk.igui.observable/-gui-list/index.html) out of the content of this iterable. This list is immutable and therefore static in the gui.

[toMutableGuiList](../../net.silkmc.silk.igui.observable/to-mutable-gui-list.html)

Link copied to clipboard

fun <[T](../../net.silkmc.silk.igui.observable/to-mutable-gui-list.html)> [Iterable](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-iterable/index.html)<[T](../../net.silkmc.silk.igui.observable/to-mutable-gui-list.html)>.[toMutableGuiList](../../net.silkmc.silk.igui.observable/to-mutable-gui-list.html)(): <Error class: unknown class>

Creates a new [GuiMutableList](../../net.silkmc.silk.igui.observable/-gui-mutable-list/index.html), which informs gui components about any content updates, out of the content of this iterable.

[toString](index.html#-1614580478%2FFunctions%2F-1174248208)

Link copied to clipboard

open override fun [toString](index.html#-1614580478%2FFunctions%2F-1174248208)(): [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)