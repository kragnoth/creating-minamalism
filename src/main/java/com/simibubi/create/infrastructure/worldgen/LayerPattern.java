package com.simibubi.create.infrastructure.worldgen;

import java.util.List;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration.TargetBlockState;

/**
 * Port of Create's {@code LayerPattern}: an ordered pool of weighted {@link Layer}s that a
 * {@link LayeredOreFeature} stacks into one striated blob (for example crimsite / tuff / deepslate / limestone).
 * <p>
 * 26.1.2 / port changes: the pattern is read from JSON only. Create's in-code {@code Builder} (Registrate
 * {@code NonNullSupplier}s, Catnip {@code Couple}) and {@code AllLayerPatterns} existed to feed Create's datagen,
 * which the port does not have; the patterns live in {@code tools/worldgen/gen_worldgen.py}, which writes the
 * JSON in {@code data/create/worldgen}. The codec and the rolling logic are Create's.
 */
public class LayerPattern {
	public static final Codec<LayerPattern> CODEC = Codec.list(Layer.CODEC)
		.xmap(LayerPattern::new, pattern -> pattern.layers);

	public final List<Layer> layers;

	public LayerPattern(List<Layer> layers) {
		this.layers = layers;
	}

	/** Picks the next layer by weight; never the same layer twice in a row. */
	public Layer rollNext(@Nullable Layer previous, RandomSource random) {
		int totalWeight = 0;
		for (Layer layer : layers)
			if (layer != previous)
				totalWeight += layer.weight;
		int rolled = random.nextInt(totalWeight);

		for (Layer layer : layers) {
			if (layer == previous)
				continue;
			rolled -= layer.weight;
			if (rolled < 0)
				return layer;
		}
		return null;
	}

	public static class Layer {
		public static final Codec<Layer> CODEC = RecordCodecBuilder.create(instance -> {
			return instance.group(
				Codec.list(Codec.list(TargetBlockState.CODEC))
					.fieldOf("targets")
					.forGetter(layer -> layer.targets),
				Codec.intRange(0, Integer.MAX_VALUE)
					.fieldOf("min_size")
					.forGetter(layer -> layer.minSize),
				Codec.intRange(0, Integer.MAX_VALUE)
					.fieldOf("max_size")
					.forGetter(layer -> layer.maxSize),
				Codec.intRange(0, Integer.MAX_VALUE)
					.fieldOf("weight")
					.forGetter(layer -> layer.weight)
			).apply(instance, Layer::new);
		});

		/** Each entry is one block choice (a stone target and a deepslate target, or one nether target). */
		public final List<List<TargetBlockState>> targets;
		public final int minSize;
		public final int maxSize;
		public final int weight;

		public Layer(List<List<TargetBlockState>> targets, int minSize, int maxSize, int weight) {
			this.targets = targets;
			this.minSize = minSize;
			this.maxSize = maxSize;
			this.weight = weight;
		}

		public List<TargetBlockState> rollBlock(RandomSource random) {
			if (targets.size() == 1)
				return targets.get(0);
			return targets.get(random.nextInt(targets.size()));
		}
	}
}
