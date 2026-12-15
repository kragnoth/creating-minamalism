package com.simibubi.create.content.contraptions.render;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.content.contraptions.Contraption;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Port of Create's ClientContraption (C1a), structure part only: the client-side render cache of a
 * {@link Contraption}, created lazily by the renderer ({@link Contraption#getOrCreateClientContraptionLazy()}).
 * <p>
 * Create keeps a {@code VirtualRenderWorld} with the moved block entities and Flywheel visuals here. The port draws
 * block models only ({@link ContraptionEntityRenderer}); this holds that renderer's cache (an opaque object, so this
 * class names no client-only types and stays safe to load on a server) and a dirty flag. Block entities on
 * contraptions are not drawn yet: {@link #getBlockEntity} returns null.
 */
public class ClientContraption {

	public final Contraption contraption;
	/** The renderer's per-structure cache; rebuilt when {@link #structureDirty}. */
	public volatile @Nullable Object renderCache;
	public volatile boolean structureDirty = true;

	public ClientContraption(Contraption contraption) {
		this.contraption = contraption;
	}

	/** Create: rebuild the render level and relight. Here: rebuild the structure cache. */
	public void resetRenderLevel() {
		structureDirty = true;
	}

	/** Create: rebuild the main mesh. */
	public void invalidateStructure() {
		structureDirty = true;
	}

	/** Create: rebuild child visuals (block entities, actors); none are drawn yet. */
	public void invalidateChildren() {}

	/** Create: the client-side copy of a moved block entity. Not kept yet. */
	public @Nullable BlockEntity getBlockEntity(BlockPos localPos) {
		return null;
	}

}
