package com.div.expansionskills.registory;

import com.div.expansionskills.ExpansionSkills;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/**
 * ExpansionSkills で使うアイテム用タグ定数。
 *
 * 仕様書 3.1:
 *   - #expansionskills:skill_cores
 *   - #expansionskills:skill_targets_any
 */
public final class ModItemTags {

    private ModItemTags() {}

    /** スキル付与に使う「スキルコア」用タグ */
    public static final TagKey<Item> SKILL_CORES = tag("skill_cores");

    /**
     * 付与対象アイテム用の汎用タグ。
     * まずは「スキルを付けてもいいアイテム全般」をここに入れるイメージ。
     */
    public static final TagKey<Item> SKILL_TARGETS_ANY = tag("skill_targets_any");

    private static TagKey<Item> tag(String name) {
        return ItemTags.create(new ResourceLocation(ExpansionSkills.MODID, name));
    }
}
