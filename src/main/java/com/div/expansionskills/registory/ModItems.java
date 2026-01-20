package com.div.expansionskills.registory;

import com.div.expansionskills.ExpansionSkills;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * アイテム登録クラス。
 */
public class ModItems {

    // Forge 用の DeferredRegister
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, ExpansionSkills.MODID);

    // ----------------------------
    // 既存
    // ----------------------------

    // ユーピタイト鉱石ブロック（アイテム扱いのやつ）
    public static final RegistryObject<Item> JUPITATE_OREBLOCK =
            ITEMS.register("jupitate_oreblock", () -> new Item(new Item.Properties()));

    // インゴット
    public static final RegistryObject<Item> JUPITATE_INGOT =
            ITEMS.register("jupitate_ingot", () -> new Item(new Item.Properties()));

    // JUPITATE_BLOCK の BlockItem
    public static final RegistryObject<BlockItem> JUPITATE_BLOCK_ITEM =
            ITEMS.register("jupitate_block",
                    () -> new BlockItem(ModBlocks.JUPITATE_BLOCK.get(), new Item.Properties()));

    // ----------------------------
    // 追加（画像名の通り）
    // ----------------------------

    public static final RegistryObject<Item> MOONNIGHT_RUNE =
            ITEMS.register("moonnight_rune", () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> BLUEBRIGHT =
            ITEMS.register("bluebright", () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> LIGHT_RUNE =
            ITEMS.register("light_rune", () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> SILVER_RUNE =
            ITEMS.register("silver_rune", () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> STARLIGHT =
            ITEMS.register("starlight", () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> PURPLE =
            ITEMS.register("purple", () -> new Item(new Item.Properties()));
    public static final RegistryObject<BlockItem> CORE_SKILL_ALTAR_ITEM =
            ITEMS.register("core_skill_altar",
                    () -> new BlockItem(ModBlocks.CORE_SKILL_ALTAR.get(), new Item.Properties()));
}
