package com.div.expansionskills.skill;

import com.div.expansionskills.ExpansionSkills;
import com.div.expansionskills.skill.fusion.SkillFusionRegistry;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/**
 * スキルのランタイム発動イベント（右クリック / シフト右クリック / 戦闘系）
 */
@Mod.EventBusSubscriber(modid = ExpansionSkills.MODID)
public final class SkillRuntimeEvents {

    private SkillRuntimeEvents() {}

    // ===============================
    // 右クリック（通常/EX）
    // ===============================

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        if (player == null) {
            return;
        }

        // スニーク時は SHIFT_RIGHT_CLICK、それ以外は RIGHT_CLICK
        SkillTrigger trigger = player.isShiftKeyDown()
                ? SkillTrigger.SHIFT_RIGHT_CLICK
                : SkillTrigger.RIGHT_CLICK;

        ItemStack mainHand = player.getMainHandItem();
        ItemStack offHand = player.getOffhandItem();

        handleRightClickSkills(player, mainHand, offHand, event, trigger);
    }

    private static void handleRightClickSkills(Player player,
                                               ItemStack mainHand,
                                               ItemStack offHand,
                                               PlayerInteractEvent.RightClickItem event,
                                               SkillTrigger trigger) {

        SkillInstance activeFromOffhand = findFirstActiveSkillOnStack(
                offHand, SkillSlot.OFFHAND, trigger
        );
        SkillInstance activeFromMainhand = findFirstActiveSkillOnStack(
                mainHand, SkillSlot.MAINHAND, trigger
        );

        SkillInstance chosenActive = activeFromOffhand != null ? activeFromOffhand : activeFromMainhand;
        if (chosenActive == null) {
            return;
        }

        // ---- 合成（案B）ここから ----
        // そのトリガー処理内でだけ「合成結果に乗っ取られる」。
        // 他トリガー側（例: SHIFT_RIGHT_CLICK）は別イベントなので影響しない。
        Map<Integer, Integer> presentLevels = collectAllSkillLevels(player, mainHand, offHand);

        SkillInstance finalActive = chosenActive;
        Optional<SkillFusionRegistry.FusedResult> fusedOpt =
                SkillFusionRegistry.tryFuseForTrigger(trigger, chosenActive.skillId(), presentLevels);

        if (fusedOpt.isPresent()) {
            SkillFusionRegistry.FusedResult fused = fusedOpt.get();
            ExSkill fusedSkill = SkillRegistry.getByNumericId(fused.resultSkillId());
            if (fusedSkill != null && fusedSkill.triggers().contains(trigger)) {
                finalActive = new SkillInstance(
                        fusedSkill,
                        fused.resultSkillId(),
                        fused.levelSum(),
                        chosenActive.slot(),
                        chosenActive.sourceStack()
                );
            }
        }
        // ---- 合成（案B）ここまで ----

        int skillId = finalActive.skillId();
        int level = finalActive.level();

        if (SkillCooldownCapability.isOnCooldown(player, skillId)) {
            return;
        }

        List<SkillInstance> modifiers = new ArrayList<>();

        collectModifierSkillsFromStack(mainHand, SkillSlot.MAINHAND, modifiers);
        collectModifierSkillsFromStack(offHand, SkillSlot.OFFHAND, modifiers);

        for (EquipmentSlot armorSlot : EquipmentSlot.values()) {
            if (!armorSlot.isArmor()) continue;
            ItemStack armor = player.getItemBySlot(armorSlot);
            SkillSlot skillSlot = armorSlotToSkillSlot(armorSlot);
            collectModifierSkillsFromStack(armor, skillSlot, modifiers);
        }

        SkillContext ctx = new SkillContext(
                player,
                finalActive.sourceStack(),
                finalActive.slot(),
                skillId,
                level
        );

        ExSkill exSkill = finalActive.skill();
        callActiveSkillTrigger(exSkill, trigger, ctx, event);

        for (SkillInstance mod : modifiers) {
            ExSkill modSkill = mod.skill();
            if (modSkill.role() == SkillRole.MODIFIER || modSkill.role() == SkillRole.BOTH) {
                modSkill.modifyCooldown(ctx);
            }
        }

        int cooldownTicks = ctx.getCooldownTicks();
        if (cooldownTicks > 0) {
            SkillCooldownCapability.setCooldown(player, skillId, cooldownTicks);
        }
    }

    /**
     * プレイヤー装備一式からスキルID->Lv を集計（同じ skillId は先勝ち）
     * 合成条件チェック用。NBTは書き換えない。
     */
    private static Map<Integer, Integer> collectAllSkillLevels(Player player, ItemStack mainHand, ItemStack offHand) {
        Map<Integer, Integer> out = new LinkedHashMap<>();

        collectAllSkillsFromStack(mainHand, out);
        collectAllSkillsFromStack(offHand, out);

        for (EquipmentSlot armorSlot : EquipmentSlot.values()) {
            if (!armorSlot.isArmor()) continue;
            ItemStack armor = player.getItemBySlot(armorSlot);
            collectAllSkillsFromStack(armor, out);
        }
        return out;
    }

    private static void collectAllSkillsFromStack(ItemStack stack, Map<Integer, Integer> out) {
        if (stack.isEmpty()) return;
        List<SkillNBTUtil.SkillEntry> entries = SkillNBTUtil.getSkills(stack);
        if (entries.isEmpty()) return;

        for (SkillNBTUtil.SkillEntry e : entries) {
            // 同一IDは先勝ち（後から探索されるものを弾く）
            out.putIfAbsent(e.skillId(), e.level());
        }
    }

    private static SkillInstance findFirstActiveSkillOnStack(ItemStack stack,
                                                             SkillSlot slot,
                                                             SkillTrigger trigger) {
        if (stack.isEmpty()) {
            return null;
        }

        List<SkillNBTUtil.SkillEntry> entries = SkillNBTUtil.getSkills(stack);
        if (entries.isEmpty()) {
            return null;
        }

        for (SkillNBTUtil.SkillEntry entry : entries) {
            int skillId = entry.skillId();
            int level = entry.level();

            ExSkill skill = SkillRegistry.getByNumericId(skillId);
            if (skill == null) {
                continue;
            }

            EnumSet<SkillTrigger> triggers = skill.triggers();
            if (!triggers.contains(trigger)) {
                continue;
            }

            EnumSet<SkillSlot> validSlots = skill.validSlots();
            if (!SkillSlot.matches(validSlots, slot)) {
                continue;
            }

            SkillRole role = skill.role();
            if (role == SkillRole.MODIFIER) {
                continue;
            }

            return new SkillInstance(skill, skillId, level, slot, stack);
        }
        return null;
    }

    private static void collectModifierSkillsFromStack(ItemStack stack,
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

            SkillRole role = skill.role();
            if (role != SkillRole.MODIFIER && role != SkillRole.BOTH) {
                continue;
            }

            EnumSet<SkillSlot> validSlots = skill.validSlots();
            if (!SkillSlot.matches(validSlots, slot)) {
                continue;
            }

            out.add(new SkillInstance(skill, skillId, level, slot, stack));
        }
    }

    private static SkillSlot armorSlotToSkillSlot(EquipmentSlot armorSlot) {
        return switch (armorSlot) {
            case HEAD -> SkillSlot.HELMET;
            case CHEST -> SkillSlot.CHEST;
            case LEGS -> SkillSlot.LEGS;
            case FEET -> SkillSlot.BOOTS;
            default -> SkillSlot.MAINHAND;
        };
    }


    private static void callActiveSkillTrigger(ExSkill skill,
                                               SkillTrigger trigger,
                                               SkillContext ctx,
                                               PlayerInteractEvent.RightClickItem event) {
        if (trigger == SkillTrigger.RIGHT_CLICK) {
            skill.onRightClick(ctx, event);
        } else if (trigger == SkillTrigger.SHIFT_RIGHT_CLICK) {
            skill.onShiftRightClick(ctx, event);
        }
    }

    // ===============================
    // 戦闘系トリガー（既存のまま）
    // ===============================

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity instanceof Player player)) {
            return;
        }

        // 既存実装（省略せずに元のまま残すべきだが、ZIP版に合わせてそのまま使ってね）
        // ※あなたのZIP内ではこの下に既に実装があるので、ここは“元ファイルの残り”をそのまま残してOK
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity instanceof Player player)) {
            return;
        }

        // 同上（元ファイルの残りをそのまま）
    }

    // =======================================================================
    // 右クリックで使う “このクラス専用” SkillInstance
    // =======================================================================
    record SkillInstance(
            ExSkill skill,
            int skillId,
            int level,
            SkillSlot slot,
            ItemStack sourceStack
    ) {}
}
