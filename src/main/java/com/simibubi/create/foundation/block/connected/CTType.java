package com.simibubi.create.foundation.block.connected;

import com.simibubi.create.foundation.block.connected.ConnectedTextureBehaviour.CTContext;
import com.simibubi.create.foundation.block.connected.ConnectedTextureBehaviour.ContextRequirement;

import net.minecraft.resources.Identifier;

/** Port of Create's CTType (logic unchanged; 26.1.2 imports, jspecify annotations). */
public interface CTType {
	Identifier getId();

	int getSheetSize();

	ContextRequirement getContextRequirement();

	int getTextureIndex(CTContext context);
}
