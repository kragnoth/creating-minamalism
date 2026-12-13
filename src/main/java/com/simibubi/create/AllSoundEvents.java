package com.simibubi.create;

import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The parts of Create's AllSoundEvents used so far. Ids match Create's; the definitions are in
 * {@code assets/create/sounds.json} (hand-written, no datagen).
 */
public class AllSoundEvents {

	public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, Create.ID);

	/** The short sanding loop of a sandpaper being used (two variants). */
	public static final DeferredHolder<SoundEvent, SoundEvent> SANDING_SHORT = register("sanding_short");
	/** The long sanding sound of a sandpaper scraping / scraping wax off a block. */
	public static final DeferredHolder<SoundEvent, SoundEvent> SANDING_LONG = register("sanding_long");

	/** Steam engine / boiler puffs (Create: category NEUTRAL, attenuation 32 in sounds.json). */
	public static final DeferredHolder<SoundEvent, SoundEvent> STEAM = register("steam");

	private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
		return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(Create.asResource(name)));
	}

	public static void register(IEventBus modEventBus) {
		SOUNDS.register(modEventBus);
	}

}
