package com.simibubi.create.foundation.lib.transform;

// Adapted from Flywheel (MIT, (c) Jozufozu; see licenses/Flywheel-LICENSE) via Create Fly's 26.1 port (CC0).

import com.mojang.blaze3d.vertex.PoseStack;

public interface TransformStack<Self extends TransformStack<Self>> extends Transform<Self> {
    static PoseTransformStack of(PoseStack stack) {
        return new PoseTransformStack(stack); // port: no Flywheel internals; a wrapper per call is cheap
    }

    Self pushPose();

    Self popPose();
}
