package com.div.expansionskills.skill;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * スキル発動時のコンテキスト情報。
 * - どのプレイヤーのどのスロットのどのアイテムに付いている？
 * - どのスキル(ID, LV) かをまとめて渡す。
 * 今後ここに「対象Entity」や「元ダメージ値」などを追加していく。
 */
public class SkillContext {

    private final Player player;
    private final ItemStack sourceStack;
    private final SkillSlot slot;
    private final int skillId;
    private final int level;

    // Modifierが書き換える代表的な値（例：クールタイム）
    private int cooldownTicks;

    public SkillContext(Player player,
                        ItemStack sourceStack,
                        SkillSlot slot,
                        int skillId,
                        int level) {
        this.player = player;
        this.sourceStack = sourceStack;
        this.slot = slot;
        this.skillId = skillId;
        this.level = level;
        this.cooldownTicks = 0; // デフォルトは0（スキル側で設定）
    }

    public Player getPlayer() {
        return player;
    }

    public ItemStack getSourceStack() {
        return sourceStack;
    }

    public SkillSlot getSlot() {
        return slot;
    }

    public int getSkillId() {
        return skillId;
    }

    public int getLevel() {
        return level;
    }

    // ===== クールタイム関連 =====

    public int getCooldownTicks() {
        return cooldownTicks;
    }

    public void setCooldownTicks(int cooldownTicks) {
        this.cooldownTicks = cooldownTicks;
    }
}
