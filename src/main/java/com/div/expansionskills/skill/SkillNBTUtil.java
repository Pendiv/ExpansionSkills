package com.div.expansionskills.skill;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * ItemStack の NBT に保存された
 *
 *   ExpSkills: [
 *     { SkillID: 32, Level: 1 },
 *     { SkillID: 7,  Level: 2 }
 *   ]
 *
 * を読み書きするためのヘルパー。
 *
 * ★ 重要：
 *   - NBTキー名は "ExpSkills"
 *   - 各要素は CompoundTag { "SkillID": int, "Level": int }
 *   - 付与用コアかどうかを判定するフラグ "ExpSkillGrant" を追加
 */
public final class SkillNBTUtil {

    /** スキルリストが入る NBT キー名 */
    public static final String TAG_EXPSKILLS = "ExpSkills";
    /** 各スキル要素のIDフィールド名 */
    public static final String TAG_SKILL_ID = "SkillID";
    /** 各スキル要素のレベルフィールド名 */
    public static final String TAG_LEVEL = "Level";

    /** このスタックが「スキル付与用コア」として動作するかを示すフラグ */
    public static final String TAG_GRANT_FLAG = "ExpSkillGrant";

    private static final int TRIG_RIGHT = 1;
    private static final int TRIG_SHIFT = 2;

    private SkillNBTUtil() {
    }

    // ========================================================================
    // 基本的なスキルリスト操作
    // ========================================================================

    /**
     * ItemStack からスキル一覧を読み取る。
     *
     * NBTに ExpSkills が存在しない場合や、
     * 要素が1つもない場合は空リストを返す。
     *
     * ※ 返り値は変更しても NBT に反映されないので、
     *    変更したい場合は setSkills / addOrMergeSkill を使う。
     */
    public static List<SkillEntry> getSkills(ItemStack stack) {
        if (stack.isEmpty()) {
            return Collections.emptyList();
        }

        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(TAG_EXPSKILLS, Tag.TAG_LIST)) {
            return Collections.emptyList();
        }

        ListTag listTag = tag.getList(TAG_EXPSKILLS, Tag.TAG_COMPOUND);
        if (listTag.isEmpty()) {
            return Collections.emptyList();
        }

        List<SkillEntry> result = new ArrayList<>();

        for (Tag element : listTag) {
            if (!(element instanceof CompoundTag compound)) {
                continue;
            }
            if (!compound.contains(TAG_SKILL_ID, Tag.TAG_INT)) {
                continue; // SkillID が無いものは無視
            }

            int id = compound.getInt(TAG_SKILL_ID);
            int level = compound.contains(TAG_LEVEL, Tag.TAG_INT)
                    ? compound.getInt(TAG_LEVEL)
                    : 1; // Level 無しなら1扱い

            if (level <= 0) {
                // レベル0以下は無視する（不正データ防止）
                continue;
            }

            result.add(new SkillEntry(id, level));
        }

