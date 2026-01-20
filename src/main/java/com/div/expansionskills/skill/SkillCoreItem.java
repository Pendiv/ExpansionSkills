package com.div.expansionskills.skill;

import net.minecraft.world.item.Item;

/**
 * 見た目やクリエタブ分けのための「スキルコア」アイテム。
 * 実際の付与ロジックは SkillRuntimeEvents 側で
 * NBT (ExpSkillGrant) を見て処理する。
 */
public class SkillCoreItem extends Item {

    public SkillCoreItem(Properties properties) {
        super(properties);
    }
}
