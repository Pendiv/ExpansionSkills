package com.div.expansionskills.ritual;

import com.div.expansionskills.ExpansionSkills;
import com.google.gson.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;

import java.util.*;

/**
 * data.*.skill_pools.*.json
 *
 * 例:
 * {
 *   "id": "exskills:normal_extend_rare",
 *   "tier": "exskills:extend",
 *   "category": "extend",
 *   "rarity": "epic",
 *   "skills": [ 9001, {"skill_id":9002,"weight":10} ]
 * }
 *
 * 上書き禁止（pool id 重複はエラー）
 * tier+category+rarity で引けるように保持
 */
public class SkillPoolManager extends SimpleJsonResourceReloadListener {

    // ★重要：GSON を INSTANCE より先に初期化する（static初期化順バグ対策）
    private static final Gson GSON = new GsonBuilder().setLenient().create();

    public static final SkillPoolManager INSTANCE = new SkillPoolManager();

    private static final Logger LOGGER = org.slf4j.LoggerFactory.getLogger("SkillPoolManager");

    /** key = tier|category|rarity */
    private final Map<String, WeightedPool> pools = new HashMap<>();

    private SkillPoolManager() {
        super(GSON, "skill_pools");
    }

    public WeightedPool get(ResourceLocation tierId, RitualTierManager.SkillCategory category, String rarity) {
        return pools.get(key(tierId, category, rarity));
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> jsonMap, ResourceManager resourceManager, ProfilerFiller profiler) {
        Map<String, WeightedPool> next = new HashMap<>();
        Set<ResourceLocation> seenIds = new HashSet<>();

        for (Map.Entry<ResourceLocation, JsonElement> e : jsonMap.entrySet()) {
            JsonObject obj = e.getValue().getAsJsonObject();

            ResourceLocation id = new ResourceLocation(obj.get("id").getAsString());
            if (!seenIds.add(id)) {
                throw new JsonParseException("Duplicate skill pool id: " + id);
            }

            ResourceLocation tier = new ResourceLocation(obj.get("tier").getAsString());
            RitualTierManager.SkillCategory category = RitualTierManager.SkillCategory.fromString(obj.get("category").getAsString());
            String rarity = obj.get("rarity").getAsString();

            WeightedPool pool = WeightedPool.fromJson(obj.getAsJsonArray("skills"));
            next.put(key(tier, category, rarity), pool);
        }

        pools.clear();
        pools.putAll(next);

        LOGGER.info("[{}] Loaded skill pools: {}", ExpansionSkills.MODID, pools.size());
    }

    private static String key(ResourceLocation tier, RitualTierManager.SkillCategory category, String rarity) {
        return tier + "|" + category.id + "|" + rarity;
    }

    public static final class WeightedPool {
        private final int[] ids;
        private final int[] weights;
        private final int totalWeight;

        private WeightedPool(int[] ids, int[] weights, int totalWeight) {
            this.ids = ids;
            this.weights = weights;
            this.totalWeight = totalWeight;
        }

        public boolean isEmpty() {
            return ids.length == 0 || totalWeight <= 0;
        }

        public int roll(RandomSource random) {
            if (isEmpty()) return -1;
            int r = random.nextInt(totalWeight);
            int acc = 0;
            for (int i = 0; i < ids.length; i++) {
                acc += weights[i];
                if (r < acc) return ids[i];
            }
            return ids[ids.length - 1];
        }

        public static WeightedPool fromJson(JsonArray arr) {
            List<Integer> ids = new ArrayList<>();
            List<Integer> ws = new ArrayList<>();

            int sum = 0;
            for (JsonElement el : arr) {
                if (el.isJsonPrimitive()) {
                    int id = el.getAsInt();
                    ids.add(id);
                    ws.add(1);
                    sum += 1;
                } else {
                    JsonObject o = el.getAsJsonObject();
                    int id = o.get("skill_id").getAsInt();
                    int w = o.get("weight").getAsInt();
                    if (w <= 0) continue;
                    ids.add(id);
                    ws.add(w);
                    sum += w;
                }
            }

            int[] ida = ids.stream().mapToInt(i -> i).toArray();
            int[] wa = ws.stream().mapToInt(i -> i).toArray();
            return new WeightedPool(ida, wa, sum);
        }
    }
}
