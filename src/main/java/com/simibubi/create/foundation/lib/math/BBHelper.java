package com.simibubi.create.foundation.lib.math;

// Adapted from Catnip (MIT, (c) The Create Team; see licenses/Catnip-Ponder-LICENSE) via Create Fly's 26.1 port (CC0).

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

public class BBHelper {

    public static BoundingBox encapsulate(BoundingBox bb, BlockPos pos) {
        return new BoundingBox(
            Math.min(bb.minX(), pos.getX()),
            Math.min(bb.minY(), pos.getY()),
            Math.min(bb.minZ(), pos.getZ()),
            Math.max(bb.maxX(), pos.getX()),
            Math.max(bb.maxY(), pos.getY()),
            Math.max(bb.maxZ(), pos.getZ())
        );
    }

    public static BoundingBox encapsulate(BoundingBox bb, BoundingBox bb2) {
        return new BoundingBox(
            Math.min(bb.minX(), bb2.minX()),
            Math.min(bb.minY(), bb2.minY()),
            Math.min(bb.minZ(), bb2.minZ()),
            Math.max(bb.maxX(), bb2.maxX()),
            Math.max(bb.maxY(), bb2.maxY()),
            Math.max(bb.maxZ(), bb2.maxZ())
        );
    }

}
