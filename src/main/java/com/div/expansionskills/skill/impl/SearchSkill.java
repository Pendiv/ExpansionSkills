package com.div.expansionskills.skill.impl;

import com.div.expansionskills.ExpansionSkills;
import com.div.expansionskills.skill.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;

import java.util.EnumSet;
import java.util.List;
import com.div.expansionskills.skill.AutoSkill;

/**
 * サーチ:
 * - ヘルメットに付与
 * - PASSIVE_TICK で周囲 18m の敵に発光を付与し続ける
 * - レベルの概念無し
 */
@AutoSkill(numericId = 120)
public class SearchSkill implements ExSkill {

    private static final ResourceLocation ID =
            new ResourceLocation(ExpansionSkills.MODID, "search");

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public EnumSet<SkillTrigger> triggers() {
        return EnumSet.of(SkillTrigger.PASSIVE_TICK);
    }

    @Override
    public EnumSet<SkillSlot> validSlots() {
        // 頭装備に付いているときだけ有効
        return EnumSet.of(SkillSlot.HELMET);
    }

    @Override
    public EnumSet<SkillSlot> allowedAttachSlots() {
        // 付与位置もヘルメット限定
        return EnumSet.of(SkillSlot.HELMET);
    }
    @Override
    public SkillCategory tooltipCategory() {
        return SkillCategory.PASSIVE;
    }

    @Override
    public SkillRole role() {
        return SkillRole.ACTIVE;
    }

    @Override
    public void onTick(SkillContext ctx) {
        var player = ctx.getPlayer();
        var level = player.level();
        if (level.isClientSide()) {
            return;
        }

        int skillLevel = Math.max(ctx.getLevel(), 1);
        double radius = 18.0D;
        int duration = 40; // 2秒程度を定期的に更新

        var aabb = player.getBoundingBox().inflate(radius);
        List<LivingEntity> targets = level.getEntitiesOfClass(
                LivingEntity.class,
                aabb,
                e -> e instanceof Enemy && e.isAlive() && e != player
        );

        for (LivingEntity target : targets) {
            target.addEffect(new MobEffectInstance(
                    MobEffects.GLOWING,
                    duration,
                    0,
                    true,   // ambient
                    false   // showParticles
            ));
        }
    }
}