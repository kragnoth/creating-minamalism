package com.simibubi.create.foundation.lib.render;

import java.util.Objects;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;

/**
 * Catnip's SpriteShiftEntry (same API): a pair of block-atlas sprites, used by {@link SuperByteBuffer#shiftUV} to
 * move a model's UVs from the original texture onto the target (belt scrolling, connected-texture sheets).
 * <p>
 * Port change: sprites are looked up from the block atlas on first use and re-resolved after a resource reload
 * ({@link #invalidateAll}) instead of through a texture-stitch hook.
 */
public class SpriteShiftEntry {

	private @Nullable Identifier originalLocation;
	private @Nullable Identifier targetLocation;
	private @Nullable TextureAtlasSprite original;
	private @Nullable TextureAtlasSprite target;

	public void set(Identifier originalLocation, Identifier targetLocation) {
		this.originalLocation = originalLocation;
		this.targetLocation = targetLocation;
		original = null;
		target = null;
	}

	public Identifier getOriginalResourceLocation() {
		return Objects.requireNonNull(originalLocation);
	}

	public Identifier getTargetResourceLocation() {
		return Objects.requireNonNull(targetLocation);
	}

	public TextureAtlasSprite getOriginal() {
		if (original == null)
			original = sprite(getOriginalResourceLocation());
		return original;
	}

	public TextureAtlasSprite getTarget() {
		if (target == null)
			target = sprite(getTargetResourceLocation());
		return target;
	}

	public float getTargetU(float localU) {
		return getTarget().getU(getUnInterpolatedU(getOriginal(), localU));
	}

	public float getTargetV(float localV) {
		return getTarget().getV(getUnInterpolatedV(getOriginal(), localV));
	}

	/** Drops the resolved sprites; they are looked up again on next use. Public for CTSpriteShifter (port). */
	public void invalidate() {
		original = null;
		target = null;
	}

	public static float getUnInterpolatedU(TextureAtlasSprite sprite, float u) {
		return (u - sprite.getU0()) / (sprite.getU1() - sprite.getU0());
	}

	public static float getUnInterpolatedV(TextureAtlasSprite sprite, float v) {
		return (v - sprite.getV0()) / (sprite.getV1() - sprite.getV0());
	}

	private static TextureAtlasSprite sprite(Identifier location) {
		return Minecraft.getInstance()
			.getAtlasManager()
			.getAtlasOrThrow(AtlasIds.BLOCKS)
			.getSprite(location);
	}

}
