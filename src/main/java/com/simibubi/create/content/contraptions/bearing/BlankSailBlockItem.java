package com.simibubi.create.content.contraptions.bearing;

import java.util.Map;

import com.simibubi.create.AllBlocks;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredBlock;

public class BlankSailBlockItem extends BlockItem {
	public BlankSailBlockItem(Block block, Properties properties) {
		super(block, properties);
	}

	@Override
	public void registerBlocks(Map<Block, Item> blockToItemMap, Item item) {
		super.registerBlocks(blockToItemMap, item);
		for (DeferredBlock<SailBlock> entry : AllBlocks.DYED_SAILS.values()) {
			blockToItemMap.put(entry.get(), item);
		}
	}

}
