package com.simibubi.create.infrastructure.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Minimal stand-in for Create's config tree (CServer/CKinetics). Only the values the
 * ported kinetic core reads are exposed. Registered as COMMON so it is always loaded.
 */
public class AllConfigs {

	private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

	static {
		BUILDER.push("kinetics");
	}

	public static final ModConfigSpec.IntValue MAX_ROTATION_SPEED = BUILDER
		.comment("Maximum allowed rotation speed for any kinetic block (RPM).")
		.defineInRange("maxRotationSpeed", 256, 64, 4096);

	public static final ModConfigSpec.IntValue KINETIC_VALIDATION_FREQUENCY = BUILDER
		.comment("Ticks between validation checks of kinetic sources.")
		.defineInRange("kineticValidationFrequency", 60, 5, 1200);

	public static final ModConfigSpec.IntValue MEDIUM_SPEED = BUILDER
		.comment("Minimum speed of rotation to be considered 'medium' (RPM).")
		.defineInRange("mediumSpeed", 30, 1, 4096);

	public static final ModConfigSpec.IntValue FAST_SPEED = BUILDER
		.comment("Minimum speed of rotation to be considered 'fast' (RPM).")
		.defineInRange("fastSpeed", 100, 1, 65535);

	static {
		BUILDER.pop();
	}

	public static final ModConfigSpec SPEC = BUILDER.build();

	public static int maxRotationSpeed() {
		return SPEC.isLoaded() ? MAX_ROTATION_SPEED.get() : MAX_ROTATION_SPEED.getDefault();
	}

	public static int kineticValidationFrequency() {
		return SPEC.isLoaded() ? KINETIC_VALIDATION_FREQUENCY.get() : KINETIC_VALIDATION_FREQUENCY.getDefault();
	}

	public static int mediumSpeed() {
		return SPEC.isLoaded() ? MEDIUM_SPEED.get() : MEDIUM_SPEED.getDefault();
	}

	public static int fastSpeed() {
		return SPEC.isLoaded() ? FAST_SPEED.get() : FAST_SPEED.getDefault();
	}

}
