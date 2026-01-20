package com.div.expansionskills.skill.impl;

import com.div.expansionskills.ExpansionSkills;
import com.div.expansionskills.skill.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;

@AutoSkill(numericId = 2)
public class WingsOfFreedomSkill implements ExSkill {

    private static final ResourceLocation ID =
            new ResourceLocation(ExpansionSkills.MODID, "wings_of_freedom");

    @Override
    public ResourceLocation id() {
        return ID;
    }
    @Override
    public SkillRarity rarity() {
        return SkillRarity.EXTEND;
    }
    @Override
    public EnumSet<SkillTrigger> triggers() {
        return EnumSet.of(SkillTrigger.PASSIVE_TICK);
    }

    @Override
    public SkillRole role() {
        return SkillRole.ACTIVE;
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
    public SkillCategory tooltipCategory() {
        return SkillCategory.PASSIVE;
    }

    @Override
    public void onTick(SkillContext ctx) {
        Player player = ctx.getPlayer();
        if (player == null || player.level().isClientSide()) return;

        if (!player.getAbilities().mayfly) {
            player.getAbilities().mayfly = true;
            player.onUpdateAbilities();
        }
    }
}
