package com.div.expansionskills.skill.fusion;

import com.div.expansionskills.skill.SkillTrigger;

import java.util.*;

/**
 * 合成ルール登録＆判定。
 * ここは「ルールと判定」だけを担当して、NBTやイベントには触らない。
 */
public final class SkillFusionRegistry {
    private SkillFusionRegistry() {}

    public record FusedResult(int resultSkillId, int levelSum) {}

    // ルール一覧（必要なら後でデータ駆動化できるようにここに隔離）
    private static final List<FusionRule> RULES = new ArrayList<>();

    public static void clearAndRegisterDefaults() {
        RULES.clear();

        // TODO: ここにルールを登録していく
        // 例）漏水漏電(100) + 焔の種(200) -> 水素爆発(300) を RIGHT_CLICK で乗っ取り
        // RULES.add(new FusionRule("hydrogen_explosion", 100,
        //         Set.of(100, 200), 300, SkillTrigger.RIGHT_CLICK));
    }

    public static Optional<FusedResult> tryFuseForTrigger(
            SkillTrigger trigger,
            int activeSkillId,
            Map<Integer, Integer> presentSkillLevels
    ) {
        // 右クリック処理内で「アクティブが inputs の一部のときだけ乗っ取る」方針
        // （無関係なアクティブまで勝手に置き換える事故を避ける）
        List<FusionRule> sorted = RULES.stream()
                .filter(r -> r.resultTrigger() == trigger)
                .sorted(Comparator.comparingInt(FusionRule::priority).reversed()
                        .thenComparing(FusionRule::id))
                .toList();

        for (FusionRule rule : sorted) {
            if (!rule.inputs().contains(activeSkillId)) {
                continue;
            }
            int sum = 0;
            boolean ok = true;
            for (int in : rule.inputs()) {
                Integer lv = presentSkillLevels.get(in);
                if (lv == null) { ok = false; break; }
                sum += lv;
            }
            if (!ok) continue;

            return Optional.of(new FusedResult(rule.resultSkillId(), sum));
        }

        return Optional.empty();
    }
}
