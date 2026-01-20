package com.div.expansionskills.skill;

import com.div.expansionskills.ExpansionSkills;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.*;
import net.minecraftforge.common.util.INBTSerializable;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

/**
 * プレイヤーに付与される「スキルクールタイム」Capabilityの実装と
 * Forgeイベントのまとめクラス。
 *
 * - Capabilityの登録（RegisterCapabilitiesEvent）
 * - プレイヤーへの付与（AttachCapabilitiesEvent）
 * - プレイヤー死亡/ディメンション移動時の引き継ぎ（PlayerEvent.Clone）
 * - 便利メソッド（setCooldown/isOnCooldown など）
 */
public final class SkillCooldownCapability {

    private static final Logger LOGGER = LoggerFactory.getLogger("ExpansionSkills-SkillCooldownCapability");

    /** CapabilityのID（プレイヤーに付与するときの名前） */
    public static final ResourceLocation ID = new ResourceLocation(ExpansionSkills.MODID, "skill_cooldowns");

    /** Capability本体。CapabilityManager.get(...) で取得。 */
    public static final Capability<ISkillCooldowns> SKILL_COOLDOWNS =
            CapabilityManager.get(new CapabilityToken<>() {});

    private SkillCooldownCapability() {
    }

    // =======================================================================
    // 便利メソッド群（他クラスから使う想定）
    // =======================================================================

    /**
     * プレイヤーから Capability を取得するヘルパー。
     * 無ければ null。
     */
    @Nullable
    public static ISkillCooldowns get(Player player) {
        return player.getCapability(SKILL_COOLDOWNS).orElse(null);
    }

    /**
     * クールタイム中かどうかをチェックする。
     */
    public static boolean isOnCooldown(Player player, int skillId) {
        ISkillCooldowns cap = get(player);
        if (cap == null) {
            return false;
        }
        long gameTime = player.level().getGameTime();
        return cap.isOnCooldown(skillId, gameTime);
    }

    /**
     * クールタイムを設定する。
     *
     * @param cooldownTicks 何tickのクールタイムか
     */
    public static void setCooldown(Player player, int skillId, int cooldownTicks) {
        if (cooldownTicks <= 0) {
            return;
        }
        ISkillCooldowns cap = get(player);
        if (cap == null) {
            return;
        }
        long gameTime = player.level().getGameTime();
        long nextUsable = gameTime + cooldownTicks;
        cap.setCooldown(skillId, nextUsable);
    }

    /**
     * 残りクールタイムを返す。
     * 既に使えるなら 0 以下が返る。
     */
    public static long getRemainingTicks(Player player, int skillId) {
        ISkillCooldowns cap = get(player);
        if (cap == null) {
            return 0;
        }
        long gameTime = player.level().getGameTime();
        long next = cap.getNextUsableTick(skillId);
        return next - gameTime;
    }

    // =======================================================================
    // 内部実装クラス（ISkillCooldowns 実装 + Provider）
    // =======================================================================

    /**
     * 実際のデータを保持する実装。
     *
     * - Map<Integer, Long> で管理
     * - NBTへの保存/読み込みもここで行う
     */
    public static class SkillCooldownsImpl implements ISkillCooldowns, INBTSerializable<CompoundTag> {

        /** SkillID -> nextUsableTick のマップ */
        private final Map<Integer, Long> cooldowns = new HashMap<>();

        @Override
        public boolean isOnCooldown(int skillId, long gameTime) {
            long next = getNextUsableTick(skillId);
            return next > gameTime;
        }

        @Override
        public void setCooldown(int skillId, long nextUsableTick) {
            if (nextUsableTick <= 0) {
                cooldowns.remove(skillId);
            } else {
                cooldowns.put(skillId, nextUsableTick);
            }
        }

        @Override
        public long getNextUsableTick(int skillId) {
            Long value = cooldowns.get(skillId);
            return value != null ? value : 0L;
        }

        @Override
        public void clearCooldown(int skillId) {
            cooldowns.remove(skillId);
        }

        @Override
        public void clearAll() {
            cooldowns.clear();
        }

        @Override
        public Map<Integer, Long> asMap() {
            return Collections.unmodifiableMap(cooldowns);
        }

        // ================= NBT serialize/deserialize =================

