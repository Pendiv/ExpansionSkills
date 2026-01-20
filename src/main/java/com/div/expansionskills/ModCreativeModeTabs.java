package com.div.expansionskills;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.Comparator;
import java.util.Objects;

public final class ModCreativeModeTabs {
    private ModCreativeModeTabs() {}

    // Forge 1.20.1 は ForgeRegistries.CREATIVE_MODE_TABS が無いので、バニラレジストリを使う
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ExpansionSkills.MODID);

    public static final RegistryObject<CreativeModeTab> MAIN = TABS.register("main", () ->
            CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + ExpansionSkills.MODID + ".main"))
                    .icon(() -> {
                        ItemStack stack = firstModItemStack();
                        return stack.isEmpty() ? new ItemStack(Items.BOOK) : stack;
                    })
                    .displayItems((params, output) -> {
                        ForgeRegistries.ITEMS.getKeys().stream()
                                .filter(rl -> ExpansionSkills.MODID.equals(rl.getNamespace()))
                                .sorted(Comparator.comparing(ResourceLocation::getPath))
                                .map(ForgeRegistries.ITEMS::getValue)
                                .filter(Objects::nonNull)
                                .forEach(output::accept);
                    })
                    .build()
    );

    private static ItemStack firstModItemStack() {
        return ForgeRegistries.ITEMS.getKeys().stream()
                .filter(rl -> ExpansionSkills.MODID.equals(rl.getNamespace()))
                .sorted(Comparator.comparing(ResourceLocation::getPath))
                .map(ForgeRegistries.ITEMS::getValue)
                .filter(Objects::nonNull)
                .findFirst()
                .map(ItemStack::new)
                .orElse(ItemStack.EMPTY);
    }
}
