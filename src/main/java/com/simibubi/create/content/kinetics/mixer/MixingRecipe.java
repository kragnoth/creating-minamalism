package com.simibubi.create.content.kinetics.mixer;

import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;

/** Port of Create's MixingRecipe ("create:mixing"). */
public class MixingRecipe extends BasinRecipe {

	public MixingRecipe(ProcessingRecipeParams params) {
		super(AllRecipeTypes.MIXING, params);
	}

}
