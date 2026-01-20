package com.div.expansionskills.ritual;

import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Objects;

/**
 * Matches heart item by:
 * - item: exact item id (optional)
 * - tag: item tag (optional)
 * - nbt: exact SNBT (optional, full match on tag structure)
 *
 * Any missing field is ignored. If both item and tag are absent, it's invalid.
 */
public final class HeartItemMatcher {

    private final Item exactItem; // nullable
    private final ResourceLocation tagId; // nullable
    private final CompoundTag requiredNbt; // nullable

    private HeartItemMatcher(Item exactItem, ResourceLocation tagId, CompoundTag requiredNbt) {
        this.exactItem = exactItem;
        this.tagId = tagId;
        this.requiredNbt = requiredNbt;
    }

    public static HeartItemMatcher fromJson(JsonObject obj, ResourceLocation ctxId) {
        Item item = null;
        ResourceLocation tag = null;
        CompoundTag nbt = null;

        if (obj.has("item")) {
            String s = GsonHelper.getAsString(obj, "item");
            ResourceLocation id = ResourceLocation.tryParse(s);
            if (id == null) throw new IllegalArgumentException(ctxId + ": invalid heart_item.item: " + s);
            item = BuiltInRegistries.ITEM.get(id);
            if (item == null) throw new IllegalArgumentException(ctxId + ": unknown heart_item.item: " + s);
        }
        if (obj.has("tag")) {
            String s = GsonHelper.getAsString(obj, "tag");
            ResourceLocation id = ResourceLocation.tryParse(s);
            if (id == null) throw new IllegalArgumentException(ctxId + ": invalid heart_item.tag: " + s);
            tag = id;
        }
        if (obj.has("nbt")) {
            String s = GsonHelper.getAsString(obj, "nbt");
            try {
                nbt = TagParser.parseTag(s);
            } catch (Exception ex) {
                throw new IllegalArgumentException(ctxId + ": invalid heart_item.nbt SNBT: " + s, ex);
            }
        }

        if (item == null && tag == null) {
            throw new IllegalArgumentException(ctxId + ": heart_item must specify 'item' or 'tag'");
        }

        return new HeartItemMatcher(item, tag, nbt);
    }

    public boolean matches(ItemStack stack) {
        if (stack.isEmpty()) return false;

        if (exactItem != null && stack.getItem() != exactItem) return false;
        if (tagId != null && !stack.is(ItemTags.create(tagId))) return false;

        if (requiredNbt != null) {
            CompoundTag tag = stack.getTag();
            if (tag == null) return false;
            if (!Objects.equals(tag, requiredNbt)) return false;
        }

        return true;
    }
}
