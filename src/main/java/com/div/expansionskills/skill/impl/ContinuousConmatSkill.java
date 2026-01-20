package com.div.expansionskills.skill.impl;

import com.div.expansionskills.ExpansionSkills;
import com.div.expansionskills.skill.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.food.FoodData;
import net.minecraftforge.event.entity.living.LivingDeathEvent;

import java.util.EnumSet;
import com.div.expansionskills.skill.AutoSkill;

/**
 * 継続戦闘技法:
 * - キル時にHPと満腹度を回復
 */
@AutoSkill(numericId = 140)
public class ContinuousConmatSkill implements ExSkill {

    private static final ResourceLocation ID =
            new ResourceLocation(ExpansionSkills.MODID, "continuous_combat");

    @Override
    public ResourceLocation id() {
        return ID;
    }
    @Override
    public EnumSet<SkillSlot> allowedAttachSlots() {
        return EnumSet.of(SkillSlot.MAINHAND);
    }
    @Override
    public SkillRarity rarity() {
        return SkillRarity.RARE;
    }
    @Override
    public EnumSet<SkillTrigger> triggers() {
        return EnumSet.of(SkillTrigger.ON_KILL);
    }

    @Override
    public EnumSet<SkillSlot> validSlots() {
        // どこに付いていてもOK
        return EnumSet.of(SkillSlot.ANY);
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
    public void onKill(SkillContext ctx, LivingDeathEvent event) {
        var player = ctx.getPlayer();
        if (player == null || player.level().isClientSide()) {
            return;
        }

        int level = Math.max(ctx.getLevel(), 1);

        // HP回復（2 = 1ハート）
        float healAmount = 3.5F * level;
        player.heal(healAmount);

        // 満腹度回復（2 = 肉1個ぶん）
        int foodAmount = 2 * level;
        FoodData foodData = player.getFoodData();
        float saturation = 0.4F * level;
        foodData.eat(foodAmount, saturation);
    }
}