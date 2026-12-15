package com.simibubi.create.content.trains.entity;

import com.simibubi.create.content.contraptions.Contraption;

/**
 * Placeholder for Create's train carriage contraption, under Create's name and package. Trains are not ported, so no
 * instance ever exists; the class is here so addons that check {@code contraption instanceof CarriageContraption}
 * (Sophisticated Core's client {@code ContraptionHelper}, when a Sophisticated storage on a contraption is opened or
 * synced) get {@code false} instead of a {@code NoClassDefFoundError}. Replaced by Create's class if trains are ported.
 */
public abstract class CarriageContraption extends Contraption {

	private CarriageContraption() {}

}
