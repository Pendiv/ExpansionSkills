package com.div.expansionskills.skill.impl;

import com.div.expansionskills.ExpansionSkills;
import com.div.expansionskills.skill.*;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import java.util.EnumSet;
import java.util.List;

@AutoSkill(numericId = 4)
public class PestClock
        implements ExSkill {

    private static final ResourceLocation ID =
            new ResourceLocation(ExpansionSkills.MODID, "pest_clock");

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public SkillRole role() {
        return SkillRole.ACTIVE;
    }
    @Override
    public SkillRarity rarity() {
        return SkillRarity.EXTEND;
    }
    @Override
    public EnumSet<SkillTrigger> triggers() {
        return EnumSet.of(SkillTrigger.SHIFT_RIGHT_CLICK);
    }

    @Override
    public EnumSet<SkillSlot> validSlots() {
        return EnumSet.of(SkillSlot.MAINHAND);
    }

    @Override
    public EnumSet<SkillSlot> allowedAttachSlots() {
        return EnumSet.of(SkillSlot.MAINHAND);
    }

    @Override
    public SkillCategory tooltipCategory() {
        return SkillCategory.EX;
    }

    @Override
    public void onShiftRightClick(SkillContext ctx, PlayerInteractEvent.RightClickItem event) {
        Player player = ctx.getPlayer();
        if (player == null) return;
        if (player.level().isClientSide()) return;

        int skillLv = Math.max(ctx.getLevel(), 1);

        // クールタイム 15秒
        ctx.setCooldownTicks(15 * 20);

        Level level = player.level();

        // 範囲 20m（半径）
        double radius = 20.0;
        double r2 = radius * radius;

        BlockPos p = player.blockPosition();
        var box = player.getBoundingBox().inflate(radius);

        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, box, e ->
                e.isAlive()
                        && e != player
                        && !e.isAlliedTo(player)
                        && player.canAttack(e)
                        && player.distanceToSqr(e) <= r2
        );

        if (targets.isEmpty()) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            return;
        }

        for (LivingEntity target : targets) {
            MobEffectInstance poison = target.getEffect(MobEffects.POISON);

            // 条件: 毒を持っていない → スキルLvと同値の毒を15秒付与
            if (poison == null) {
                int duration = 15 * 20;
                int amplifier = skillLv - 1;
                target.addEffect(new MobEffectInstance(MobEffects.POISON, duration, amplifier));
                continue;
            }

            // 条件: 毒を持っている → 残りダメージ算出 → Lv * 300% 倍のダメージ → 毒削除
            float remainingPoisonDamage = estimateRemainingPoisonDamage(poison);

            float damage = remainingPoisonDamage * (skillLv * 3.0f);

            // 「防御力などを無視」＝ armor/耐性/軽減を通さないように、直接HPを削る
            // （hurt() を使うと防具や耐性で減る可能性があるため）
            float newHp = target.getHealth() - damage;
            target.removeEffect(MobEffects.POISON);

            if (newHp <= 0.0f) {
                // kill（原因扱いはプレイヤー）
                target.hurt(player.damageSources().playerAttack(player), Float.MAX_VALUE);
            } else {
                target.setHealth(newHp);
            }
        }

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    /**
     * 毒の「残りダメージ」を概算する。
     * Poisonは基本「一定間隔ごとに 1 ダメージ」なので、
     * 残りduration / tickInterval で残りヒット数を出して 1ダメ/ヒットで積む。
     */
    private static float estimateRemainingPoisonDamage(MobEffectInstance poison) {
        int duration = poison.getDuration();
        int amp = poison.getAmplifier();

        // Vanillaの毒：間隔は 25 >> amp（ampが高いほど速い）
        // 下限1tick
        int interval = 25 >> Math.min(amp, 30);
        if (interval < 1) interval = 1;

        int remainingHits = duration / interval;
        if (remainingHits < 0) remainingHits = 0;

        // 1ヒット=1ダメージとして概算
        return (float) remainingHits;
    }
}
