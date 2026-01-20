package com.div.expansionskills.skill.impl;

import com.div.expansionskills.ExpansionSkills;
import com.div.expansionskills.skill.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;
import com.div.expansionskills.skill.AutoSkill;
//スキル名は安心感。防御力が20以上なら5秒に2ハートHPを回復する。じつはとても強い
@AutoSkill(numericId = 160)
public class ReassuranceSkill implements ExSkill {

    private static final ResourceLocation ID =
            new ResourceLocation(ExpansionSkills.MODID, "reassurance");

    @Override
    public ResourceLocation id() {
        return ID;
    }
    public SkillRarity rarity() {
        return SkillRarity.RARE;
    }
    @Override
    public EnumSet<SkillTrigger> triggers() {
        return EnumSet.of(SkillTrigger.PASSIVE_TICK);
    }

    @Override
    public EnumSet<SkillSlot> validSlots() {
        return EnumSet.of(SkillSlot.CHEST);
    }

    @Override
    public EnumSet<SkillSlot> allowedAttachSlots() {
        return EnumSet.of(SkillSlot.CHEST);
    }

    @Override
    public SkillRole role() {
        return SkillRole.ACTIVE;
    }
    @Override
    public SkillCategory tooltipCategory() {
        return SkillCategory.PASSIVE;
    }

    @Override
    public void onTick(SkillContext ctx) {
        Player player = ctx.getPlayer();
        if (player == null) return;
        if (player.level().isClientSide()) return;

        // 条件：防御力20以上（防具などで増える最終値）
        if (player.getArmorValue() < 20) {
            return;
        }

        // 5秒に1回
        ctx.setCooldownTicks(100);

        // 緩やかに回復：2ハート = 4.0F
        if (player.getHealth() < player.getMaxHealth()) {
            player.heal(4.0F);
        }
    }
}