        return result;
    }

    /**
     * ItemStack にスキル一覧を書き込む。
     * 既存の ExpSkills は上書きされる。
     *
     * entries が空の場合は ExpSkills タグを削除する。
     */
    public static void setSkills(ItemStack stack, List<SkillEntry> entries) {
        if (stack.isEmpty()) {
            return;
        }

        CompoundTag tag = stack.getOrCreateTag();

        if (entries == null || entries.isEmpty()) {
            // 空の場合はタグごと消す
            tag.remove(TAG_EXPSKILLS);
            if (tag.isEmpty()) {
                // 何も残っていなければタグ自体もクリア
                stack.setTag(null);
            }
            return;
        }

        ListTag listTag = new ListTag();
        for (SkillEntry entry : entries) {
            if (entry.level() <= 0) {
                continue;
            }
            CompoundTag compound = new CompoundTag();
            compound.putInt(TAG_SKILL_ID, entry.skillId());
            compound.putInt(TAG_LEVEL, entry.level());
            listTag.add(compound);
        }

        tag.put(TAG_EXPSKILLS, listTag);
    }

    /**
     * 指定した SkillID のスキルを1件探す。
     * 見つからなければ Optional.empty()。
     */
    public static Optional<SkillEntry> findSkill(ItemStack stack, int skillId) {
        List<SkillEntry> skills = getSkills(stack);
        for (SkillEntry entry : skills) {
            if (entry.skillId() == skillId) {
                return Optional.of(entry);
            }
        }
        return Optional.empty();
    }

    /**
     * 右クリック系（RIGHT_CLICK/SHIFT_RIGHT_CLICK）かつ ACTIVE/BOTH のスキルは、
     * 「同じトリガー同士」で 1アイテムにつき1つまでに制限する。
     *
     * - RIGHT_CLICK の通常スキル と SHIFT_RIGHT_CLICK の Exスキル は共存OK
     * - RIGHT_CLICK 同士 / SHIFT_RIGHT_CLICK 同士 は競合（後から付けた方が残る）
     * - もし両方トリガーを持つスキル（RIGHT + SHIFT）が来たら、両方と競合扱い
     *
     * ※ パッシブ等は対象外（複数付いてOK）
     */
    public static void enforceUniqueRightClickActive(ItemStack stack, int addingSkillId) {
        if (stack.isEmpty()) return;

        ExSkill adding = SkillRegistry.getByNumericId(addingSkillId);
        if (adding == null) return;

        int addingMask = rightClickMask(adding);
        if (addingMask == 0) return;

        SkillRole addingRole = adding.role();
        if (!(addingRole == SkillRole.ACTIVE || addingRole == SkillRole.BOTH)) {
            return;
        }

        List<SkillEntry> skills = new ArrayList<>(getSkills(stack));
        boolean changed = false;

        for (int i = skills.size() - 1; i >= 0; i--) {
            SkillEntry entry = skills.get(i);
            if (entry.skillId() == addingSkillId) continue; // 自分自身はここでは消さない

            ExSkill existing = SkillRegistry.getByNumericId(entry.skillId());
            if (existing == null) continue;

            SkillRole existingRole = existing.role();
            if (!(existingRole == SkillRole.ACTIVE || existingRole == SkillRole.BOTH)) {
                continue;
            }

            int existingMask = rightClickMask(existing);
            if (existingMask == 0) continue;

            // ★トリガーが被るものだけを削除（RIGHT と SHIFT は別枠で共存可能）
            if ((existingMask & addingMask) != 0) {
                skills.remove(i);
                changed = true;
            }
        }

        if (changed) {
            setSkills(stack, skills);
        }
    }

    private static int rightClickMask(ExSkill skill) {
        int mask = 0;
        if (skill.triggers().contains(SkillTrigger.RIGHT_CLICK)) {
            mask |= TRIG_RIGHT;
        }
        if (skill.triggers().contains(SkillTrigger.SHIFT_RIGHT_CLICK)) {
            mask |= TRIG_SHIFT;
        }
        return mask;
    }

    /**
     * スキルを追加する。
     *
     * - 同じ SkillID が既に存在する場合：
     *     mergeLevel が true ならレベルを加算
     *     mergeLevel が false ならレベルを上書き
     * - 存在しない場合：新規追加
     */
    public static void addOrMergeSkill(ItemStack stack, int skillId, int level, boolean mergeLevel) {
        if (stack.isEmpty() || level <= 0) {
            return;
        }

        List<SkillEntry> skills = new ArrayList<>(getSkills(stack));
        boolean found = false;

        for (int i = 0; i < skills.size(); i++) {
            SkillEntry entry = skills.get(i);
            if (entry.skillId() == skillId) {
                int newLevel = mergeLevel ? entry.level() + level : level;
                if (newLevel <= 0) {
                    // 0以下なら削除扱い
                    skills.remove(i);
                } else {
                    skills.set(i, new SkillEntry(skillId, newLevel));
                }
                found = true;
                break;
            }
        }

        if (!found) {
            skills.add(new SkillEntry(skillId, level));
        }

        setSkills(stack, skills);
    }

    /**
     * 指定した SkillID を削除する。
     */
    public static void removeSkill(ItemStack stack, int skillId) {
        if (stack.isEmpty()) {
            return;
        }

        List<SkillEntry> skills = new ArrayList<>(getSkills(stack));
        boolean changed = skills.removeIf(entry -> entry.skillId() == skillId);

        if (changed) {
            setSkills(stack, skills);
        }
    }

    // ========================================================================
    // 付与用フラグ (ExpSkillGrant)
    // ========================================================================

    /**
     * このスタックが「スキル付与用コア」として扱われるかどうか。
     */
    public static boolean isGrantCore(ItemStack stack) {
        if (stack.isEmpty()) return false;
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean(TAG_GRANT_FLAG);
    }

    /**
     * このスタックを「スキル付与用コア」モードにする/解除する。
     */
    public static void setGrantCore(ItemStack stack, boolean value) {
        if (stack.isEmpty()) return;
        CompoundTag tag = stack.getOrCreateTag();
        if (value) {
            tag.putBoolean(TAG_GRANT_FLAG, true);
        } else {
            tag.remove(TAG_GRANT_FLAG);
            if (tag.isEmpty()) {
                stack.setTag(null);
            }
        }
    }

    /**
     * NBT上の1スキルを表すシンプルなレコード。
     * - 数値 SkillID
     * - Level
     */
    public record SkillEntry(int skillId, int level) {
    }
}
