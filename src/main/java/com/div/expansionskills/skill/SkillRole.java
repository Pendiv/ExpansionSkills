package com.div.expansionskills.skill;

/**
 * スキルの役割（ACTIVE / MODIFIER / BOTH）。
 */
public enum SkillRole {
    /** スキル自体が行動を起こす（テレポ斬りなど） */
    ACTIVE,
    /** 他スキルの挙動や数値を補正する（クールタイム短縮など） */
    MODIFIER,
    /** 両方の役割を持つ特殊スキル用 */
    BOTH
}
