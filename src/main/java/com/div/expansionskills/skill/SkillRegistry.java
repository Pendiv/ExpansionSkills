package com.div.expansionskills.skill;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.language.ModFileScanData;
import org.objectweb.asm.Type;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Modifier;
import java.util.*;

/**
 * ExSkill のレジストリ。
 *
 * 方針:
 * - スキルの numericId は互換性のため「固定」(スキル側で宣言)。
 * - @AutoSkill が付いたクラスだけスキルとして認識し、自動登録する。
 */
public final class SkillRegistry {

    private static final Logger LOGGER = LoggerFactory.getLogger("ExpansionSkills-SkillRegistry");

    /** numericId -> skill */
    private static final Map<Integer, ExSkill> BY_NUMERIC = new HashMap<>();
    /** resource location -> skill */
    private static final Map<ResourceLocation, ExSkill> BY_RL = new HashMap<>();
    /** skill instance -> numericId */
    private static final Map<ExSkill, Integer> NUMERIC_IDS = new IdentityHashMap<>();

    private static boolean FROZEN = false;

    private SkillRegistry() {
    }

    /**
     * ExpansionSkills#commonSetup から呼ばれる初期化。
     * ここでこのMODのスキルを登録する。
     */
    public static void init() {
        LOGGER.info("[SkillRegistry] init called. current registered skill count = {}", BY_NUMERIC.size());
        registerAllAnnotatedSkills();
        LOGGER.info("[SkillRegistry] registered skills. total = {}", BY_NUMERIC.size());
    }

    private static void registerAllAnnotatedSkills() {
        Type annoType = Type.getType(AutoSkill.class);

        // Forge のスキャン情報から @AutoSkill を拾う（クラスを総当たりロードしない）
        for (ModFileScanData scanData : ModList.get().getAllScanData()) {
            for (ModFileScanData.AnnotationData a : scanData.getAnnotations()) {
                if (!annoType.equals(a.annotationType())) continue;

                String className = a.clazz().getClassName();
                Object idObj = a.annotationData().get("numericId");
                if (!(idObj instanceof Integer numericId)) {
                    LOGGER.error("[SkillRegistry] @AutoSkill numericId missing or not int on {}", className);
                    continue;
                }

                try {
                    Class<?> clazz = Class.forName(className);
                    if (!ExSkill.class.isAssignableFrom(clazz)) {
                        LOGGER.warn("[SkillRegistry] @AutoSkill found on non-ExSkill class: {}", className);
                        continue;
                    }
                    if (clazz.isInterface() || Modifier.isAbstract(clazz.getModifiers())) {
                        LOGGER.warn("[SkillRegistry] @AutoSkill found on non-instantiable class: {}", className);
                        continue;
                    }

                    @SuppressWarnings("unchecked")
                    Class<? extends ExSkill> skillClass = (Class<? extends ExSkill>) clazz;

                    ExSkill skill = skillClass.getDeclaredConstructor().newInstance();
                    register(skill, numericId);

                } catch (Throwable t) {
                    LOGGER.error("[SkillRegistry] Failed to load/register skill class {}", className, t);
                }
            }
        }
    }

    /**
     * 固定 numericId で登録する。
     * @return 登録された numericId
     */
    public static synchronized int register(ExSkill skill, int numericId) {
        if (FROZEN) {
            throw new IllegalStateException("SkillRegistry is already frozen; no more skills can be registered.");
        }

        if (numericId < 0) {
            throw new IllegalArgumentException("numericId must be >= 0: " + numericId);
        }

        if (BY_NUMERIC.containsKey(numericId)) {
            ExSkill existing = BY_NUMERIC.get(numericId);
            throw new IllegalStateException("Duplicate numericId " + numericId + " : " + existing.id() + " vs " + skill.id());
        }

        ResourceLocation rl = skill.id();
        if (BY_RL.containsKey(rl)) {
            throw new IllegalStateException("Duplicate skill id: " + rl);
        }

        BY_NUMERIC.put(numericId, skill);
        BY_RL.put(rl, skill);
        NUMERIC_IDS.put(skill, numericId);

        LOGGER.info("[SkillRegistry] Registered skill {} with numeric id {}", rl, numericId);
        return numericId;
    }

    public static ExSkill getByNumericId(int id) {
        return BY_NUMERIC.get(id);
    }

    public static ExSkill getByResourceLocation(ResourceLocation rl) {
        return BY_RL.get(rl);
    }

    public static int getNumericId(ExSkill skill) {
        return NUMERIC_IDS.getOrDefault(skill, -1);
    }

    public static void freeze() {
        FROZEN = true;
        LOGGER.info("[SkillRegistry] Frozen. total registered skills = {}", BY_NUMERIC.size());
    }

    /**
     * 登録済みスキルを numericId 昇順で返す。
     */
    public static Map<Integer, ExSkill> getAllRegistered() {
        return Collections.unmodifiableMap(new TreeMap<>(BY_NUMERIC));
    }
}
