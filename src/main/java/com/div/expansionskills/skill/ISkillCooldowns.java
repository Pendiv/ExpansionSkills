package com.div.expansionskills.skill;

import java.util.Map;

/**
 * プレイヤーごとに保持する「スキルのクールタイム」Capabilityのインターフェース。
 *
 * 内部仕様：
 *   Map<SkillID(int), nextUsableTick(long)>
 *
 * gameTime は通常 world.getGameTime() で取得する前提。
 */
public interface ISkillCooldowns {

    /**
     * skillId が現在クールタイム中かどうか。
     *
     * @param skillId 対象スキルID
     * @param gameTime 現在のゲーム時間（tick）
     * @return true: まだ使えない / false: もう使える
     */
    boolean isOnCooldown(int skillId, long gameTime);

    /**
     * skillId のクールタイムを設定する。
     *
     * @param skillId        対象スキルID
     * @param nextUsableTick 次に使える tick（="現在tick + クールタイム" を渡す想定）
     */
    void setCooldown(int skillId, long nextUsableTick);

    /**
     * 指定スキルの「次に使える tick」を返す。
     * 未設定なら 0。
     */
    long getNextUsableTick(int skillId);

    /**
     * 指定スキルのクールタイムを削除する。
     */
    void clearCooldown(int skillId);

    /**
     * 全スキルのクールタイムを削除する。
     */
    void clearAll();

    /**
     * 内部Mapの読み取り専用ビュー。
     * デバッグや同期パケット用。
     */
    Map<Integer, Long> asMap();
}
