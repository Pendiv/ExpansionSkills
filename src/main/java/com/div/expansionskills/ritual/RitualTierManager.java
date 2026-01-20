package com.div.expansionskills.ritual;

import com.div.expansionskills.ExpansionSkills;
import com.google.gson.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.block.Block;
import org.slf4j.Logger;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * data.*.ritual_tiers.*.json を読み込み、tier定義を保持する。
 * - 上書き禁止（tier id 重複はエラー）
 * - 矩形チェック
 * - legend不足チェック
 * - decorationsのサイズ一致チェック
 * - 事前計算：requiredKeys / altarOffsets / decorationRequired
 */
public class RitualTierManager extends SimpleJsonResourceReloadListener {

    // ★重要：GSON を INSTANCE より先に初期化する（static初期化順バグ対策）
    private static final Gson GSON = new GsonBuilder().setLenient().create();

    public static final RitualTierManager INSTANCE = new RitualTierManager();

    private static final Logger LOGGER = org.slf4j.LoggerFactory.getLogger("RitualTierManager");

    private final Map<ResourceLocation, RitualTierDefinition> tiers = new ConcurrentHashMap<>();

    private RitualTierManager() {
        super(GSON, "ritual_tiers");
    }

    public Collection<RitualTierDefinition> all() {
        return tiers.values();
    }

    public RitualTierDefinition get(ResourceLocation id) {
        return tiers.get(id);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> jsonMap, ResourceManager resourceManager, ProfilerFiller profiler) {
        Map<ResourceLocation, RitualTierDefinition> next = new HashMap<>();

        for (Map.Entry<ResourceLocation, JsonElement> e : jsonMap.entrySet()) {
            ResourceLocation fileId = e.getKey();
            JsonObject obj = e.getValue().getAsJsonObject();

            ResourceLocation tierId = obj.has("tier")
                    ? new ResourceLocation(obj.get("tier").getAsString())
                    : fileId;

            if (next.containsKey(tierId)) {
                throw new JsonParseException("Duplicate ritual tier id: " + tierId);
            }

            RitualTierDefinition def = RitualTierDefinition.fromJson(tierId, obj);
            next.put(tierId, def);
        }

        tiers.clear();
        tiers.putAll(next);

        LOGGER.info("[{}] Loaded ritual tiers: {}", ExpansionSkills.MODID, tiers.size());
    }

    // ======================================================================
    // Tier Definition
    // ======================================================================

    public enum SkillCategory {
        NORMAL("normal"),
        PASSIVE("passive"),
        EXTEND("extend");

        public final String id;

        SkillCategory(String id) {
            this.id = id;
        }

        public static SkillCategory fromString(String s) {
            for (SkillCategory c : values()) {
                if (c.id.equalsIgnoreCase(s)) return c;
            }
            throw new JsonParseException("Unknown category: " + s);
        }
    }

    public static final class RitualTierDefinition {
        public final ResourceLocation id;

        public final List<String> altarPattern; // rows (Z), columns (X)
        public final Map<Character, Block> altarLegend; // A-Z only（%は祭壇）
        public final int width;
        public final int height;
        public final int centerX;
        public final int centerZ;

        /** A-Z のキーセル（先行チェック用） */
        public final List<RequiredCell> requiredKeys;

        /** % のセル位置（posオフセット、slotIndexはこの順序） */
        public final List<BlockPos> altarOffsets;

        public final List<DecorationLayer> decorations;

        public final EnumMap<SkillCategory, Integer> baseCategoryWeights;
        public final Map<String, Integer> baseRarityWeights;

        public final List<HeartBias> heartBiases;

        public final boolean requireAllAltarsFilled;
        public final IngredientSpec altarFillIngredient; // null可

        public final List<AltarItemBias> altarItemBiases;

