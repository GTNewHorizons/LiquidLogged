# LiquidLogged

LiquidLogged lets a block hold a fluid in the same cell, like waterlogging in modern Minecraft. Vanilla blocks follow Minecraft 26.2 and hold water only: stairs, single slabs, fences, glass panes, iron bars, walls, ladders, signs, chests, ender chests, trapdoors, rails and leaves. A block from another mod holds a fluid only if that mod opts in, and then it can hold any Forge fluid.

## Required Dependencies

* [ChunkAPI 0.8.4](https://github.com/LegacyModdingMC/ChunkAPI)
* [UniMixins 0.3.1](https://github.com/LegacyModdingMC/UniMixins)

## Usage

Place a supported block in water to keep its level, including flowing and falling water. Breaking the block leaves the water at that level. For other fluids, place the block in a source. You can fill a block or pick up a source with a bucket.

Flowing water can pass through supported blocks when both faces at each boundary are open. The water drains when its supply stops. You can pour a bucket into a block that holds flowing water to make it a source.

The mod stores fluids per chunk section through ChunkAPI, by fluid name, so EndlessIDs and block ID changes do not touch saved worlds. If you remove the mod, the blocks stay and lose their fluid; ChunkAPI warns about this when you open the world.

To let your block hold fluids, implement `IFluidHolder` on the Block, or register a predicate for a block you cannot change. Both run with the block and its tile entity already in the world, so one Block class can answer differently per tile entity:

```java
LiquidLoggedAPI.registerPredicate(myBlock, (world, x, y, z, block, meta, fluid) -> {
    TileEntity te = world.getTileEntity(x, y, z);
    return te instanceof MyFrame ? Boolean.TRUE : null;
});
LiquidLoggedAPI.setFluid(world, x, y, z, FluidRegistry.WATER);
```

Use `setFluid` to create a source. For standard Forge placement, LiquidLogged keeps the original water level after Forge accepts the placement.

If your mod handles placement or removal itself, use these hooks:

* On the client, check `LiquidLoggedAPI.shouldDeferPlacement(world, x, y, z, block)` at the target position. If it returns true, send the placement request and wait for the server before changing the cell. Omit the block argument if your item chooses the block during placement.
* Outside Forge's snapshot capture, take a `BlockSnapshot` on the server before replacing the fluid. Call `LiquidLoggedAPI.finishPlacement(world, snapshot)` once the block, tile entity and first part are in place, before sending updates.
* If your client removes the last part and leaves air, call `LiquidLoggedAPI.finishRemoval(world, x, y, z)` to show the fluid until the server responds. Skip this step if the client waits for the server to remove the block.

Call `LiquidLoggedAPI.revalidate` after a tile entity change that affects which fluids the block can hold.

A renderer with its own `IBlockAccess`, such as Angelica's `WorldSlice`, can implement `LiquidLoggedBlockAccess` and copy section data from `LiquidLoggedAPI.getSection`. A mesher that draws stored fluids itself calls `LiquidLoggedRenderAPI.beginStoredFluid` and `endStoredFluid` around the draw, and `isFaceCovered` to skip faces a block hides.

Operators can inspect and change stored fluids with `/liquidlogged get|set|clear <x> <y> <z> [fluid]`.
