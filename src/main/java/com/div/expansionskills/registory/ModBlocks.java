package com.div.expansionskills.registory;

import com.div.expansionskills.ExpansionSkills;
import com.div.expansionskills.block.SkillAltarBlock;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import static com.div.expansionskills.registory.ModItems.ITEMS;

/**
 * ブロック登録クラス。
 */
public class ModBlocks {

    // Forge 用の DeferredRegister
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, ExpansionSkills.MODID);

    // ユーピタイトブロック（仮）ID: expansionskills:jupitate_block
    public static final RegistryObject<Block> JUPITATE_BLOCK =
            BLOCKS.register("jupitate_block",
                    () -> new Block(BlockBehaviour.Properties.of()
                            .strength(3.0F, 3.0F)  // 硬さ・爆破耐性は適当
                    ));
    public static final RegistryObject<Block> SKILL_ALTAR =
            BLOCKS.register("skill_altar", SkillAltarBlock::new);

    public static final RegistryObject<Item> SKILL_ALTAR_ITEM =
            ITEMS.register("skill_altar",
                    () -> new BlockItem(SKILL_ALTAR.get(),
                            new Item.Properties()));
    public static final RegistryObject<Block> CORE_SKILL_ALTAR =
            BLOCKS.register("core_skill_altar", SkillAltarBlock::new);
}
