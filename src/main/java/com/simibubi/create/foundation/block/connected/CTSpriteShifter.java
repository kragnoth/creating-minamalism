package com.simibubi.create.foundation.block.connected;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.resources.Identifier;

/**
 * Port of Create's CTSpriteShifter. Port change: no Catnip client check; entries only store texture ids until a
 * client model reads them, so creating one off the client is harmless.
 */
public class CTSpriteShifter {

	private static final Map<String, CTSpriteShiftEntry> ENTRY_CACHE = new HashMap<>();

	public static CTSpriteShiftEntry getCT(CTType type, Identifier blockTexture, Identifier connectedTexture) {
		String key = blockTexture + "->" + connectedTexture + "+" + type.getId();
		if (ENTRY_CACHE.containsKey(key))
			return ENTRY_CACHE.get(key);

		CTSpriteShiftEntry entry = new CTSpriteShiftEntry(type);
		entry.set(blockTexture, connectedTexture);
		ENTRY_CACHE.put(key, entry);
		return entry;
	}

	/** Port addition: re-resolve sprites after a resource reload (as {@code SpriteShifter.invalidateAll}). */
	public static void invalidateAll() {
		ENTRY_CACHE.values()
			.forEach(CTSpriteShiftEntry::invalidate);
	}

}
