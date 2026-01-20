package com.div.expansionskills.skill.impl;

import com.div.expansionskills.ExpansionSkills;
import com.div.expansionskills.skill.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import java.util.EnumSet;

@AutoSkill(numericId = 223)
public class InstantBrewPoisonSkill implements ExSkill {

    private static final ResourceLocation ID =
            new ResourceLocation(ExpansionSkills.MODID, "instant_brew_poison");

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public EnumSet<SkillTrigger> triggers() {
        return EnumSet.of(SkillTrigger.RIGHT_CLICK);
    }

    @Override
    public SkillRole role() {
        return SkillRole.ACTIVE;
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
    public void onRightClick(SkillContext ctx, PlayerInteractEvent.RightClickItem event) {
        Player player = ctx.getPlayer();
        if (player == null || player.level().isClientSide()) return;

        Level level = player.level();

        int skillLv = Math.max(ctx.getLevel(), 1);
        int durationTicks = (skillLv * 15 + 30) * 20;
        int amplifier = skillLv - 1;

        // スプラッシュポーション生成
        ItemStack potion = new ItemStack(Items.SPLASH_POTION);
        potion.getOrCreateTag().putString("Potion", "minecraft:water");

        MobEffectInstance poison =
                new MobEffectInstance(MobEffects.POISON, durationTicks, amplifier);

        net.minecraft.world.item.alchemy.PotionUtils.setCustomEffects(
                potion, java.util.List.of(poison)
        );

        // 投擲
        Vec3 look = player.getLookAngle();
        var entity = new net.minecraft.world.entity.projectile.ThrownPotion(level, player);
        entity.setItem(potion);
        entity.shoot(look.x, look.y, look.z, 1.2F, 0.5F);
        level.addFreshEntity(entity);

        ctx.setCooldownTicks(20);
        event.setCanceled(true);
    }
}
