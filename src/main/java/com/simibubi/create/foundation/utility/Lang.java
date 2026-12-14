package com.simibubi.create.foundation.utility;

// Adapted from Catnip (MIT, (c) The Create Team; see licenses/Catnip-Ponder-LICENSE) via Create Fly's 26.1 port (CC0).

import java.util.Locale;

/** Stand-in for Catnip's {@code net.createmod.catnip.lang.Lang}. */
public class Lang {
	public static String asId(String name) {
		return name.toLowerCase(Locale.ROOT);
	}

	public static String nonPluralId(String name) {
		String asId = asId(name);
		return asId.endsWith("s") ? asId.substring(0, asId.length() - 1) : asId;
	}

	public static LangBuilder builder(String namespace) {
		return new LangBuilder(namespace);
	}
}
