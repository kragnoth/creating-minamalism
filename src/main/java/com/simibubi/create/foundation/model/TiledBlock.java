package com.simibubi.create.foundation.model;

/**
 * Marker for blocks whose textures wider than 16 px are sheets of tiles (128 px = 8x8 blocks),
 * spread seamlessly over the world grid by {@link TiledBlockStateModel}. Same idea as
 * Rust and Rebar's TiledModel.
 */
public interface TiledBlock {
}
