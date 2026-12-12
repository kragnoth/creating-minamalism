package com.simibubi.create.api.data.datamaps;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Data map value ({@code create:blaze_burner_fuel} on the fluid registry) for a fluid a blaze burner can burn from its
 * tank. 1000 mB make one burn: {@code burn_time} ticks of regular (kindled) fuel, or, when {@code superheat_time} is
 * above 0, that many ticks of special (seething) fuel after which the burner carries on with {@code burn_time}
 * ticks of regular fuel.
 * <p>
 * This is the data-driven form of the "Liquid Burner" addon's {@code liquidburner:liquidburning} recipe (fluid,
 * burntime, superheattime); see the notice in {@code licenses/LiquidBurner-NOTICE.md}.
 *
 * @param burnTime       ticks of regular fuel (the fallback after superheating)
 * @param superheatTime  ticks of special fuel, 0 for none
 */
public record BlazeBurnerFluidFuel(int burnTime, int superheatTime) {

	/** Burn time when a data map entry gives none: half a burner's capacity, as Create's special fuel falls back to. */
	public static final int DEFAULT_BURN_TIME = 5000;

	public static final Codec<BlazeBurnerFluidFuel> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.intRange(0, Integer.MAX_VALUE)
			.optionalFieldOf("burn_time", DEFAULT_BURN_TIME)
			.forGetter(BlazeBurnerFluidFuel::burnTime),
		Codec.intRange(0, Integer.MAX_VALUE)
			.optionalFieldOf("superheat_time", 0)
			.forGetter(BlazeBurnerFluidFuel::superheatTime))
		.apply(i, BlazeBurnerFluidFuel::new));

}
