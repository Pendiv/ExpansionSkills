package com.div.expansionskills;

import com.div.expansionskills.skill.ExSkill;
import com.div.expansionskills.skill.SkillRegistry;
import net.minecraft.resources.ResourceLocation;

/**
 * 外部MOD向けの公開API。
 * - スキル登録
 * - スキル取得
 * などをここ経由で行う想定。
 */
public final class ExpansionSkillsAPI {

    private ExpansionSkillsAPI() {
    }

    /**
     * 固定の数値SkillIDでスキルを登録し、割り当てられた数値SkillIDを返す。
     * 互換性のため、numericId は必ず固定値を使うこと。
     */
    public static int registerSkill(ExSkill skill, int numericId) {
        return SkillRegistry.register(skill, numericId);
    }

    /**
     * 旧: 自動採番登録（互換性事故の元なので非推奨）。
     * 今後は {@link #registerSkill(ExSkill, int)} か {@code @AutoSkill} による自動登録を使う。
     */
    @Deprecated(forRemoval = false)
    public static int registerSkill(ExSkill skill) {
        throw new UnsupportedOperationException("registerSkill(skill) is disabled. Use @AutoSkill or registerSkill(skill, numericId).");
    }

    /** 数値SkillIDからスキルを取得。 */
    public static ExSkill getSkill(int numericId) {
        return SkillRegistry.getByNumericId(numericId);
    }

    /** ResourceLocation（modid:skill_name）からスキルを取得。 */
    public static ExSkill getSkill(ResourceLocation rl) {
        return SkillRegistry.getByResourceLocation(rl);
    }
}
