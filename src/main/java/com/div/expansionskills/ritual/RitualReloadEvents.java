package com.div.expansionskills.ritual;

import com.div.expansionskills.ExpansionSkills;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Registers datapack reload listeners.
 */
@Mod.EventBusSubscriber(modid = ExpansionSkills.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RitualReloadEvents {

    private RitualReloadEvents() {}

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(RitualTierManager.INSTANCE);
        event.addListener(SkillPoolManager.INSTANCE);
    }
}
