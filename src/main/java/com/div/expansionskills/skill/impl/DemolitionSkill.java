package com.div.expansionskills.skill.impl;

import com.div.expansionskills.ExpansionSkills;
import com.div.expansionskills.skill.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingDeathEvent;

import java.util.EnumSet;
import com.div.expansionskills.skill.AutoSkill;

/**
 * 発破:
 * - プレイヤーがキルを取った位置で爆発を起こす
 * - QOLが下がるので地形破壊は無し
 */
@AutoSkill(numericId = 130)
public class DemolitionSkill implements ExSkill {

    private static final ResourceLocation ID =
            new ResourceLocation(ExpansionSkills.MODID, "demolition");

    @Override
    public ResourceLocation id() {
        return ID;
    }
    @Override
    public EnumSet<SkillSlot> allowedAttachSlots() {
        return EnumSet.of(SkillSlot.MAINHAND);
    }
    @Override
    public EnumSet<SkillTrigger> triggers() {
        return EnumSet.of(SkillTrigger.ON_KILL);
    }

    @Override
    public EnumSet<SkillSlot> validSlots() {
        // どこに付いていても発動可能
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
        if (player == null) {
            return;
        }
        LivingEntity victim = event.getEntity();
        Level level = victim.level();

        if (level.isClientSide()) {
            return;
        }

        int skillLevel = Math.max(ctx.getLevel(), 1);
        // 爆発威力はレベルに応じて少し伸ばす（TNT=4.0 くらいをイメージ）
        float power = 2.5F + skillLevel;

        level.explode(
                player,
                victim.getX(),
                victim.getY(),
                victim.getZ(),
                power,
                Level.ExplosionInteraction.NONE
        );
    }
}