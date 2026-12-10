package com.simibubi.create.foundation.utility;

import com.simibubi.create.Create;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Port of Create's CreateLang (the part the goggle tooltips use), on the {@link LangBuilder} stand-in. */
public class CreateLang {

	public static LangBuilder builder() {
		return new LangBuilder(Create.ID);
	}

	public static LangBuilder translate(String langKey, Object... args) {
		return builder().translate(langKey, args);
	}

	public static MutableComponent translateDirect(String key, Object... args) {
		return Component.translatable(Create.ID + "." + key, args);
	}

	public static LangBuilder text(String text) {
		return builder().text(text);
	}

	public static LangBuilder number(double d) {
		return builder().number(d);
	}

}
