package com.div.expansionskills.skill;

/**
 * スキルの発動トリガー種別。
 * 仕様書の「1.1 スキル分類」に対応。
 */
public enum SkillTrigger {
    RIGHT_CLICK,
    SHIFT_RIGHT_CLICK,
    PASSIVE_TICK,
    ON_ATTACK,
    ON_HURT,
    ON_KILL
}