        private RitualTierDefinition(
                ResourceLocation id,
                List<String> altarPattern,
                Map<Character, Block> altarLegend,
                List<RequiredCell> requiredKeys,
                List<BlockPos> altarOffsets,
                List<DecorationLayer> decorations,
                EnumMap<SkillCategory, Integer> baseCategoryWeights,
                Map<String, Integer> baseRarityWeights,
                List<HeartBias> heartBiases,
                boolean requireAllAltarsFilled,
                IngredientSpec altarFillIngredient,
                List<AltarItemBias> altarItemBiases
        ) {
            this.id = id;
            this.altarPattern = altarPattern;
            this.altarLegend = altarLegend;
            this.height = altarPattern.size();
            this.width = altarPattern.get(0).length();
            this.centerX = width / 2;
            this.centerZ = height / 2;
            this.requiredKeys = requiredKeys;
            this.altarOffsets = altarOffsets;
            this.decorations = decorations;
            this.baseCategoryWeights = baseCategoryWeights;
            this.baseRarityWeights = baseRarityWeights;
            this.heartBiases = heartBiases;
            this.requireAllAltarsFilled = requireAllAltarsFilled;
            this.altarFillIngredient = altarFillIngredient;
            this.altarItemBiases = altarItemBiases;
        }

        public static RitualTierDefinition fromJson(ResourceLocation id, JsonObject obj) {
            // altar_pattern
            List<String> altarPattern = readStringArray(obj, "altar_pattern");
            requireRectangular("altar_pattern", altarPattern);

            int h = altarPattern.size();
            int w = altarPattern.get(0).length();
            if (w % 2 == 0 || h % 2 == 0) {
                // コア中心がズレるので奇数推奨（ただし絶対条件にはしない）
                LOGGER.warn("[{}] tier {} altar_pattern size is even ({}x{}). Center may be ambiguous.", ExpansionSkills.MODID, id, w, h);
            }

            // altar_legend
            Map<Character, Block> altarLegend = new HashMap<>();
            if (obj.has("altar_legend")) {
                JsonObject legendObj = obj.getAsJsonObject("altar_legend");
                for (Map.Entry<String, JsonElement> e : legendObj.entrySet()) {
                    if (e.getKey().length() != 1) throw new JsonParseException("altar_legend key must be single char: " + e.getKey());
                    char c = e.getKey().charAt(0);
                    if (c < 'A' || c > 'Z') throw new JsonParseException("altar_legend only allows A-Z: " + c);
                    Block b = readBlock(e.getValue().getAsJsonObject(), "block");
                    altarLegend.put(c, b);
                }
            }

            // requiredKeys / altarOffsets precompute
            List<RequiredCell> requiredKeys = new ArrayList<>();
            List<BlockPos> altarOffsets = new ArrayList<>();

            for (int z = 0; z < h; z++) {
                String row = altarPattern.get(z);
                for (int x = 0; x < w; x++) {
                    char ch = row.charAt(x);
                    if (ch == ' ') continue; // ignore
                    if (ch == '%') {
                        altarOffsets.add(offset(x, z, w, h));
                        continue;
                    }
                    if (ch >= 'A' && ch <= 'Z') {
                        Block b = altarLegend.get(ch);
                        if (b == null) {
                            throw new JsonParseException("Missing altar_legend for key '" + ch + "' in tier " + id);
                        }
                        requiredKeys.add(new RequiredCell(offset(x, z, w, h), b));
                        continue;
                    }
                    throw new JsonParseException("Invalid char in altar_pattern: '" + ch + "' (tier " + id + ")");
                }
            }

            // decorations
            List<DecorationLayer> decorations = new ArrayList<>();
            if (obj.has("decorations")) {
                JsonArray decoArr = obj.getAsJsonArray("decorations");
                for (JsonElement el : decoArr) {
                    JsonObject layerObj = el.getAsJsonObject();
                    int dy = layerObj.get("dy").getAsInt();
                    List<String> pattern = readStringArray(layerObj, "pattern");
                    requireRectangular("decorations.pattern", pattern);

                    if (pattern.size() != h || pattern.get(0).length() != w) {
                        throw new JsonParseException("Decoration layer pattern must match altar_pattern size (" + w + "x" + h + "), got " +
                                pattern.get(0).length() + "x" + pattern.size() + " in tier " + id + " dy=" + dy);
                    }

                    Map<Character, Block> legend = new HashMap<>();
                    JsonObject legendObj = layerObj.getAsJsonObject("legend");
                    for (Map.Entry<String, JsonElement> e : legendObj.entrySet()) {
                        if (e.getKey().length() != 1) throw new JsonParseException("decorations.legend key must be single char: " + e.getKey());
                        char c = e.getKey().charAt(0);
                        if (c < 'A' || c > 'Z') throw new JsonParseException("decorations.legend only allows A-Z: " + c);
                        Block b = readBlock(e.getValue().getAsJsonObject(), "block");
                        legend.put(c, b);
                    }

                    // required cells in this layer (A-Z only, ' ' ignored)
                    List<RequiredCell> required = new ArrayList<>();
                    for (int zz = 0; zz < h; zz++) {
                        String row = pattern.get(zz);
                        for (int xx = 0; xx < w; xx++) {
                            char ch = row.charAt(xx);
                            if (ch == ' ') continue;
                            if (ch < 'A' || ch > 'Z') {
                                throw new JsonParseException("decorations.pattern only allows A-Z and space. Found '" + ch + "' tier " + id + " dy=" + dy);
                            }
                            Block b = legend.get(ch);
                            if (b == null) throw new JsonParseException("Missing decorations.legend for key '" + ch + "' tier " + id + " dy=" + dy);
                            required.add(new RequiredCell(offset(xx, zz, w, h).offset(0, dy, 0), b));
                        }
                    }

                    decorations.add(new DecorationLayer(dy, required));
                }

                // dy順にソート（早期return用）
                decorations.sort(Comparator.comparingInt(a -> a.dy));
            }

            // category_weights (default)
            EnumMap<SkillCategory, Integer> baseCat = new EnumMap<>(SkillCategory.class);
            JsonObject catObj = obj.getAsJsonObject("category_weights");
            baseCat.put(SkillCategory.NORMAL, catObj.get("normal").getAsInt());
            baseCat.put(SkillCategory.PASSIVE, catObj.get("passive").getAsInt());
            baseCat.put(SkillCategory.EXTEND, catObj.get("extend").getAsInt());

            // rarity_weights (optional; if absent -> use 50/50 in logic by default)
            Map<String, Integer> rarityWeights = new LinkedHashMap<>();
            if (obj.has("rarity_weights")) {
                JsonObject rw = obj.getAsJsonObject("rarity_weights");
                for (Map.Entry<String, JsonElement> e : rw.entrySet()) {
                    rarityWeights.put(e.getKey(), e.getValue().getAsInt());
                }
            }

            // heart_biases (category override and/or rarity override)
            List<HeartBias> heartBiases = new ArrayList<>();
            if (obj.has("heart_biases")) {
                JsonArray hb = obj.getAsJsonArray("heart_biases");
                for (JsonElement el : hb) {
                    JsonObject hbObj = el.getAsJsonObject();

                    IngredientSpec heartItem = IngredientSpec.fromJson(hbObj.getAsJsonObject("heart_item"));

                    EnumMap<SkillCategory, Integer> overrideCat = null;
                    if (hbObj.has("category_weights")) {
                        JsonObject c = hbObj.getAsJsonObject("category_weights");
                        overrideCat = new EnumMap<>(SkillCategory.class);
                        overrideCat.put(SkillCategory.NORMAL, c.get("normal").getAsInt());
                        overrideCat.put(SkillCategory.PASSIVE, c.get("passive").getAsInt());
                        overrideCat.put(SkillCategory.EXTEND, c.get("extend").getAsInt());
                    }

                    Map<String, Integer> overrideRarity = null;
                    if (hbObj.has("rarity_weights")) {
                        overrideRarity = new LinkedHashMap<>();
                        JsonObject r = hbObj.getAsJsonObject("rarity_weights");
                        for (Map.Entry<String, JsonElement> ee : r.entrySet()) {
                            overrideRarity.put(ee.getKey(), ee.getValue().getAsInt());
                        }
                    }

                    heartBiases.add(new HeartBias(heartItem, overrideCat, overrideRarity));
                }
            }

            // altar fill gate
            boolean requireAll = obj.has("require_all_altars_filled") && obj.get("require_all_altars_filled").getAsBoolean();
            IngredientSpec fillIng = null;
            if (obj.has("altar_fill_ingredient")) {
                fillIng = IngredientSpec.fromJson(obj.getAsJsonObject("altar_fill_ingredient"));
            }

            // altar item biases
            List<AltarItemBias> altarItemBiases = new ArrayList<>();
            if (obj.has("altar_item_biases")) {
                JsonArray ab = obj.getAsJsonArray("altar_item_biases");
                for (JsonElement el : ab) {
                    JsonObject abObj = el.getAsJsonObject();
                    IngredientSpec item = IngredientSpec.fromJson(abObj);

                    EnumMap<SkillCategory, Integer> add = new EnumMap<>(SkillCategory.class);
                    add.put(SkillCategory.NORMAL, 0);
                    add.put(SkillCategory.PASSIVE, 0);
                    add.put(SkillCategory.EXTEND, 0);

                    JsonObject addObj = abObj.getAsJsonObject("add_category_weights");
                    if (addObj.has("normal")) add.put(SkillCategory.NORMAL, addObj.get("normal").getAsInt());
                    if (addObj.has("passive")) add.put(SkillCategory.PASSIVE, addObj.get("passive").getAsInt());
                    if (addObj.has("extend")) add.put(SkillCategory.EXTEND, addObj.get("extend").getAsInt());

                    altarItemBiases.add(new AltarItemBias(item, add));
                }
            }

            return new RitualTierDefinition(
                    id,
                    altarPattern,
                    altarLegend,
                    requiredKeys,
                    altarOffsets,
                    decorations,
                    baseCat,
                    rarityWeights,
                    heartBiases,
                    requireAll,
                    fillIng,
                    altarItemBiases
            );
        }

