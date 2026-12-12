package com.simibubi.create.content.kinetics.mixer;

import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;

/** Port of Create's CompactingRecipe ("create:compacting"): a basin recipe the mechanical press runs. */
public class CompactingRecipe extends BasinRecipe {

	public CompactingRecipe(ProcessingRecipeParams params) {
		super(AllRecipeTypes.COMPACTING, params);
	}

}
