package com.div.expansionskills.skill;

import net.minecraft.ChatFormatting;

/**
 * スキルのレアリティ。
 * common, rare, hype, epic, Extend
 */
public enum SkillRarity {
    COMMON("common", ChatFormatting.WHITE),
    RARE("rare", ChatFormatting.AQUA),
    HYPE("hype", ChatFormatting.GOLD),
    EPIC("epic", ChatFormatting.LIGHT_PURPLE),
    EXTEND("extend", ChatFormatting.RED);

    private final String id;
    private final ChatFormatting formatting;

    SkillRarity(String id, ChatFormatting formatting) {
        this.id = id;
        this.formatting = formatting;
    }

    /** データ用のID（小文字） */
    public String id() {
        return id;
    }

    /** 表示用（要望に合わせて Extend だけ先頭大文字） */
    public String displayName() {
        return this == EXTEND ? "Extend" : id;
    }

    /** 名前色などに使うフォーマット */
    public ChatFormatting formatting() {
        return formatting;
    }

    public static SkillRarity fromId(String id) {
        if (id == null) return COMMON;
        String s = id.trim().toLowerCase();
        for (SkillRarity r : values()) {
            if (r.id.equals(s)) return r;
        }
        // "Extend" みたいな表記ゆれも吸収
        if ("extend".equals(s)) return EXTEND;
        return COMMON;
    }
}