        private static BlockPos offset(int x, int z, int w, int h) {
            int cx = w / 2;
            int cz = h / 2;
            return new BlockPos(x - cx, 0, z - cz);
        }
    }

    public static final class DecorationLayer {
        public final int dy;
        public final List<RequiredCell> required;

        public DecorationLayer(int dy, List<RequiredCell> required) {
            this.dy = dy;
            this.required = required;
        }
    }

    public static final class RequiredCell {
        public final BlockPos offset;
        public final Block block;

        public RequiredCell(BlockPos offset, Block block) {
            this.offset = offset;
            this.block = block;
        }
    }

    public static final class HeartBias {
        public final IngredientSpec heartItem;
        public final EnumMap<SkillCategory, Integer> overrideCategoryWeights; // nullable
        public final Map<String, Integer> overrideRarityWeights; // nullable

        public HeartBias(IngredientSpec heartItem,
                         EnumMap<SkillCategory, Integer> overrideCategoryWeights,
                         Map<String, Integer> overrideRarityWeights) {
            this.heartItem = heartItem;
            this.overrideCategoryWeights = overrideCategoryWeights;
            this.overrideRarityWeights = overrideRarityWeights;
        }
    }

    public static final class AltarItemBias {
        public final IngredientSpec item;
        public final EnumMap<SkillCategory, Integer> addCategoryWeights;

