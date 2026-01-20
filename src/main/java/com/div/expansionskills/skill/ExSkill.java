package com.div.expansionskills.skill;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;

public interface ExSkill {

    ResourceLocation id();

    EnumSet<SkillTrigger> triggers();

    EnumSet<SkillSlot> validSlots();

    EnumSet<SkillSlot> allowedAttachSlots();

    SkillRole role();

    // ========================================================================
    // Tooltip API（省略なし：元のまま）
    // ========================================================================
    default SkillRarity rarity() {
        return SkillRarity.COMMON;
    }
    default SkillCategory tooltipCategory() {
        // 既存実装のまま（ここは今回の修正対象じゃない）
        return triggers().contains(SkillTrigger.PASSIVE_TICK) ? SkillCategory.PASSIVE : SkillCategory.NORMAL;
    }

    default String tooltipNameKey() {
        int n = SkillRegistry.getNumericId(this);
        if (n >= 0) {
            return "skill.Eskills." + n + ".name";
        }
        // 念のため（未登録など）旧形式にフォールバック
        ResourceLocation rl = id();
        return "skill." + rl.getNamespace() + "." + rl.getPath() + ".name";
    }

    default List<String> tooltipDescriptionKeys() {
        int n = SkillRegistry.getNumericId(this);
        if (n < 0) {
            return Collections.emptyList();
        }

        List<String> keys = new ArrayList<>();
        String base = "skill.Eskills." + n + ".desc.";

        // desc.1, desc.2, desc.3 ... を順に探す
        for (int i = 1; i <= 32; i++) { // 上限は保険
            String key = base + i;
            if (!net.minecraft.client.resources.language.I18n.exists(key)) {
                break;
            }
            keys.add(key);
        }

        return keys;
    }



    default Component tooltipName(int level) {
        return Component.translatable(tooltipNameKey());
    }

    default List<Component> tooltipDescription(int level) {
        List<String> keys = tooltipDescriptionKeys();
        if (keys == null || keys.isEmpty()) return Collections.emptyList();

        ArrayList<Component> out = new ArrayList<>(keys.size());
        for (String k : keys) {
            out.add(Component.translatable(k));
        }
        return out;
    }

    // ========================================================================
    // Active skill callbacks
    // ========================================================================

    /** 旧シグネチャ（ctxのみ） */
    default void onRightClick(SkillContext ctx) {}

    /** 旧シグネチャ（ctxのみ） */
    default void onShiftRightClick(SkillContext ctx) {}

    /**
     * 新シグネチャ（イベント付き）。
     * 互換のため、デフォルトは旧シグネチャへ委譲する。
     */
    default void onRightClick(SkillContext ctx, PlayerInteractEvent.RightClickItem event) {
        onRightClick(ctx);
    }

    /** 新シグネチャ（イベント付き）：互換のため旧へ委譲 */
    default void onShiftRightClick(SkillContext ctx, PlayerInteractEvent.RightClickItem event) {
        onShiftRightClick(ctx);
    }

    default void onAttack(SkillContext ctx, LivingHurtEvent event) {}

    default void onHurt(SkillContext ctx, LivingHurtEvent event) {}

    default void onKill(SkillContext ctx, LivingDeathEvent event) {}

    /** PASSIVE_TICK 用（必要になったら中身を実装する） */
    default void onTick(SkillContext ctx) {}

    // ========================================================================
    // Modifier callbacks
    // ========================================================================

    default void modifyCooldown(SkillContext ctx) {}

    default void modifyDamage(SkillContext ctx, LivingHurtEvent event) {}
}
