package com.simibubi.create.content.contraptions;

import com.simibubi.create.foundation.utility.CreateLang;
import com.simibubi.create.infrastructure.config.AllConfigs;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class AssemblyException extends Exception {

	private static final long serialVersionUID = 1L;
	public final Component component;
	private BlockPos position = null;

	public static void write(CompoundTag compound, HolderLookup.Provider registries, AssemblyException exception) {
		if (exception == null)
			return;

		CompoundTag nbt = new CompoundTag();
		// Port: same "Component" key, through ComponentSerialization.CODEC (Create stored the JSON string)
		nbt.store("Component", ComponentSerialization.CODEC, registries.createSerializationContext(NbtOps.INSTANCE),
			exception.component);
		if (exception.hasPosition())
			nbt.putLong("Position", exception.getPosition()
				.asLong());

		compound.put("LastException", nbt);
	}

	public static AssemblyException read(CompoundTag compound, HolderLookup.Provider registries) {
		if (!compound.contains("LastException"))
			return null;

		CompoundTag nbt = compound.getCompoundOrEmpty("LastException");
		Component component = nbt.read("Component", ComponentSerialization.CODEC,
			registries.createSerializationContext(NbtOps.INSTANCE)).orElse(Component.empty());
		AssemblyException exception = new AssemblyException(component);
		if (nbt.contains("Position"))
			exception.position = BlockPos.of(nbt.getLongOr("Position", 0L));

		return exception;
	}

	/** Port: Create's write for block entities saving through 26.1.2's ValueOutput (same keys). */
	public static void write(ValueOutput output, AssemblyException exception) {
		if (exception == null)
			return;
		ValueOutput nbt = output.child("LastException");
		nbt.store("Component", ComponentSerialization.CODEC, exception.component);
		if (exception.hasPosition())
			nbt.putLong("Position", exception.getPosition()
				.asLong());
	}

	/** Port: Create's read for block entities loading through 26.1.2's ValueInput. */
	public static AssemblyException read(ValueInput input) {
		return input.child("LastException")
			.map(nbt -> {
				AssemblyException exception = new AssemblyException(
					nbt.read("Component", ComponentSerialization.CODEC).orElse(Component.empty()));
				nbt.getLong("Position").ifPresent(p -> exception.position = BlockPos.of(p));
				return exception;
			})
			.orElse(null);
	}

	public AssemblyException(Component component) {
		this.component = component;
	}

	public AssemblyException(String langKey, Object... objects) {
		this(CreateLang.translateDirect("gui.assembly.exception." + langKey, objects));
	}

	public static AssemblyException unmovableBlock(BlockPos pos, BlockState state) {
		AssemblyException e = new AssemblyException("unmovableBlock", pos.getX(), pos.getY(), pos.getZ(),
			state.getBlock().getName());
		e.position = pos;
		return e;
	}

	public static AssemblyException unloadedChunk(BlockPos pos) {
		AssemblyException e = new AssemblyException("chunkNotLoaded", pos.getX(), pos.getY(), pos.getZ());
		e.position = pos;
		return e;
	}

	public static AssemblyException structureTooLarge() {
		return new AssemblyException("structureTooLarge", AllConfigs.maxBlocksMoved());
	}

	public static AssemblyException tooManyPistonPoles() {
		return new AssemblyException("tooManyPistonPoles", AllConfigs.maxPistonPoles());
	}

	public static AssemblyException noPistonPoles() {
		return new AssemblyException("noPistonPoles");
	}

	public static AssemblyException notEnoughSails(int sails) {
		return new AssemblyException("not_enough_sails", sails, AllConfigs.minimumWindmillSails());
	}

	public boolean hasPosition() {
		return position != null;
	}

	public BlockPos getPosition() {
		return position;
	}
}
