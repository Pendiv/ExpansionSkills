package com.div.expansionskills.skill.impl;

import com.div.expansionskills.ExpansionSkills;
import com.div.expansionskills.skill.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import java.util.EnumSet;

@AutoSkill(numericId = 211)
public class BlinkTeleportSkill implements ExSkill {

    private static final ResourceLocation ID =
            new ResourceLocation(ExpansionSkills.MODID, "blink_teleport");

    @Override
    public ResourceLocation id() { return ID; }

    @Override
    public SkillRole role() { return SkillRole.ACTIVE; } // Tooltip分類とは別。発動は通常スキルとして扱う

    @Override
    public EnumSet<SkillTrigger> triggers() {
        return EnumSet.of(SkillTrigger.RIGHT_CLICK);
    }
    @Override
    public SkillRarity rarity() {
        return SkillRarity.EPIC;
    }
    @Override
    public EnumSet<SkillSlot> allowedAttachSlots() {
        return EnumSet.of(SkillSlot.MAINHAND);
    }

    @Override
    public EnumSet<SkillSlot> validSlots() {
        return EnumSet.of(SkillSlot.MAINHAND);
    }

    /**
     * 通常スキル：右クリックで発動
     * Runtimeが RightClickItem を渡してくる前提の実装。
     * もし RightClickBlock しか来ないなら、Runtime側でこのメソッドが呼ばれるようにするか、
     * あるいは下の「補助メソッド」を RightClickBlock からも呼ぶようにする。
     */
    @Override
    public void onRightClick(SkillContext ctx, PlayerInteractEvent.RightClickItem event) {
        runBlink(ctx, event);
    }

    // ※Ex運用はしないので空でOK（ただしRuntimeが誤ってこっちを呼んでいるなら発動しない）
    @Override
    public void onShiftRightClick(SkillContext ctx, PlayerInteractEvent.RightClickItem event) {
        // no-op
    }

    private void runBlink(SkillContext ctx, PlayerInteractEvent event) {
        Player player = ctx.getPlayer();
        if (player == null) return;
        if (player.level().isClientSide()) return;

        // 「剣に付ける想定」なら残す。道具全般で使いたいならこのifを消す
        if (!(ctx.getSourceStack().getItem() instanceof SwordItem)) return;

        // コスト（必要なら調整）
        if (player.getFoodData().getFoodLevel() <= 0) return;

        Level level = player.level();

        // 視線方向に最大14m
        Vec3 start = player.getEyePosition();
        Vec3 end = start.add(player.getLookAngle().scale(14));

        HitResult hit = level.clip(new ClipContext(
                start, end,
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                player
        ));

        Vec3 target = hit.getLocation();

        // ブロックに当たった場合：当たった面の「手前（空気側）」へずらす
        if (hit.getType() == HitResult.Type.BLOCK && hit instanceof BlockHitResult bhr) {
            Direction dir = bhr.getDirection();
            BlockPos bp = bhr.getBlockPos().relative(dir);
            target = Vec3.atBottomCenterOf(bp);
        }

        // 壁内防止（足元＋頭）
        BlockPos feet = BlockPos.containing(target);
        BlockPos head = feet.above();

        if (!level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()) return;
        if (!level.getBlockState(head).getCollisionShape(level, head).isEmpty()) return;

        // 実行
        player.teleportTo(target.x, target.y, target.z);

        // 空腹消費：FoodData.eat は本来加算用なので、ここが効かない/挙動が怪しいなら別方式に切替
        player.getFoodData().eat(-1, 0);

        // 1秒クール
        ctx.setCooldownTicks(20);

        // 右クリックを消費（他処理と競合しにくく）
        event.setCanceled(true);
        if (event instanceof PlayerInteractEvent.RightClickItem) {
            ((PlayerInteractEvent.RightClickItem) event).setCancellationResult(InteractionResult.SUCCESS);
        } else if (event instanceof PlayerInteractEvent.RightClickBlock) {
            ((PlayerInteractEvent.RightClickBlock) event).setCancellationResult(InteractionResult.SUCCESS);
        }
    }
}
