package com.div.expansionskills.registory;

import com.div.expansionskills.ExpansionSkills;
import com.div.expansionskills.blockentity.SkillAltarBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlockEntities {

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, ExpansionSkills.MODID);

    public static final RegistryObject<BlockEntityType<SkillAltarBlockEntity>> SKILL_ALTAR_BE =
            BLOCK_ENTITIES.register("skill_altar",
                    () -> BlockEntityType.Builder.of(
                            SkillAltarBlockEntity::new,
                            ModBlocks.SKILL_ALTAR.get(),
                            ModBlocks.CORE_SKILL_ALTAR.get() // まだ無いなら一旦消してOK
                    ).build(null)
            );
}
