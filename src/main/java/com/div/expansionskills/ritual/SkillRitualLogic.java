package com.div.expansionskills.ritual;

import com.div.expansionskills.registory.ModItems;
import com.div.expansionskills.ritual.RitualTierManager.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import com.div.expansionskills.ritual.RitualTierManager.RitualTierDefinition;
import com.div.expansionskills.ritual.RitualTierManager.HeartBias;
import com.div.expansionskills.ritual.RitualTierManager.AltarItemBias;
import com.div.expansionskills.ritual.RitualTierManager.IngredientSpec;
import com.div.expansionskills.ritual.RitualTierManager.SkillCategory;

import java.util.EnumMap;
import java.util.Map;

public final class SkillRitualLogic {
    private SkillRitualLogic() {}

    public static boolean tryExecuteSkillRitual(
            ServerLevel level,
            BlockPos corePos,
            RitualTierDefinition tier,
            ItemStack heartStack,
            ItemStack[] altarStacks
    ) {
        if (heartStack.isEmpty()) return false; // 心臓アイテムは前提

        // 1) 全埋めゲート
        if (tier.requireAllAltarsFilled) {
            if (tier.altarFillIngredient == null) return false;
            for (ItemStack st : altarStacks) {
                if (st.isEmpty()) return false;
                if (!matches(tier.altarFillIngredient, st)) return false;
            }
        }

        // 2) ベースweights
        EnumMap<SkillCategory, Integer> cat = new EnumMap<>(SkillCategory.class);
        cat.putAll(tier.baseCategoryWeights);

        Map<String, Integer> rarityWeights = tier.baseRarityWeights;

        // 3) heart_biases（category/rarity 上書き）
        for (HeartBias hb : tier.heartBiases) {
            if (matches(hb.heartItem, heartStack)) {
                if (hb.overrideCategoryWeights != null) {
                    cat.clear();
                    cat.putAll(hb.overrideCategoryWeights);
                }
                if (hb.overrideRarityWeights != null) {
                    rarityWeights = hb.overrideRarityWeights;
                }
                break; // 最初に一致したものを採用
            }
        }

        // 4) 祭壇因子加算（負は許すが、最終でclamp）
        if (!tier.altarItemBiases.isEmpty()) {
            for (ItemStack st : altarStacks) {
                if (st.isEmpty()) continue;
                for (AltarItemBias bias : tier.altarItemBiases) {
                    if (matches(bias.item, st)) {
                        add(cat, bias.addCategoryWeights);
                    }
                }
            }
        }

        // 5) clamp（負→0）
        clampNonNegative(cat);

        // 6) 全0なら等確率フォールバック
        if (sum(cat) == 0) {
            cat.put(SkillCategory.NORMAL, 1);
            cat.put(SkillCategory.PASSIVE, 1);
            cat.put(SkillCategory.EXTEND, 1);
        }

        // 7) category roll
        RandomSource r = level.getRandom();
        SkillCategory category = rollCategory(r, cat);

        // 8) rarity roll
        String rarity = rollRarity(r, rarityWeights);

        // 9) skill_id roll
        SkillPoolManager.WeightedPool pool = SkillPoolManager.INSTANCE.get(tier.id, category, rarity);
        int skillId = (pool == null) ? -1 : pool.roll(r);
        if (skillId < 0) {
            // “失敗”にしない：最低限0を入れて落ちないようにする（データ不足はログで気付ける）
            skillId = 0;
        }

        // 10) output rune
        Item outItem = switch (category) {
            case NORMAL -> ModItems.LIGHT_RUNE.get();
            case PASSIVE -> ModItems.SILVER_RUNE.get();
            case EXTEND -> ModItems.STARLIGHT.get();
        };

        ItemStack out = new ItemStack(outItem);
        CompoundTag tag = out.getOrCreateTag();
        tag.putInt("exskills_skill_id", skillId);
        tag.putString("exskills_category", category.id);
        tag.putString("exskills_tier", tier.id.toString());
        tag.putString("exskills_rarity", rarity);

        ItemEntity ent = new ItemEntity(level,
                corePos.getX() + 0.5,
                corePos.getY() + 1.1,
                corePos.getZ() + 0.5,
                out);
        level.addFreshEntity(ent);
        return true;
    }

    // ---------------- helpers ----------------

    private static boolean matches(IngredientSpec spec, ItemStack stack) {
        if (spec.item != null && !stack.is(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(spec.item))) {
            return false;
        }
        if (spec.tag != null) {
            var key = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, spec.tag);
            if (!stack.is(key)) return false;
        }
        if (spec.nbt != null) {
            try {
                CompoundTag want = TagParser.parseTag(spec.nbt);
                CompoundTag got = stack.getTag();
                if (got == null) return false;
                if (!got.equals(want)) return false; // 完全一致
            } catch (Exception ex) {
                // SNBT壊れてたら一致しない扱い
                return false;
            }
        }
        return true;
    }

    private static void add(EnumMap<SkillCategory, Integer> base, EnumMap<SkillCategory, Integer> add) {
        for (SkillCategory c : SkillCategory.values()) {
            base.put(c, base.getOrDefault(c, 0) + add.getOrDefault(c, 0));
        }
    }

    private static void clampNonNegative(EnumMap<SkillCategory, Integer> map) {
        for (SkillCategory c : SkillCategory.values()) {
            int v = map.getOrDefault(c, 0);
            if (v < 0) v = 0;
            map.put(c, v);
        }
    }

    private static int sum(EnumMap<SkillCategory, Integer> map) {
        int s = 0;
        for (int v : map.values()) s += Math.max(0, v);
        return s;
    }

    private static SkillCategory rollCategory(RandomSource r, EnumMap<SkillCategory, Integer> w) {
        int total = sum(w);
        int x = r.nextInt(total);
        int acc = 0;
        for (SkillCategory c : SkillCategory.values()) {
            acc += Math.max(0, w.getOrDefault(c, 0));
            if (x < acc) return c;
        }
        return SkillCategory.NORMAL;
    }

    /**
     * rarity_weights が無ければ「50/50」を維持するために、
     * - mapが空 or nullなら "common"/"rare" を等確率で返す
     */
    private static String rollRarity(RandomSource r, Map<String, Integer> rarityWeights) {
        if (rarityWeights == null || rarityWeights.isEmpty()) {
            return r.nextBoolean() ? "common" : "rare";
        }

        int total = 0;
        for (int v : rarityWeights.values()) total += Math.max(0, v);
        if (total <= 0) {
            return r.nextBoolean() ? "common" : "rare";
        }

        int x = r.nextInt(total);
        int acc = 0;
        for (Map.Entry<String, Integer> e : rarityWeights.entrySet()) {
            acc += Math.max(0, e.getValue());
            if (x < acc) return e.getKey();
        }
        return rarityWeights.keySet().iterator().next();
    }
}
