package com.simibubi.create.foundation.lib.transform;

// Adapted from Flywheel (MIT, (c) Jozufozu; see licenses/Flywheel-LICENSE) via Create Fly's 26.1 port (CC0).

import org.joml.Vector3fc;

public interface Scale<Self extends Scale<Self>> {
    Self scale(float factorX, float factorY, float factorZ);

    default Self scale(float factor) {
        return scale(factor, factor, factor);
    }

    default Self scaleX(float factor) {
        return scale(factor, 1, 1);
    }

    default Self scaleY(float factor) {
        return scale(1, factor, 1);
    }

    default Self scaleZ(float factor) {
        return scale(1, 1, factor);
    }

    default Self scale(Vector3fc factors) {
        return scale(factors.x(), factors.y(), factors.z());
    }
}
