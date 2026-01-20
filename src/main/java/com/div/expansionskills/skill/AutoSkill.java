package com.div.expansionskills.skill;

import java.lang.annotation.*;

/**
 * スキル自動登録用アノテーション。
 *
 * numericId はワールド互換性のために固定値を必ず指定する。
 * （ここが変わると、既存ワールドの SkillID:int が別スキルを指して壊れる）
 */
@Documented
@Retention(RetentionPolicy.CLASS)
@Target(ElementType.TYPE)
public @interface AutoSkill {
    int numericId();
}
