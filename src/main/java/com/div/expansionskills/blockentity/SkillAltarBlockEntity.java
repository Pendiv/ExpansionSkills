package com.div.expansionskills.blockentity;

import com.div.expansionskills.registory.ModBlockEntities;
import com.div.expansionskills.ritual.RitualTierManager;
import com.div.expansionskills.ritual.SkillRitualLogic;
import com.div.expansionskills.ritual.RitualTierManager.RitualTierDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class SkillAltarBlockEntity extends BlockEntity {

    private ItemStack displayStack = ItemStack.EMPTY;

    private float baseYawDeg = 0.0f;
    private boolean ritualActive = false;

    /** ロック中tier（nullなら未ロック） */
    @Nullable
    private ResourceLocation lockedTierId = null;

    /** 5秒監視用 */
    private long lastVerifyGameTime = 0L;

    public SkillAltarBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SKILL_ALTAR_BE.get(), pos, state);
    }

    // ======================================================================
    // 基本：表示アイテム
    // ======================================================================

    public ItemStack getDisplayStack() {
        return displayStack;
    }

    public void setDisplayStack(ItemStack stack) {
        this.displayStack = stack;
        setChanged();
        syncToClient();
    }

    public float getBaseYawDeg() {
        return baseYawDeg;
    }

    public void setBaseYawDeg(float yawDeg) {
        this.baseYawDeg = yawDeg;
        setChanged();
        syncToClient();
    }

    public boolean isRitualActive() {
        return ritualActive;
    }

    public void setRitualActive(boolean active) {
        if (this.ritualActive == active) return;
        this.ritualActive = active;
        setChanged();
        syncToClient();
    }

    public boolean isCoreAltar() {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(getBlockState().getBlock());
        return id != null && "core_skill_altar".equals(id.getPath());
    }

    /**
     * レンダリング用：現在の表示回転（度数法）
     * ritualActive=trueなら 18秒で1回転（=360tickで360度）
     */
    public float getRenderYawDeg(float partialTick) {
        if (!ritualActive) return baseYawDeg;
        if (level == null) return baseYawDeg;

        float t = (level.getGameTime() + partialTick);
        return (t % 360.0f);
    }

    // ======================================================================
    // Core操作（Block側から呼ばれる）
    // ======================================================================

    /** Shift右クリックで起動 */
    public void onCoreShiftRightClick() {
        if (level == null || level.isClientSide) return;
        if (!isCoreAltar()) return;

        // まずtier探索＆ロック（一致しなければclear）
        RitualTierDefinition tier = scanAndLockTier();
        if (tier == null) {
            clearRitualState();
            return;
        }

        // 心臓アイテムが無いなら「スキル儀式」は起動しない（tierロックだけ保持）
        if (displayStack.isEmpty()) {
            setRitualActive(false);
            broadcastRitualActive(false, tier); // 既に回ってた場合の停止
            return;
        }

        // 祭壇スタックを収集（%のみ、slotIndex順）
        ItemStack[] altarStacks = collectAltarStacks(tier);

        // スキル儀式実行（全埋めゲート等はlogic内）
        boolean ok = SkillRitualLogic.tryExecuteSkillRitual((ServerLevel) level, worldPosition, tier, displayStack, altarStacks);
        if (!ok) {
            // 起動条件不一致なら停止（失敗というより「起動しない」）
            setRitualActive(false);
            broadcastRitualActive(false, tier);
            return;
        }

        // 成功したら演出ON（回転）
        setRitualActive(true);
        broadcastRitualActive(true, tier);
    }

    // ======================================================================
    // Tier探索・ロック・監視
    // ======================================================================

    @Nullable
    private RitualTierDefinition scanAndLockTier() {
        if (level == null || level.isClientSide) return null;

        // 既存ロックは一旦外して再探索（起動時は必ず再評価）
        lockedTierId = null;

        // 方式A：候補総当たり。ただし先にキー→祭壇→装飾の順で早期return。
        for (RitualTierDefinition tier : RitualTierManager.INSTANCE.all()) {
            if (!matchTier(tier)) continue;
            lockedTierId = tier.id;
            lastVerifyGameTime = level.getGameTime();
            setChanged();
            syncToClient();
            return tier;
        }
        return null;
    }

    private boolean matchTier(RitualTierDefinition tier) {
        // 1) A-Zキー（少ない）
        for (RitualTierManager.RequiredCell cell : tier.requiredKeys) {
            BlockPos p = worldPosition.offset(cell.offset);
            if (!level.getBlockState(p).is(cell.block)) return false;
        }

        // 2) %（祭壇ブロック）
        for (BlockPos off : tier.altarOffsets) {
            BlockPos p = worldPosition.offset(off);
            BlockState st = level.getBlockState(p);
            if (!isSkillAltarBlock(st)) return false;
        }

        // 3) decorations（dy順、レイヤー単位で早期return）
        for (RitualTierManager.DecorationLayer layer : tier.decorations) {
            for (RitualTierManager.RequiredCell cell : layer.required) {
                BlockPos p = worldPosition.offset(cell.offset);
                if (!level.getBlockState(p).is(cell.block)) return false;
            }
        }
        return true;
    }

    private boolean isSkillAltarBlock(BlockState state) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (id == null) return false;
        // core/normalどちらもOK
        return "skill_altar".equals(id.getPath()) || "core_skill_altar".equals(id.getPath());
    }

    /** 5秒監視：ロック中tierだけ再照合（総当たりしない） */
    private void verifyLockedTierIfNeeded() {
        if (level == null || level.isClientSide) return;
        if (!isCoreAltar()) return;
        if (lockedTierId == null) return;

        long now = level.getGameTime();
        if (now - lastVerifyGameTime < 100) return; // 5秒=100tick
        lastVerifyGameTime = now;

        RitualTierDefinition tier = RitualTierManager.INSTANCE.get(lockedTierId);
        if (tier == null || !matchTier(tier)) {
            clearRitualState();
        }
    }

    /** ロック解除＋演出OFF配布 */
    public void clearRitualState() {
        if (level == null || level.isClientSide) return;

        RitualTierDefinition tier = (lockedTierId != null) ? RitualTierManager.INSTANCE.get(lockedTierId) : null;

        lockedTierId = null;
        setRitualActive(false);
        setChanged();
        syncToClient();

        if (tier != null) {
            broadcastRitualActive(false, tier);
        }
    }

    private void broadcastRitualActive(boolean active, RitualTierDefinition tier) {
        if (level == null || level.isClientSide) return;

        // %の位置にある祭壇BEへ配布（tierサイズに応じる）
        for (BlockPos off : tier.altarOffsets) {
            BlockPos p = worldPosition.offset(off);
            BlockEntity be = level.getBlockEntity(p);
            if (be instanceof SkillAltarBlockEntity altarBe) {
                altarBe.setRitualActive(active);
            }
        }
    }

    private ItemStack[] collectAltarStacks(RitualTierDefinition tier) {
        List<ItemStack> out = new ArrayList<>(tier.altarOffsets.size());
        for (BlockPos off : tier.altarOffsets) {
            BlockPos p = worldPosition.offset(off);
            BlockEntity be = level.getBlockEntity(p);
            if (be instanceof SkillAltarBlockEntity altarBe) {
                out.add(altarBe.getDisplayStack());
            } else {
                out.add(ItemStack.EMPTY);
            }
        }
        return out.toArray(ItemStack[]::new);
    }

    // ======================================================================
    // Ticker
    // ======================================================================

    public static void serverTick(Level level, BlockPos pos, BlockState state, SkillAltarBlockEntity be) {
        if (level.isClientSide) return;
        if (!be.isCoreAltar()) return;

        be.verifyLockedTierIfNeeded();
    }

    // ======================================================================
    // Sync / NBT
    // ======================================================================

    private void syncToClient() {
        if (level == null) return;
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    public @NotNull CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt) {
        CompoundTag tag = pkt.getTag();
        if (tag != null) load(tag);
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag) {
        super.saveAdditional(tag);

        if (!displayStack.isEmpty()) {
            tag.put("DisplayStack", displayStack.save(new CompoundTag()));
        }
        tag.putFloat("BaseYawDeg", baseYawDeg);
        tag.putBoolean("RitualActive", ritualActive);

        if (lockedTierId != null) tag.putString("LockedTierId", lockedTierId.toString());
        tag.putLong("LastVerifyGameTime", lastVerifyGameTime);
    }

    @Override
    public void load(@NotNull CompoundTag tag) {
        super.load(tag);

        if (tag.contains("DisplayStack")) {
            displayStack = ItemStack.of(tag.getCompound("DisplayStack"));
        } else {
            displayStack = ItemStack.EMPTY;
        }
        baseYawDeg = tag.getFloat("BaseYawDeg");
        ritualActive = tag.getBoolean("RitualActive");

        lockedTierId = tag.contains("LockedTierId") ? new ResourceLocation(tag.getString("LockedTierId")) : null;
        lastVerifyGameTime = tag.getLong("LastVerifyGameTime");
    }
}
