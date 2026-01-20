package com.div.expansionskills.skill.impl;

import com.div.expansionskills.ExpansionSkills;
import com.div.expansionskills.skill.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.EnumSet;
import com.div.expansionskills.skill.AutoSkill;
// 超激レアスキル。耐久を実質的な無限にする。処理としては、5秒に一度耐久を最大に戻す
@AutoSkill(numericId = 1)
public class InheritedMythSkill implements ExSkill {

    private static final ResourceLocation ID =
            new ResourceLocation(ExpansionSkills.MODID, "inherited_myth");

    @Override
    public ResourceLocation id() {
        return ID;
    }
    public SkillRarity rarity() {
        return SkillRarity.EXTEND;
    }
    @Override
    public EnumSet<SkillTrigger> triggers() {
        return EnumSet.of(SkillTrigger.PASSIVE_TICK);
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
    public SkillCategory tooltipCategory() {
        return SkillCategory.PASSIVE;
    }

    @Override
    public void onTick(SkillContext ctx) {
        Player player = ctx.getPlayer();
        if (player == null) return;
        if (player.level().isClientSide()) return;

        // 5秒に1回だけ動かす（PASSIVEは毎秒なのでクールダウンで間引く）
        // ここで cooldownTicks を設定すると、SkillPassiveTickEvents 側が Capability に書いてくれる設計
        ctx.setCooldownTicks(100);

        ItemStack stack = ctx.getSourceStack();
        if (stack == null || stack.isEmpty()) return;

        if (!stack.isDamageableItem()) return;
        if (stack.getDamageValue() <= 0) return;

        // 耐久最大回復（=ダメージ値を0）
        stack.setDamageValue(0);
    }
}