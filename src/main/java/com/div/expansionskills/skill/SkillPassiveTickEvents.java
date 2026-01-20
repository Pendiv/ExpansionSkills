package com.div.expansionskills.skill;

import com.div.expansionskills.ExpansionSkills;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.EnumSet;
import java.util.List;
import java.util.ArrayList;

/**
 * PASSIVE トリガーのスキルを、毎秒（20tickごと）にまとめて処理するクラス。
 *
 * - サーバーサイドのみ
 * - Tick の Phase.END のみ
 * - gameTime % 20 == 0 のときだけ発動
 */
@Mod.EventBusSubscriber(modid = ExpansionSkills.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SkillPassiveTickEvents {

    private SkillPassiveTickEvents() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        Player player = event.player;

        // クライアント側では動かさない
        if (player.level().isClientSide) {
            return;
        }

        // END フェーズだけ使う（1tickに1回だけ）
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        // スペクテイターや死体は処理しない
        if (player.isSpectator() || !player.isAlive()) {
            return;
        }

        // 20tick (=1秒) ごとにだけ処理
        long gameTime = player.level().getGameTime();
        if ((gameTime % 20L) != 0L) {
            return;
        }

        List<SkillInstance> passiveSkills = new ArrayList<>();

        // 両手
        collectPassiveSkillsFromStack(player.getMainHandItem(), SkillSlot.MAINHAND, passiveSkills);
        collectPassiveSkillsFromStack(player.getOffhandItem(), SkillSlot.OFFHAND, passiveSkills);

        // 防具スロット
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (!slot.isArmor()) continue;
            ItemStack armor = player.getItemBySlot(slot);
            SkillSlot skillSlot = armorSlotToSkillSlot(slot);
            collectPassiveSkillsFromStack(armor, skillSlot, passiveSkills);
        }

        if (passiveSkills.isEmpty()) {
            return;
        }

        // ここで PASSIVE スキルを一括で発動
        for (SkillInstance inst : passiveSkills) {
            int skillId = inst.skillId();

            // クールタイム中ならスキップ
            if (SkillCooldownCapability.isOnCooldown(player, skillId)) {
                continue;
            }

            SkillContext ctx = new SkillContext(
                    player,
                    inst.sourceStack(),
                    inst.slot(),
                    skillId,
                    inst.level()
            );

            ExSkill skill = inst.skill();
            // ★ ExSkill の onTick を呼ぶ（PASSIVE 用）
            skill.onTick(ctx);

            int cooldown = ctx.getCooldownTicks();
            if (cooldown > 0) {
                SkillCooldownCapability.setCooldown(player, skillId, cooldown);
            }
        }
    }

    // ========================================================================
    // 共通ヘルパー
    // ========================================================================

    /**
     * 装備スロット → SkillSlot 変換
     * （SkillRuntimeEvents と同じロジックをここにもコピー）
     */
    private static SkillSlot armorSlotToSkillSlot(EquipmentSlot armorSlot) {
        return switch (armorSlot) {
            case HEAD -> SkillSlot.HELMET;
            case CHEST -> SkillSlot.CHEST;
            case LEGS -> SkillSlot.LEGS;
            case FEET -> SkillSlot.BOOTS;
            default -> throw new IllegalArgumentException("Not an armor slot: " + armorSlot);
        };
    }

    /**
     * 指定スタックから「PASSIVE トリガーを持つ ACTIVE/BOTH スキル」を抽出。
     */
    private static void collectPassiveSkillsFromStack(ItemStack stack,
                                                      SkillSlot slot,
                                                      List<SkillInstance> out) {
        if (stack.isEmpty()) {
            return;
        }

        List<SkillNBTUtil.SkillEntry> entries = SkillNBTUtil.getSkills(stack);
        if (entries.isEmpty()) {
            return;
        }

        for (SkillNBTUtil.SkillEntry entry : entries) {
            int skillId = entry.skillId();
            int level = entry.level();

            ExSkill skill = SkillRegistry.getByNumericId(skillId);
            if (skill == null) {
                continue;
            }

            // ★ ここは enum 名に合わせて変更
            //   仕様書だと SkillTrigger に PASSIVE があるので PASSIVE を想定
            //   もし SkillTrigger.PASSIVE_TICK ならここを書き換えてね。
            EnumSet<SkillTrigger> triggers = skill.triggers();
            if (!triggers.contains(SkillTrigger.PASSIVE_TICK)) {
                continue;
            }

            // 発動位置の制限（validSlots）
            EnumSet<SkillSlot> validSlots = skill.validSlots();
            if (!SkillSlot.matches(validSlots, slot)) {
                continue;
            }

            SkillRole role = skill.role();
            // 現時点では「実際に onTick を持つのは ACTIVE/BOTH」と想定して MODIFIER 単体は除外
            if (role == SkillRole.MODIFIER) {
                continue;
            }

            out.add(new SkillInstance(skill, skillId, level, slot, stack));
        }
    }

    /**
     * このクラス専用のシンプルな SkillInstance
     */
    private record SkillInstance(
            ExSkill skill,
            int skillId,
            int level,
            SkillSlot slot,
            ItemStack sourceStack
    ) {}
}
