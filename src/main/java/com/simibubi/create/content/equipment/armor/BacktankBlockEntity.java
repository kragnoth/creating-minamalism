package com.simibubi.create.content.equipment.armor;

import java.util.List;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.AllItems;
import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.ComparatorUtil;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.lib.math.VecHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap.Builder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Nameable;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class BacktankBlockEntity extends KineticBlockEntity implements Nameable {

	public int airLevel;
	public int airLevelTimer;
	private Component defaultName;
	private Component customName;

	private int capacityEnchantLevel;

	private DataComponentPatch componentPatch;

	public BacktankBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
		defaultName = getDefaultName(state);
		componentPatch = DataComponentPatch.EMPTY;
	}

	public static Component getDefaultName(BlockState state) {
		// Create (6.0.11) returns the copper name here for both backtanks (the netherite branch doesn't return); kept
		// as in Create. 26.1.2: Item.getDescription() -> the description id as a translatable component.
		if (state.is(AllBlocks.NETHERITE_BACKTANK.get())) {
			Component.translatable(AllItems.NETHERITE_BACKTANK.get()
				.getDescriptionId());
		}

		return Component.translatable(AllItems.COPPER_BACKTANK.get()
			.getDescriptionId());
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		super.addBehaviours(behaviours);
		; // registerAwardables(...) removed: no advancements in the port
	}

	@Override
	public void onSpeedChanged(float previousSpeed) {
		super.onSpeedChanged(previousSpeed);
		if (getSpeed() != 0)
			; // award(...) removed: no advancements in the port
	}

	@Override
	public void tick() {
		super.tick();
		if (getSpeed() == 0)
			return;

		BlockState state = getBlockState();
		BooleanProperty waterProperty = BlockStateProperties.WATERLOGGED;
		if (state.hasProperty(waterProperty) && state.getValue(waterProperty))
			return;

		if (airLevelTimer > 0) {
			airLevelTimer--;
			return;
		}

		int max = BacktankUtil.maxAir(capacityEnchantLevel);
		if (level.isClientSide()) {
			Vec3 centerOf = VecHelper.getCenterOf(worldPosition);
			Vec3 v = VecHelper.offsetRandomly(centerOf, level.getRandom(), .65f);
			Vec3 m = centerOf.subtract(v);
			if (airLevel != max)
				// E1 step 4: Create's AirParticleData(1, .05f) once the air particle is ported (vanilla cloud until then)
				level.addParticle(ParticleTypes.CLOUD, v.x, v.y, v.z, m.x * .05f, m.y * .05f, m.z * .05f);
			return;
		}

		if (airLevel == max)
			return;

		int prevComparatorLevel = getComparatorOutput();
		float abs = Math.abs(getSpeed());
		int increment = Mth.clamp(((int) abs - 100) / 20, 1, 5);
		airLevel = Math.min(max, airLevel + increment);
		if (getComparatorOutput() != prevComparatorLevel && !level.isClientSide())
			level.updateNeighbourForOutputSignal(worldPosition, state.getBlock());
		if (airLevel == max)
			sendData();
		airLevelTimer = Mth.clamp((int) (128f - abs / 5f) - 108, 0, 20);
	}

	public int getComparatorOutput() {
		int max = BacktankUtil.maxAir(capacityEnchantLevel);
		return ComparatorUtil.fractionToRedstoneLevel(airLevel / (float) max);
	}

	@Override
	protected void write(ValueOutput compound, boolean clientPacket) {
		super.write(compound, clientPacket);
		compound.putInt("Air", airLevel);
		compound.putInt("Timer", airLevelTimer);
		compound.putInt("CapacityEnchantment", capacityEnchantLevel);

		compound.storeNullable("CustomName", ComponentSerialization.CODEC, this.customName);
		compound.store("Components", DataComponentPatch.CODEC, componentPatch);
	}

	@Override
	protected void read(ValueInput compound, boolean clientPacket) {
		super.read(compound, clientPacket);
		int prev = airLevel;
		airLevel = compound.getIntOr("Air", 0);
		airLevelTimer = compound.getIntOr("Timer", 0);
		capacityEnchantLevel = compound.getIntOr("CapacityEnchantment", 0);

		this.customName = compound.read("CustomName", ComponentSerialization.CODEC)
			.orElse(null);
		componentPatch = compound.read("Components", DataComponentPatch.CODEC)
			.orElse(DataComponentPatch.EMPTY);
		if (prev != 0 && prev != airLevel && airLevel == BacktankUtil.maxAir(capacityEnchantLevel) && clientPacket)
			playFilledEffect();
	}

	@Override
	protected void applyImplicitComponents(DataComponentGetter componentInput) {
		setAirLevel(componentInput.getOrDefault(AllDataComponents.BACKTANK_AIR.get(), 0));
	}

	@Override
	protected void collectImplicitComponents(Builder components) {
		components.set(AllDataComponents.BACKTANK_AIR.get(), airLevel);
	}

	protected void playFilledEffect() {
		// Create: CONFIRM plays note_block.bell at volume x .5, pitch x .8 (playExisting)
		level.playLocalSound(worldPosition, AllSoundEvents.CONFIRM.get(), SoundSource.BLOCKS, 0.4f * .5f, .8f, true);
		Vec3 baseMotion = new Vec3(.25, 0.1, 0);
		Vec3 baseVec = VecHelper.getCenterOf(worldPosition);
		for (int i = 0; i < 360; i += 10) {
			Vec3 m = VecHelper.rotate(baseMotion, i, Axis.Y);
			Vec3 v = baseVec.add(m.normalize()
				.scale(.25f));

			level.addParticle(ParticleTypes.SPIT, v.x, v.y, v.z, m.x, m.y, m.z);
		}
	}

	@Override
	public Component getName() {
		return this.customName != null ? this.customName : defaultName;
	}

	public int getAirLevel() {
		return airLevel;
	}

	public void setAirLevel(int airLevel) {
		this.airLevel = airLevel;
		sendData();
	}

	public void setCustomName(Component customName) {
		this.customName = customName;
	}

	public void setCapacityEnchantLevel(int capacityEnchantLevel) {
		this.capacityEnchantLevel = capacityEnchantLevel;
	}

	public void setComponentPatch(DataComponentPatch componentPatch) {
		this.componentPatch = componentPatch;
	}

	public DataComponentPatch getComponentPatch() {
		return componentPatch;
	}

}
