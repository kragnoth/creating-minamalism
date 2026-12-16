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

import com.simibubi.create.api.contraption.storage.item.MountedItemStorage;
import com.simibubi.create.api.contraption.storage.item.MountedItemStorageType;
import com.simibubi.create.api.registry.CreateRegistries;
import net.minecraft.world.item.Item;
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

	public enum AllMountedItemStorageTypeTags { // C1s1
		INTERNAL,
		FUEL_BLACKLIST;

		public final TagKey<MountedItemStorageType<?>> tag;

		AllMountedItemStorageTypeTags() {
			this(NameSpace.MOD);
		}

		AllMountedItemStorageTypeTags(NameSpace namespace) {
			this(namespace, null);
		}

		AllMountedItemStorageTypeTags(NameSpace namespace, @Nullable String pathOverride) {
			this.tag = TagKey.create(CreateRegistries.MOUNTED_ITEM_STORAGE_TYPE, namespace.id(this, pathOverride));
		}

		public boolean matches(MountedItemStorage storage) {
			return this.matches(storage.type);
		}

		public boolean matches(MountedItemStorageType<?> type) {
			return type.is(this.tag);
		}
	}

	public enum AllItemTags { // E1: Create's item tags, as they get ported
		DISPENSE_BEHAVIOR_WRAP_BLACKLIST, // C2m
		PRESSURIZED_AIR_SOURCES;

		public final TagKey<Item> tag;

		AllItemTags() {
			this.tag = TagKey.create(Registries.ITEM, NameSpace.MOD.id(this, null));
		}

		public boolean matches(ItemStack stack) {
			return stack.is(tag);
		}
	}
	public enum AllBlockTags {
		BRITTLE,
		MOVABLE_EMPTY_COLLIDER,
		NON_MOVABLE,
		CHEST_MOUNTED_STORAGE, // C1s1
		SIMPLE_MOUNTED_STORAGE, // C1s1
		FALLBACK_MOUNTED_STORAGE_BLACKLIST, // C1s1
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
