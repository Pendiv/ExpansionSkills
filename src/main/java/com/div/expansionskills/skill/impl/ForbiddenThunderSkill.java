package com.div.expansionskills.skill.impl;

import com.div.expansionskills.ExpansionSkills;
import com.div.expansionskills.skill.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.EnumSet;
//圧倒的製圧力+終盤まで通用する瞬間火力
//Shift右クリックで周囲に攻撃力参照の雷を降らす
@AutoSkill(numericId = 212)
public class ForbiddenThunderSkill implements ExSkill {

    private static final ResourceLocation ID =
            new ResourceLocation(ExpansionSkills.MODID, "forbidden_thunder");

    @Override
    public ResourceLocation id() { return ID; }
    @Override
    public SkillRarity rarity() {
        return SkillRarity.HYPE;
    }
    @Override
    public SkillRole role() { return SkillRole.ACTIVE; }

    @Override
    public EnumSet<SkillTrigger> triggers() {
        return EnumSet.of(SkillTrigger.SHIFT_RIGHT_CLICK);
    }

    @Override
    public EnumSet<SkillSlot> allowedAttachSlots() {
        return EnumSet.of(SkillSlot.MAINHAND);
    }

    @Override
    public EnumSet<SkillSlot> validSlots() {
        return EnumSet.of(SkillSlot.MAINHAND);
    }

    @Override
    public void onShiftRightClick(SkillContext ctx, PlayerInteractEvent.RightClickItem event) {
        Player player = ctx.getPlayer();
        if (player == null || player.level().isClientSide()) return;
        if (!(ctx.getSourceStack().getItem() instanceof SwordItem)) return;

        int lv = Math.min(ctx.getLevel(), 5);
        double radius = 14 + lv;

        Level level = player.level();

        AABB area = new AABB(
                player.getX() - radius, player.getY() - radius, player.getZ() - radius,
                player.getX() + radius, player.getY() + radius, player.getZ() + radius
        );

        double atk = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        double mul = Math.min(1.5 + lv * 0.5, 2.5);
        float damage = (float)(atk * mul);

        for (LivingEntity e : level.getEntitiesOfClass(
                LivingEntity.class, area,
                ent -> ent != player && ent.isAlive()
        )) {
            // 視覚用 雷
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
            if (bolt != null) {
                bolt.moveTo(e.position());
                level.addFreshEntity(bolt);
            }

            // ダメージは独立
            e.hurt(level.damageSources().lightningBolt(), damage);
        }

        ctx.setCooldownTicks(20);
        event.setCanceled(true);
    }
}
