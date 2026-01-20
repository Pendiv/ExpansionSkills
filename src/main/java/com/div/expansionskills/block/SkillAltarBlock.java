package com.div.expansionskills.block;

import com.div.expansionskills.blockentity.SkillAltarBlockEntity;
import com.div.expansionskills.registory.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class SkillAltarBlock extends BaseEntityBlock {

    public SkillAltarBlock() {
        super(BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(3.0F, 6.0F)
        );
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SkillAltarBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return createTickerHelper(type, ModBlockEntities.SKILL_ALTAR_BE.get(), SkillAltarBlockEntity::serverTick);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide) return;
        if (!(placer instanceof Player player)) return;

        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof SkillAltarBlockEntity altar) {
            altar.setBaseYawDeg(player.getYRot());
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;

        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof SkillAltarBlockEntity altar)) return InteractionResult.PASS;

        // Core altar: Shift+RightClick
        if (altar.isCoreAltar() && player.isShiftKeyDown()) {
            altar.onCoreShiftRightClick();
            return InteractionResult.CONSUME;
        }

        // Ritual lock
        if (altar.isRitualActive()) return InteractionResult.CONSUME;

        ItemStack held = player.getItemInHand(hand);

        // Place 1 item
        if (!held.isEmpty() && altar.getDisplayStack().isEmpty()) {
            ItemStack one = held.copy();
            one.setCount(1);
            altar.setDisplayStack(one);

            held.shrink(1);
            player.setItemInHand(hand, held);

            altar.setBaseYawDeg(player.getYRot());
            return InteractionResult.CONSUME;
        }

        // Take
        if (held.isEmpty() && !altar.getDisplayStack().isEmpty()) {
            ItemStack stack = altar.getDisplayStack();
            altar.setDisplayStack(ItemStack.EMPTY);
            player.setItemInHand(hand, stack);
            return InteractionResult.CONSUME;
        }

        return InteractionResult.PASS;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            BlockEntity be = level.getBlockEntity(pos);

            // ★重要：心臓が壊れる時は、先に ritual をOFF配布して「回転し続け」を防ぐ
            if (!level.isClientSide && be instanceof SkillAltarBlockEntity altar && altar.isCoreAltar()) {
                altar.clearRitualState(); // broadcast false + lockedTier解除
            }

            // Drop display item (core/normal 共通)
            if (!level.isClientSide && be instanceof SkillAltarBlockEntity altar) {
                ItemStack stack = altar.getDisplayStack();
                if (!stack.isEmpty()) popResource(level, pos, stack);
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
}