        public AltarItemBias(IngredientSpec item, EnumMap<SkillCategory, Integer> addCategoryWeights) {
            this.item = item;
            this.addCategoryWeights = addCategoryWeights;
        }
    }

    // ======================================================================
    // IngredientSpec（item/tag/nbt：今は最小）
    // ======================================================================

    public static final class IngredientSpec {
        public final ResourceLocation item; // nullable
        public final ResourceLocation tag;  // nullable
        public final String nbt;            // nullable (SNBT string)

        private IngredientSpec(ResourceLocation item, ResourceLocation tag, String nbt) {
            this.item = item;
            this.tag = tag;
            this.nbt = nbt;
        }

        public static IngredientSpec fromJson(JsonObject obj) {
            ResourceLocation item = obj.has("item") ? new ResourceLocation(obj.get("item").getAsString()) : null;
            ResourceLocation tag = obj.has("tag") ? new ResourceLocation(obj.get("tag").getAsString()) : null;
            String nbt = obj.has("nbt") ? obj.get("nbt").getAsString() : null;

            if (item == null && tag == null) {
                throw new JsonParseException("IngredientSpec must have item or tag");
            }
            return new IngredientSpec(item, tag, nbt);
        }
    }

    // ======================================================================
    // helpers
    // ======================================================================

    private static List<String> readStringArray(JsonObject obj, String key) {
        JsonArray arr = obj.getAsJsonArray(key);
        List<String> out = new ArrayList<>();
        for (JsonElement el : arr) out.add(el.getAsString());
        if (out.isEmpty()) throw new JsonParseException(key + " must not be empty");
        return out;
    }

    private static void requireRectangular(String name, List<String> rows) {
        int w = rows.get(0).length();
        for (String r : rows) {
            if (r.length() != w) throw new JsonParseException(name + " must be rectangular. expected width=" + w + " got=" + r.length());
        }
    }

    private static Block readBlock(JsonObject obj, String key) {
        ResourceLocation id = new ResourceLocation(obj.get(key).getAsString());
        Block b = BuiltInRegistries.BLOCK.get(id);
        if (b == null) throw new JsonParseException("Unknown block: " + id);
        return b;
    }
}
