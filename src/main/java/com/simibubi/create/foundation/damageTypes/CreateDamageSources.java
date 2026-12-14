package com.simibubi.create.foundation.damageTypes;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/** Port of Create's CreateDamageSources: damage sources of Create's datapack damage types. */
public class CreateDamageSources {

	/** What a crushing wheel does to the entity it is processing. */
	public static DamageSource crush(Level level) {
		return source(level, AllDamageTypes.CRUSH);
	}

	/** What a running mechanical drill does to an entity inside it. */
	public static DamageSource drill(Level level) {
		return source(level, AllDamageTypes.DRILL);
	}

	/** M2: what a running mechanical saw does to an entity inside it. */
	public static DamageSource saw(Level level) {
		return source(level, AllDamageTypes.SAW);
	}

	/**
	 * Hurts an entity on the server. 26.1.2 has no {@code Entity.hurt(DamageSource, float)} (1.21.1's call): damage is
	 * dealt with {@code hurtServer(ServerLevel, ...)}, so every Create damage call goes through here. Does nothing on
	 * the client.
	 */
	public static boolean hurt(Entity entity, DamageSource source, float amount) {
		return entity.level() instanceof ServerLevel serverLevel && entity.hurtServer(serverLevel, source, amount);
	}

	private static DamageSource source(Level level, ResourceKey<DamageType> key) {
		return new DamageSource(level.registryAccess()
			.lookupOrThrow(Registries.DAMAGE_TYPE)
			.getOrThrow(key), null, null);
	}

	private CreateDamageSources() {}

}
