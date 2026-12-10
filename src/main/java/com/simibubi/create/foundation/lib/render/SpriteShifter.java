package com.simibubi.create.foundation.lib.render;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.resources.Identifier;

/** Catnip's SpriteShifter (same API): one shared {@link SpriteShiftEntry} per original/target pair. */
public class SpriteShifter {

	private static final Map<String, SpriteShiftEntry> ENTRY_CACHE = new HashMap<>();

	public static SpriteShiftEntry get(Identifier originalLocation, Identifier targetLocation) {
		return ENTRY_CACHE.computeIfAbsent(originalLocation + "->" + targetLocation, $ -> {
			SpriteShiftEntry entry = new SpriteShiftEntry();
			entry.set(originalLocation, targetLocation);
			return entry;
		});
	}

	/** Called after a resource reload so entries re-resolve their sprites from the new atlas. */
	public static void invalidateAll() {
		ENTRY_CACHE.values()
			.forEach(SpriteShiftEntry::invalidate);
	}

}
