package com.div.expansionskills.skill.impl;

import com.div.expansionskills.ExpansionSkills;
import com.div.expansionskills.skill.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;
import java.util.UUID;

/**
 * public SkillRarity rarity() {
 *     return SkillRarity.[ここで以下のレアリティを設定];
 * }
 * レアリティ一覧
 * COMMON(デフォルト)
 * RARE
 * HYPE
 * EPIC
 * EXTEND
 */
@AutoSkill(numericId = 776)
public class ArmorToughnessEnhanceSkill implements ExSkill {

    private static final ResourceLocation ID =
            new ResourceLocation(ExpansionSkills.MODID, "armor_toughness_enhance");

    private static final UUID U_HEAD  = UUID.fromString("7a6b7c1a-2a6f-4c1d-9c5d-1d3a0a11b201");
    private static final UUID U_CHEST = UUID.fromString("7a6b7c1a-2a6f-4c1d-9c5d-1d3a0a11b202");
    private static final UUID U_LEGS  = UUID.fromString("7a6b7c1a-2a6f-4c1d-9c5d-1d3a0a11b203");
    private static final UUID U_FEET  = UUID.fromString("7a6b7c1a-2a6f-4c1d-9c5d-1d3a0a11b204");

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public SkillRole role() {
        return SkillRole.ACTIVE;
    }

    @Override
    public EnumSet<SkillTrigger> triggers() {
        return EnumSet.of(SkillTrigger.PASSIVE_TICK);
    }

    @Override
    public EnumSet<SkillSlot> validSlots() {
        return EnumSet.of(SkillSlot.HELMET, SkillSlot.CHEST, SkillSlot.LEGS, SkillSlot.BOOTS);
    }

    @Override
    public EnumSet<SkillSlot> allowedAttachSlots() {
        return EnumSet.of(SkillSlot.HELMET, SkillSlot.CHEST, SkillSlot.LEGS, SkillSlot.BOOTS);
    }

    @Override
    public SkillCategory tooltipCategory() {
        return SkillCategory.PASSIVE;
    }

    @Override
    public void onTick(SkillContext ctx) {
        Player player = ctx.getPlayer();
        if (player == null || player.level().isClientSide()) return;

        // 10秒に1回だけ更新（20tps想定）
        if ((player.tickCount % 200) != 0) return;

        int n = Math.max(ctx.getLevel(), 1);
        int bonusToughness = (int) Math.floor(2.0 * n - Math.sqrt(2.0 * n));

        UUID uuid = uuidFor(ctx.getSlot());
        if (uuid == null) return;

        AttributeInstance inst = player.getAttribute(Attributes.ARMOR_TOUGHNESS);
        if (inst == null) return;

        inst.removeModifier(uuid);

        if (bonusToughness <= 0) return;

        inst.addTransientModifier(new AttributeModifier(
                uuid,
                "expansionskills:armor_toughness_enhance",
                bonusToughness,
                AttributeModifier.Operation.ADDITION
        ));
    }

    private static UUID uuidFor(SkillSlot slot) {
        return switch (slot) {
            case HELMET -> U_HEAD;
            case CHEST -> U_CHEST;
            case LEGS -> U_LEGS;
            case BOOTS -> U_FEET;
            default -> null;
        };
    }
}
