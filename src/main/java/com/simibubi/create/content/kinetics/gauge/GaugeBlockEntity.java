package com.simibubi.create.content.kinetics.gauge;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Port of Create's GaugeBlockEntity. The goggle tooltip is replaced by {@link #getReading()}, shown in the
 * action bar when the gauge is right-clicked; the dial animation runs from the block's client ticker.
 */
public abstract class GaugeBlockEntity extends KineticBlockEntity {

	public float dialTarget;
	public float dialState;
	public float prevDialState;
	public int color;

	public GaugeBlockEntity(BlockEntityType<?> typeIn, BlockPos pos, BlockState state) {
		super(typeIn, pos, state);
	}

	@Override
	protected void write(ValueOutput compound, boolean clientPacket) {
		compound.putFloat("Value", dialTarget);
		compound.putInt("Color", color);
		super.write(compound, clientPacket);
	}

	@Override
	protected void read(ValueInput compound, boolean clientPacket) {
		dialTarget = compound.getFloatOr("Value", 0);
		color = compound.getIntOr("Color", 0);
		super.read(compound, clientPacket);
	}

	/** Create's GaugeBlockEntity.tick dial easing (client side here). */
	public void tickDial() {
		if (level == null)
			return;
		prevDialState = dialState;
		dialState += (dialTarget - dialState) * .125f;
		if (dialState > 1 && level.getRandom()
			.nextFloat() < 1 / 2f)
			dialState -= (dialState - 1) * level.getRandom()
				.nextFloat();
	}

	/** What the gauge reads at this point of the network (goggle tooltip stand-in). */
	public abstract Component getReading();

	/** Catnip Color.mixColors. */
	public static int mixColors(int color1, int color2, float w) {
		w = Math.max(0, Math.min(1, w));
		int r = (int) (((color1 >> 16) & 0xFF) * (1 - w) + ((color2 >> 16) & 0xFF) * w);
		int g = (int) (((color1 >> 8) & 0xFF) * (1 - w) + ((color2 >> 8) & 0xFF) * w);
		int b = (int) ((color1 & 0xFF) * (1 - w) + (color2 & 0xFF) * w);
		return (r << 16) | (g << 8) | b;
	}

	static String fmt(float value) {
		return value == (long) value ? String.valueOf((long) value)
			: String.format(java.util.Locale.ROOT, "%.1f", value);
	}

}
