[silk-core](../../index.html)/[net.silkmc.silk.core.world.pos](../index.html)/[Pos2Dimensional](index.html)/toBlockPos

# toBlockPos

open fun [toBlockPos](to-block-pos.html)(y: [N](index.html)): BlockPos([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/world/pos/BasicPositions.kt#L51))

### Deprecated

Consistent conversion functions are now available, making this function useless.

#### Replace with

```
this.to3DimensionalAtY(y).toMcBlockPos()
```

Content copied to clipboard