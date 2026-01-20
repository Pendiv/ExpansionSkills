package com.div.expansionskills.skill.impl;

import com.div.expansionskills.ExpansionSkills;
import com.div.expansionskills.skill.AutoSkill;
import com.div.expansionskills.skill.ExSkill;
import com.div.expansionskills.skill.SkillContext;
import com.div.expansionskills.skill.SkillRole;
import com.div.expansionskills.skill.SkillSlot;
import com.div.expansionskills.skill.SkillTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import java.util.EnumSet;

/**
 * 放火魔:
 * - 火打石と打ち金に付与想定
 * - メインハンドで攻撃すると対象を発火させる
 */
@AutoSkill(numericId = 110)
public class ArsonistSkill implements ExSkill {

    private static final ResourceLocation ID =
            new ResourceLocation(ExpansionSkills.MODID, "arsonist");

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public EnumSet<SkillTrigger> triggers() {
        return EnumSet.of(SkillTrigger.ON_ATTACK);
    }

    @Override
    public EnumSet<SkillSlot> validSlots() {
        return EnumSet.of(SkillSlot.MAINHAND);
    }

    @Override
    public SkillRole role() {
        return SkillRole.ACTIVE;
    }

    @Override
    public EnumSet<SkillSlot> allowedAttachSlots() {
        return EnumSet.of(SkillSlot.MAINHAND);
    }

    @Override
    public void onAttack(SkillContext ctx, LivingHurtEvent event) {
        var player = ctx.getPlayer();
        if (player == null || player.level().isClientSide()) return;

        if (!ctx.getSourceStack().is(Items.FLINT_AND_STEEL)) return;

        LivingEntity target = event.getEntity();

        int level = Math.max(ctx.getLevel(), 1);
        int seconds = 3 * level;
        target.setSecondsOnFire(seconds);

        }
    }


