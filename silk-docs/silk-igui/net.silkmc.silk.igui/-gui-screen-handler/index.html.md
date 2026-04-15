[silk-igui](../../index.html)/[net.silkmc.silk.igui](../index.html)/GuiScreenHandler

# GuiScreenHandler

class [GuiScreenHandler](index.html)(val gui: [Gui](../-gui/index.html), syncId: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), inventory: Inventory, container: Container) : ChestMenu([source](https://github.com/SilkMC/silk/tree/main/silk-igui/src/main/kotlin/net/silkmc/silk/igui/GuiScreenHandler.kt#L15))

Members

## Constructors

[GuiScreenHandler](-gui-screen-handler.html)

Link copied to clipboard

constructor(gui: [Gui](../-gui/index.html), syncId: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), inventory: Inventory, container: Container)

## Properties

[carried](index.html#-1397127131%2FProperties%2F-1174248208)

Link copied to clipboard

var [carried](index.html#-1397127131%2FProperties%2F-1174248208): ItemStack

[container](index.html#-1517994836%2FProperties%2F-1174248208)

Link copied to clipboard

val [container](index.html#-1517994836%2FProperties%2F-1174248208): Container

[containerId](index.html#1097366739%2FProperties%2F-1174248208)

Link copied to clipboard

val [containerId](index.html#1097366739%2FProperties%2F-1174248208): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[gui](gui.html)

Link copied to clipboard

val [gui](gui.html): [Gui](../-gui/index.html)

[slots](index.html#-244111430%2FProperties%2F-1174248208)

Link copied to clipboard

val [slots](index.html#-244111430%2FProperties%2F-1174248208): NonNullList<Slot>

[stateId](index.html#-66399293%2FProperties%2F-1174248208)

Link copied to clipboard

val [stateId](index.html#-66399293%2FProperties%2F-1174248208): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

## Functions

[addSlotListener](index.html#801539857%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [addSlotListener](index.html#801539857%2FFunctions%2F-1174248208)(containerListener: ContainerListener)

[broadcastChanges](index.html#1273587561%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [broadcastChanges](index.html#1273587561%2FFunctions%2F-1174248208)()

[broadcastFullState](index.html#-49017846%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [broadcastFullState](index.html#-49017846%2FFunctions%2F-1174248208)()

[canDragTo](can-drag-to.html)

Link copied to clipboard

open override fun [canDragTo](can-drag-to.html)(slot: Slot): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[canTakeItemForPickAll](can-take-item-for-pick-all.html)

Link copied to clipboard

open override fun [canTakeItemForPickAll](can-take-item-for-pick-all.html)(stack: ItemStack, slot: Slot): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[clicked](clicked.html)

Link copied to clipboard

open override fun [clicked](clicked.html)(slotIndex: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), button: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), actionType: ClickType, player: Player)

[clickMenuButton](index.html#-1866323752%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [clickMenuButton](index.html#-1866323752%2FFunctions%2F-1174248208)(player: Player, i: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[findSlot](index.html#-1550019326%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [findSlot](index.html#-1550019326%2FFunctions%2F-1174248208)(container: Container, i: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [OptionalInt](https://docs.oracle.com/javase/8/docs/api/java/util/OptionalInt.html)

[getItems](index.html#946147105%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [getItems](index.html#946147105%2FFunctions%2F-1174248208)(): NonNullList<ItemStack>

[getRowCount](index.html#1449017250%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [getRowCount](index.html#1449017250%2FFunctions%2F-1174248208)(): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[getSlot](index.html#1884317625%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [getSlot](index.html#1884317625%2FFunctions%2F-1174248208)(i: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): Slot

[getType](index.html#-796935649%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [getType](index.html#-796935649%2FFunctions%2F-1174248208)(): MenuType<\*>

[incrementStateId](index.html#230214510%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [incrementStateId](index.html#230214510%2FFunctions%2F-1174248208)(): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[initializeContents](index.html#-1272454417%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [initializeContents](index.html#-1272454417%2FFunctions%2F-1174248208)(i: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), list: [MutableList](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-mutable-list/index.html)<ItemStack>, itemStack: ItemStack)

[isValidSlotIndex](index.html#131357671%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [isValidSlotIndex](index.html#131357671%2FFunctions%2F-1174248208)(i: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[quickMoveStack](index.html#902206891%2FFunctions%2F-1174248208)

Link copied to clipboard

open override fun [quickMoveStack](index.html#902206891%2FFunctions%2F-1174248208)(player: Player, i: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): ItemStack

[removed](removed.html)

Link copied to clipboard

open override fun [removed](removed.html)(player: Player)

[removeSlotListener](index.html#-1928380072%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [removeSlotListener](index.html#-1928380072%2FFunctions%2F-1174248208)(containerListener: ContainerListener)

[resumeRemoteUpdates](index.html#915662392%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [resumeRemoteUpdates](index.html#915662392%2FFunctions%2F-1174248208)()

[sendAllDataToRemote](index.html#-403755701%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [sendAllDataToRemote](index.html#-403755701%2FFunctions%2F-1174248208)()

[setData](index.html#-1904172356%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [setData](index.html#-1904172356%2FFunctions%2F-1174248208)(i: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), j: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html))

[setItem](index.html#1465528722%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [setItem](index.html#1465528722%2FFunctions%2F-1174248208)(i: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), j: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), itemStack: ItemStack)

[setRemoteCarried](index.html#1063913264%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [setRemoteCarried](index.html#1063913264%2FFunctions%2F-1174248208)(hashedStack: HashedStack)

[setRemoteSlot](index.html#738563760%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [setRemoteSlot](index.html#738563760%2FFunctions%2F-1174248208)(i: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), itemStack: ItemStack)

[setRemoteSlotUnsafe](index.html#262347867%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [setRemoteSlotUnsafe](index.html#262347867%2FFunctions%2F-1174248208)(i: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), hashedStack: HashedStack)

[setSelectedBundleItemIndex](index.html#1136718772%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [setSelectedBundleItemIndex](index.html#1136718772%2FFunctions%2F-1174248208)(i: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), j: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html))

[setSynchronizer](index.html#1091867124%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [setSynchronizer](index.html#1091867124%2FFunctions%2F-1174248208)(containerSynchronizer: ContainerSynchronizer)

[slotsChanged](index.html#1102677475%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [slotsChanged](index.html#1102677475%2FFunctions%2F-1174248208)(container: Container)

[stillValid](index.html#139665480%2FFunctions%2F-1174248208)

Link copied to clipboard

open override fun [stillValid](index.html#139665480%2FFunctions%2F-1174248208)(player: Player): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[suppressRemoteUpdates](index.html#-1255759296%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [suppressRemoteUpdates](index.html#-1255759296%2FFunctions%2F-1174248208)()

[transferState](index.html#562211995%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [transferState](index.html#562211995%2FFunctions%2F-1174248208)(abstractContainerMenu: AbstractContainerMenu)