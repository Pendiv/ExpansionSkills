package com.div.expansionskills.skill.fusion;

import com.div.expansionskills.skill.SkillTrigger;

import java.util.Set;

/**
 * 合成ルール（案B: 乗っ取りは resultTrigger の処理内でのみ起こす）
 *
 * inputs: 必要なベーススキルの numericId
 * resultSkillId: 合成後スキルの numericId
 * resultTrigger: この合成が「発動を乗っ取る」トリガー
 * priority: 同時成立時の優先順位（大きいほど優先）
 */
public record FusionRule(
        String id,
        int priority,
        Set<Integer> inputs,
        int resultSkillId,
        SkillTrigger resultTrigger
) {}
