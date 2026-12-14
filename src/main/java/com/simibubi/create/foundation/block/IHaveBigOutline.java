package com.simibubi.create.foundation.block;

import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * Implementing this interface will allow you to have bigger outlines when overriding {@link BlockBehaviour#getInteractionShape(BlockState, BlockGetter, BlockPos)}
 * <p>
 * For examples look at Create's TrackBlock and SlidingDoorBlock (not ported yet)
 */
public interface IHaveBigOutline { }