        /**
         * NBT形式：
         *
         * {
         *   Cooldowns: [
         *     { SkillID: 32, NextTick: 123456L },
         *     { SkillID: 10, NextTick: 999999L }
         *   ]
         * }
         */
        @Override
        public CompoundTag serializeNBT() {
            CompoundTag root = new CompoundTag();
            if (cooldowns.isEmpty()) {
                return root;
            }

            ListTag list = new ListTag();
            for (Map.Entry<Integer, Long> e : cooldowns.entrySet()) {
                CompoundTag c = new CompoundTag();
                c.putInt("SkillID", e.getKey());
                c.putLong("NextTick", e.getValue());
                list.add(c);
            }
            root.put("Cooldowns", list);
            return root;
        }

        @Override
        public void deserializeNBT(CompoundTag nbt) {
            cooldowns.clear();
            if (nbt == null || !nbt.contains("Cooldowns", Tag.TAG_LIST)) {
                return;
            }

            ListTag list = nbt.getList("Cooldowns", Tag.TAG_COMPOUND);
            for (Tag t : list) {
                if (!(t instanceof CompoundTag c)) {
                    continue;
                }
                if (!c.contains("SkillID", Tag.TAG_INT) || !c.contains("NextTick", Tag.TAG_LONG)) {
                    continue;
                }
                int id = c.getInt("SkillID");
                long next = c.getLong("NextTick");
                if (id >= 0 && next > 0L) {
                    cooldowns.put(id, next);
                }
            }
        }
    }

    /**
     * Capability Provider。
     * プレイヤーに紐付けるときに使う。
     */
    public static class Provider implements ICapabilitySerializable<CompoundTag> {

        private final SkillCooldownsImpl backend = new SkillCooldownsImpl();
        private final LazyOptional<ISkillCooldowns> optional = LazyOptional.of(() -> backend);

        @Override
        public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable net.minecraft.core.Direction side) {
            return cap == SKILL_COOLDOWNS ? optional.cast() : LazyOptional.empty();
        }

        @Override
        public CompoundTag serializeNBT() {
            return backend.serializeNBT();
        }

        @Override
        public void deserializeNBT(CompoundTag nbt) {
            backend.deserializeNBT(nbt);
        }
    }

    // =======================================================================
    // Forge イベントハンドラ（Capability登録 & 付与 & 引き継ぎ）
    // =======================================================================

    /**
     * Capability の登録イベント。
     */
    @Mod.EventBusSubscriber(modid = ExpansionSkills.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class ModEvents {

        @SubscribeEvent
        public static void onRegisterCapabilities(final net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent event) {
            event.register(ISkillCooldowns.class);
            LOGGER.info("[SkillCooldownCapability] Registered ISkillCooldowns capability");
        }
    }

    /**
     * プレイヤーに実際のCapabilityを付けたり、
     * 死亡・ディメンション移動時に中身をコピーする Forge 側イベント。
     */
    @Mod.EventBusSubscriber(modid = ExpansionSkills.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class ForgeEvents {

        /**
         * プレイヤーに Capability をアタッチする。
         */
        @SubscribeEvent
        public static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
            if (event.getObject() instanceof Player) {
                event.addCapability(ID, new Provider());
            }
        }

        /**
         * プレイヤーが死んだ/ディメンション移動したときに
         * Capability の中身を引き継ぐ。
         */
        @SubscribeEvent
        public static void onPlayerClone(PlayerEvent.Clone event) {
            Player original = event.getOriginal();
            Player clone = event.getEntity();
            original.reviveCaps(); // 念のため

            original.getCapability(SKILL_COOLDOWNS).ifPresent(oldCap -> {
                clone.getCapability(SKILL_COOLDOWNS).ifPresent(newCap -> {
                    // NBT経由で丸ごとコピー
                    if (oldCap instanceof INBTSerializable<?> serialOld &&
                            newCap instanceof INBTSerializable<?> serialNew) {
                        @SuppressWarnings("unchecked")
                        INBTSerializable<CompoundTag> sOld = (INBTSerializable<CompoundTag>) serialOld;
                        @SuppressWarnings("unchecked")
                        INBTSerializable<CompoundTag> sNew = (INBTSerializable<CompoundTag>) serialNew;

                        CompoundTag tag = sOld.serializeNBT();
                        sNew.deserializeNBT(tag);
                    } else if (newCap instanceof SkillCooldownsImpl implNew) {
                        // fallback: Map をコピー
                        implNew.clearAll();
                        for (Map.Entry<Integer, Long> e : oldCap.asMap().entrySet()) {
                            implNew.setCooldown(e.getKey(), e.getValue());
                        }
                    }
                });
            });

            original.invalidateCaps();
        }
    }
}
