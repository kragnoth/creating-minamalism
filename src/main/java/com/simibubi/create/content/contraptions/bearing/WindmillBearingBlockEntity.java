package com.simibubi.create.content.contraptions.bearing;

import java.util.Locale;

import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.INamedIconOptions;
import com.simibubi.create.foundation.gui.AllIcons;

/**
 * Placeholder for Create's WindmillBearingBlockEntity: holds only its {@link RotationDirection} enum, which the steam
 * engine (M1) uses for its value box. Contraptions (the windmill bearing itself) are not ported yet; when they are,
 * this file becomes the real block entity and the enum stays where it is.
 */
public final class WindmillBearingBlockEntity {

	private WindmillBearingBlockEntity() {}

	public static enum RotationDirection implements INamedIconOptions {

		CLOCKWISE(AllIcons.I_REFRESH), COUNTER_CLOCKWISE(AllIcons.I_ROTATE_CCW),

		;

		private final String translationKey;
		private final AllIcons icon;

		private RotationDirection(AllIcons icon) {
			this.icon = icon;
			// Create: "create.generic." + Lang.asId(name())
			translationKey = "create.generic." + name().toLowerCase(Locale.ROOT);
		}

		@Override
		public AllIcons getIcon() {
			return icon;
		}

		@Override
		public String getTranslationKey() {
			return translationKey;
		}

	}

}
