package com.div.expansionskills;

import com.div.expansionskills.client.render.SkillAltarRenderer;
import com.div.expansionskills.registory.ModBlockEntities;
import com.div.expansionskills.registory.ModBlocks;
import com.div.expansionskills.registory.ModItems;
import com.div.expansionskills.ritual.RitualTierManager;
import com.div.expansionskills.ritual.SkillPoolManager;
import com.div.expansionskills.skill.SkillRegistry;
import com.mojang.logging.LogUtils;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.client.event.EntityRenderersEvent;
import org.slf4j.Logger;

@Mod(ExpansionSkills.MODID)
public class ExpansionSkills {
    public static final String MODID = "expansionskills";
    private static final Logger LOGGER = LogUtils.getLogger();

    public ExpansionSkills() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);

        modEventBus.addListener(this::commonSetup);

        MinecraftForge.EVENT_BUS.register(this);

        LOGGER.info("[ExpansionSkills] Loaded. MODID = {}", MODID);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            SkillRegistry.init();
            LOGGER.info("[ExpansionSkills] Common setup: SkillRegistry initialized");
        });
    }

    /**
     * データパックのリロード時にJSONを読み直す（ritual_tiers / skill_pools）
     */


    @Mod.EventBusSubscriber(modid = MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class ClientModEvents {
        @SubscribeEvent
        public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerBlockEntityRenderer(ModBlockEntities.SKILL_ALTAR_BE.get(), SkillAltarRenderer::new);
        }
    }
}
