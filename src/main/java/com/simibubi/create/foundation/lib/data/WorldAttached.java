package com.simibubi.create.foundation.lib.data;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;

import net.minecraft.world.level.LevelAccessor;

/**
 * White-room replacement for Catnip's WorldAttached: one value per level, created on first use and dropped with the
 * level (weak keys).
 */
public class WorldAttached<T> {

	private final Map<LevelAccessor, T> attached = new WeakHashMap<>();
	private final Function<LevelAccessor, T> factory;

	public WorldAttached(Function<LevelAccessor, T> factory) {
		this.factory = factory;
	}

	public synchronized T get(LevelAccessor level) {
		return attached.computeIfAbsent(level, factory);
	}

	public synchronized void remove(LevelAccessor level) {
		attached.remove(level);
	}

}
