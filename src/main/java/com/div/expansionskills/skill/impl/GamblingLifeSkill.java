package com.div.expansionskills.skill.impl;

import com.div.expansionskills.ExpansionSkills;
import com.div.expansionskills.skill.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import java.util.EnumSet;
import java.util.List;

import com.div.expansionskills.skill.AutoSkill;

// スキル名命がけの賭博、攻撃するたび確率で爆発する
// 爆発の自傷ダメージは最大体力35%+現在体力35%+12ダメージ
// ちゃんと対策しても多分死ぬ
@AutoSkill(numericId = 200)
public class GamblingLifeSkill implements ExSkill {

    private static final ResourceLocation ID =
            new ResourceLocation(ExpansionSkills.MODID, "gambling_life");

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
        return EnumSet.of(SkillSlot.ANY);
    }

    @Override
    public EnumSet<SkillSlot> allowedAttachSlots() {
        return EnumSet.of(SkillSlot.ANY);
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
    public void onAttack(SkillContext ctx, LivingHurtEvent event) {
        Player player = ctx.getPlayer();
        if (player == null) return;
        if (player.level().isClientSide()) return;

        // 自爆確率（Lv1=7%, Lv3=4%）
        int lv = Math.max(ctx.getLevel(), 1);
        float chance = calcChance(lv);

        if (player.getRandom().nextFloat() < chance) {
            Level level = player.level();

            // “大爆発”感：TNT(4)より大きめ。必要ならここだけ調整。
            float power = 8.0F;

            level.explode(
                    player,
                    player.getX(),
                    player.getY(),
                    player.getZ(),
                    power,
                    Level.ExplosionInteraction.NONE
            );

            // 爆発による自傷ダメージ（仕様）
            // 最大体力35% + 現在体力35% + 12
            float selfDamage = (player.getMaxHealth() * 0.35F) + (player.getHealth() * 0.35F) + 12.0F;
            DamageSource src = player.damageSources().generic();
            player.hurt(src, selfDamage);
        }
    }

    @Override
    public List<String> tooltipDescriptionKeys() {
        var rl = id();
        return List.of(
                "skill." + rl.getNamespace() + "." + rl.getPath() + ".desc.1",
                "skill." + rl.getNamespace() + "." + rl.getPath() + ".desc.2",
                "skill." + rl.getNamespace() + "." + rl.getPath() + ".desc.3"
        );
    }

    private static float calcChance(int lv) {
        // Lv1=0.07, Lv2=0.055, Lv3=0.04, Lv4+=0.04（下限4%）
        float c = 0.07F - (lv - 1) * 0.015F;
        if (c < 0.04F) c = 0.04F;
        return c;
    }
}
