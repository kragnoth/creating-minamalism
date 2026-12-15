package com.simibubi.create;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.foundation.utility.Lang;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Create's AllTags, in Create's shape so ported code ({@code AllTags.AllBlockTags.BRITTLE.matches(state)}) compiles
 * unchanged. C0 / C1a add only the block tags the contraption code reads; tag keys the port declared earlier in their own
 * classes stay where they are. Add entries (and their {@code data/create/tags} files) as features need them.
 */
public class AllTags {

	public enum NameSpace {
		MOD(Create.ID),
		COMMON("c");

		public final String id;

		NameSpace(String id) {
			this.id = id;
		}

		public Identifier id(String path) {
			return Identifier.fromNamespaceAndPath(this.id, path);
		}

		public Identifier id(Enum<?> entry, @Nullable String pathOverride) {
			return this.id(pathOverride != null ? pathOverride : Lang.asId(entry.name()));
		}
	}

	public enum AllBlockTags {
		BRITTLE,
		MOVABLE_EMPTY_COLLIDER,
		NON_MOVABLE,
		WINDMILL_SAILS;

		public final TagKey<Block> tag;

		AllBlockTags() {
			this(NameSpace.MOD);
		}

		AllBlockTags(NameSpace namespace) {
			this(namespace, null);
		}

		AllBlockTags(NameSpace namespace, @Nullable String pathOverride) {
			this.tag = TagKey.create(Registries.BLOCK, namespace.id(this, pathOverride));
		}

		@SuppressWarnings("deprecation")
		public boolean matches(Block block) {
			return block.builtInRegistryHolder()
				.is(tag);
		}

		public boolean matches(ItemStack stack) {
			return stack != null && stack.getItem() instanceof BlockItem blockItem && matches(blockItem.getBlock());
		}

		public boolean matches(BlockState state) {
			return state.is(tag);
		}
	}

}
