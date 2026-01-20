package com.div.expansionskills.skill;

import java.util.EnumSet;

/**
 * スキルの「装備位置 / 付与位置」の分類。
 *
 * - 発動側: validSlots() と照合して「この場所から発動してよいか」を判定
 * - 付与側: allowedAttachSlots() と照合して「このアイテムに付与してよいか」を判定
 */
public enum SkillSlot {
    // 手
    MAINHAND,
    OFFHAND,

    // 防具スロット
    HELMET,
    CHEST,
    LEGS,
    BOOTS,

    /**
     * 「防具ならどこでもOK」という宣言用。
     * 具体的な HELMET/CHEST/LEGS/BOOTS のどれかとマッチすれば許可する。
     */
    ARMOR_ANY,

    /**
     * 将来用。指輪・アクセサリースロットなどを追加したいときに使う。
     */
    ACCESSORY,

    /**
     * 完全にどこでもOK。
     * validSlots / allowedAttachSlots の両方で「制限なし」を意味する。
     */
    ANY;

    /**
     * armorSlot が防具スロットかどうか。
     */
    public static boolean isArmorSlot(SkillSlot slot) {
        return slot == HELMET || slot == CHEST || slot == LEGS || slot == BOOTS;
    }

    /**
     * スキル側の allowed/validSlots (allowed) が、
     * 実際の装備位置 actual を許可するかどうか。
     *
     * ルール:
     * - ANY があれば常にOK
     * - actual 自体が含まれていればOK
     * - actual が防具スロットで、ARMOR_ANY が含まれていればOK
     */
    public static boolean matches(EnumSet<SkillSlot> allowed, SkillSlot actual) {
        if (allowed.contains(ANY)) {
            return true;
        }
        if (allowed.contains(actual)) {
            return true;
        }
        if (isArmorSlot(actual) && allowed.contains(ARMOR_ANY)) {
            return true;
        }
        return false;
    }
}
