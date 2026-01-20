package com.div.expansionskills.skill.impl;

import com.div.expansionskills.ExpansionSkills;
import com.div.expansionskills.skill.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;
import java.util.UUID;

@AutoSkill(numericId = 775)
public class DefenseReinforcementSkill implements ExSkill {

    private static final ResourceLocation ID =
            new ResourceLocation(ExpansionSkills.MODID, "defense_reinforcement");

    // スロットごとに固定UUID（重複付与・残留防止の要）
    private static final UUID U_HEAD  = UUID.fromString("3b2dcbf0-56c2-4b11-b9d8-9f9f2a25a101");
    private static final UUID U_CHEST = UUID.fromString("3b2dcbf0-56c2-4b11-b9d8-9f9f2a25a102");
    private static final UUID U_LEGS  = UUID.fromString("3b2dcbf0-56c2-4b11-b9d8-9f9f2a25a103");
    private static final UUID U_FEET  = UUID.fromString("3b2dcbf0-56c2-4b11-b9d8-9f9f2a25a104");

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public SkillRole role() {
        return SkillRole.ACTIVE;
    }

    @Override
    public EnumSet<SkillTrigger> triggers() {
        return EnumSet.of(SkillTrigger.PASSIVE_TICK);
    }

    @Override
    public EnumSet<SkillSlot> validSlots() {
        return EnumSet.of(SkillSlot.HELMET, SkillSlot.CHEST, SkillSlot.LEGS, SkillSlot.BOOTS);
    }

    @Override
    public EnumSet<SkillSlot> allowedAttachSlots() {
        return EnumSet.of(SkillSlot.HELMET, SkillSlot.CHEST, SkillSlot.LEGS, SkillSlot.BOOTS);
    }

    @Override
    public SkillCategory tooltipCategory() {
        return SkillCategory.PASSIVE;
    }

    @Override
    public void onTick(SkillContext ctx) {
        Player player = ctx.getPlayer();
        if (player == null || player.level().isClientSide()) return;

        // 10秒に1回だけ更新（20tps想定）
        if ((player.tickCount % 200) != 0) return;

        int n = Math.max(ctx.getLevel(), 1);
        int bonusArmor = (int) Math.floor(n * Math.sqrt(n));

        UUID uuid = uuidFor(ctx.getSlot());
        if (uuid == null) return;

        AttributeInstance inst = player.getAttribute(Attributes.ARMOR);
        if (inst == null) return;

        // 自分のUUIDだけは毎回消してから付け直す（付け替え・レベル変化に追従）
        inst.removeModifier(uuid);

        if (bonusArmor <= 0) return;

        inst.addTransientModifier(new AttributeModifier(
                uuid,
                "expansionskills:defense_reinforcement",
                bonusArmor,
                AttributeModifier.Operation.ADDITION
        ));
    }

    private static UUID uuidFor(SkillSlot slot) {
        return switch (slot) {
            case HELMET -> U_HEAD;
            case CHEST -> U_CHEST;
            case LEGS -> U_LEGS;
            case BOOTS -> U_FEET;
            default -> null;
        };
    }
}
