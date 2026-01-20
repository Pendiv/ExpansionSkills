package com.div.expansionskills.skill.impl;

import com.div.expansionskills.ExpansionSkills;
import com.div.expansionskills.skill.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

@AutoSkill(numericId = 230)
public class ShortRangeTransferSkill implements ExSkill {

    private static final ResourceLocation ID =
            new ResourceLocation(ExpansionSkills.MODID, "short_range_transfer");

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
        return EnumSet.of(SkillSlot.MAINHAND);
    }

    @Override
    public EnumSet<SkillSlot> allowedAttachSlots() {
        return EnumSet.of(SkillSlot.MAINHAND);
    }

    @Override
    public SkillRole role() {
        return SkillRole.ACTIVE;
    }

    @Override
    public SkillRarity rarity() {
        return SkillRarity.RARE;
    }

    @Override
    public void onRightClick(SkillContext ctx) {
        Player player = ctx.getPlayer();
        Level level = player.level();

        if (level.isClientSide) return;
        if (player.isSpectator()) return;

        // 付与対象：剣 or ピッケル（メインハンド）
        ItemStack main = player.getMainHandItem();
        if (main.isEmpty()) return;

        boolean isSword = main.getItem() instanceof SwordItem;
        boolean isPickaxe = main.getItem() instanceof PickaxeItem;
        if (!isSword && !isPickaxe) return;

        // オフハンド：TNT or マグマバケツ
        ItemStack off = player.getOffhandItem();
        if (off.isEmpty()) return;

        boolean offIsTnt = off.is(Items.TNT);
        boolean offIsLavaBucket = off.is(Items.LAVA_BUCKET);
        if (!offIsTnt && !offIsLavaBucket) return;

        // 距離：基本14m、ピッケルなら+4m
        double maxDist = 14.0 + (isPickaxe ? 4.0 : 0.0);

        Vec3 eye = player.getEyePosition(1.0F);
        Vec3 look = player.getViewVector(1.0F);
        Vec3 end = eye.add(look.scale(maxDist));

        BlockHitResult hit = level.clip(new ClipContext(
                eye, end,
                ClipContext.Block.OUTLINE,
                ClipContext.Fluid.NONE,
                player
        ));

        // ===== マグマバケツ =====
        if (offIsLavaBucket) {
            // 14m以内にブロックが無ければ不発（消費なし）
            if (hit.getType() != HitResult.Type.BLOCK) return;

            BlockPos basePos = hit.getBlockPos();
            Direction face = hit.getDirection();
            BlockPos placePos = basePos.relative(face);

            // 置けないなら不発（消費なし）
            if (!level.isInWorldBounds(placePos)) return;
            if (!level.getBlockState(placePos).isAir()) return;
            if (!player.mayUseItemAt(placePos, face, off)) return;

            level.setBlock(placePos, Blocks.LAVA.defaultBlockState(), 3);

            // マグマバケツ → バケツ（成功時のみ）
            player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new ItemStack(Items.BUCKET));

            ctx.setCooldownTicks(20);
            return;
        }

        // ===== TNT（即爆破 + 地形破壊なし）=====
        Vec3 boomPos;
        if (hit.getType() == HitResult.Type.BLOCK) {
            Vec3 loc = hit.getLocation();
            Vec3 n = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
            boomPos = loc.add(n.scale(0.35)); // 少し外へ
        } else {
            boomPos = end; // 最大距離地点
        }

        // TNT相当の威力=4.0F、火は出さない、地形破壊なし
        level.explode(
                player,
                boomPos.x, boomPos.y, boomPos.z,
                4.0F,
                false,
                Level.ExplosionInteraction.NONE
        );

        // TNT消費（1個）
        off.shrink(1);

        ctx.setCooldownTicks(20);
    }
}
