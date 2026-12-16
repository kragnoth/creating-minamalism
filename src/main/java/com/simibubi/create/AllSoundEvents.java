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
	// E1: Create: playExisting(SoundEvents.NOTE_BLOCK_BASS, 1f, .5f), category PLAYERS (callers apply the factors)
	public static final DeferredHolder<SoundEvent, SoundEvent> DENY = register("deny");
	// E1: Create: playExisting(SoundEvents.NOTE_BLOCK_BELL, .5f, .8f), category PLAYERS (callers apply the factors)
	public static final DeferredHolder<SoundEvent, SoundEvent> CONFIRM = register("confirm");

	// M2: mechanical saw. Create plays these at volume x .75, pitch 1.5 (wood) and x .125, pitch 1.25 (stone)
	// ("playExisting" entries); SawBlockEntity applies those factors.
	public static final DeferredHolder<SoundEvent, SoundEvent> SAW_ACTIVATE_WOOD = register("saw_activate_wood");
	public static final DeferredHolder<SoundEvent, SoundEvent> SAW_ACTIVATE_STONE = register("saw_activate_stone");
	// M4: Create: playExisting(SoundEvents.WOOD_PLACE, .075f, .5f) (volume / pitch factors)
	public static final DeferredHolder<SoundEvent, SoundEvent> CRANKING = register("cranking");
	// Super glue: redirects to the vanilla slime block place sound (sounds.json), as in Create
	public static final DeferredHolder<SoundEvent, SoundEvent> SLIME_ADDED = register("slime_added");
	// C1a: Create: playExisting(SoundEvents.WOODEN_TRAPDOOR_OPEN, .5f, .5f) (volume / pitch factors)
	public static final DeferredHolder<SoundEvent, SoundEvent> CONTRAPTION_ASSEMBLE = register("contraption_assemble");
	// C1a: Create: playExisting(SoundEvents.IRON_TRAPDOOR_CLOSE, .35f, .75f) (volume / pitch factors)
	public static final DeferredHolder<SoundEvent, SoundEvent> CONTRAPTION_DISASSEMBLE = register("contraption_disassemble");

	private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
		return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(Create.asResource(name)));
	}

	public static void register(IEventBus modEventBus) {
		SOUNDS.register(modEventBus);
	}

}
