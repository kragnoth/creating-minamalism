package com.simibubi.create.foundation.damageTypes;

import com.simibubi.create.Create;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;

/**
 * Keys of Create's datapack damage types (the types themselves are JSON under {@code data/create/damage_type}).
 * The fan types keep their keys in {@code AllFanProcessingTypes}.
 */
public class AllDamageTypes {

	/** Death messages {@code death.attack.create.crush} and {@code .player}. */
	public static final ResourceKey<DamageType> CRUSH =
		ResourceKey.create(Registries.DAMAGE_TYPE, Create.asResource("crush"));

	/** Death messages {@code death.attack.create.mechanical_drill} and {@code .player}. */
	public static final ResourceKey<DamageType> DRILL =
		ResourceKey.create(Registries.DAMAGE_TYPE, Create.asResource("mechanical_drill"));

	/** M2: death messages {@code death.attack.create.mechanical_saw} and {@code .player}. */
	public static final ResourceKey<DamageType> SAW =
		ResourceKey.create(Registries.DAMAGE_TYPE, Create.asResource("mechanical_saw"));

	private AllDamageTypes() {}

}
