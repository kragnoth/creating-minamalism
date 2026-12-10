package com.simibubi.create.content.kinetics.fan;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.infrastructure.config.AllConfigs;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

/** Port of Create's IAirCurrentSource (API unchanged). */
public interface IAirCurrentSource {
	@Nullable
	AirCurrent getAirCurrent();

	@Nullable
	Level getAirCurrentWorld();

	BlockPos getAirCurrentPos();

	float getSpeed();

	Direction getAirflowOriginSide();

	@Nullable
	Direction getAirFlowDirection();

	default float getMaxDistance() {
		float speed = Math.abs(this.getSpeed());
		float distanceFactor = Math.min(speed / AllConfigs.fanRotationArgmax(), 1);
		float pushDistance = Mth.lerp(distanceFactor, 3, AllConfigs.fanPushDistance());
		float pullDistance = Mth.lerp(distanceFactor, 3f, AllConfigs.fanPullDistance());
		return this.getSpeed() > 0 ? pushDistance : pullDistance;
	}

	boolean isSourceRemoved();
}
