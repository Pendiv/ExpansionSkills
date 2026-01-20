package com.div.expansionskills.skill.impl;

import com.div.expansionskills.ExpansionSkills;
import com.div.expansionskills.skill.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;
import com.div.expansionskills.skill.AutoSkill;
//スキル名は電電轟雷。自身に雷が降るが、かわりにレベルに応じたエフェクトを得る
@AutoSkill(numericId = 150)
public class ThunderThunderSkill implements ExSkill {

    private static final ResourceLocation ID =
            new ResourceLocation(ExpansionSkills.MODID, "thunder_thunder");

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public EnumSet<SkillTrigger> triggers() {
        return EnumSet.of(SkillTrigger.RIGHT_CLICK);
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
    public SkillRole role() {
        return SkillRole.ACTIVE;
    }

    @Override
    public void onRightClick(SkillContext ctx) {
        Player player = ctx.getPlayer();
        if (player == null) return;
        if (player.level().isClientSide()) return;

        int lv = Math.max(ctx.getLevel(), 1);

        // クールダウン（10秒）…不要なら0にしてOK
        ctx.setCooldownTicks(200);

        // 雷を自分に落とす（サーバー限定）
        if (player.level() instanceof ServerLevel serverLevel) {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(serverLevel);
            if (bolt != null) {
                bolt.moveTo(player.getX(), player.getY(), player.getZ());
                serverLevel.addFreshEntity(bolt);
            }
        }

        // バフ付与：時間と強さはレベル依存
        // 効果時間：10+lv二乗+5秒
        int duration = 600 + (lv*lv + 5) * 60;

        // アンプ：Lv1=0, Lv2=0, Lv3=1, Lv4=1…（急に強くなり過ぎないよう抑制）
        int amp = (lv >= 3) ? 1 : 0;

        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, duration, amp, true, true));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, duration, amp, true, true));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, duration, amp, true, true));
    }
}