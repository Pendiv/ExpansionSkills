package com.div.expansionskills.client;

import com.div.expansionskills.ExpansionSkills;
import com.div.expansionskills.skill.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Mod.EventBusSubscriber(modid = ExpansionSkills.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SkillTooltipEvents {

    private SkillTooltipEvents() {}

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()) return;

        List<SkillNBTUtil.SkillEntry> entries = SkillNBTUtil.getSkills(stack);
        if (entries.isEmpty()) return;

        boolean shift = Screen.hasShiftDown();

        // 他MODのtooltipを絶対に壊さない：クリアしない／上書きしない
        List<Component> tooltip = event.getToolTip();

        // 読みやすくするために空行を1行だけ入れる（不要なら消してOK）
        tooltip.add(Component.empty());

        // カテゴリ別に分ける
        List<Resolved> normal = new ArrayList<>();
        List<Resolved> ex = new ArrayList<>();
        List<Resolved> passive = new ArrayList<>();

        for (SkillNBTUtil.SkillEntry e : entries) {
            ExSkill skill = SkillRegistry.getByNumericId(e.skillId());
            if (skill == null) continue;

            Resolved r = new Resolved(skill, e.level());
            SkillCategory cat = skill.tooltipCategory();

            switch (cat) {
                case EX -> ex.add(r);
                case PASSIVE -> passive.add(r);
                default -> normal.add(r);
            }
        }

        // 表示順：NORMAL → EX → PASSIVE
        addGroup(tooltip, "スキル-通常", normal, shift);
        addGroup(tooltip, "スキル-Ex", ex, shift);
        addGroup(tooltip, "スキル-パッシブ", passive, shift);
    }

    private static void addGroup(List<Component> tooltip, String header, List<Resolved> list, boolean shift) {
        if (list.isEmpty()) return;

        // ぶれないように numericId 昇順で表示（安定する）
        list.sort(Comparator.comparingInt(r -> SkillRegistry.getNumericId(r.skill)));

        tooltip.add(Component.literal(header));

        for (Resolved r : list) {
            // 例：［命がけの賭博］:Lv-3
            Component name = r.skill.tooltipName(r.level).copy().withStyle(r.skill.rarity().formatting());


            tooltip.add(
                    Component.literal("［")
                            .append(name)
                            .append("］:Lv-")
                            .append(String.valueOf(r.level))
            );

            // Shift時のみ説明を追加（スキル側が返す行をそのまま出す）
            if (shift) {
                List<Component> desc = r.skill.tooltipDescription(r.level);
                if (desc != null) {
                    for (Component line : desc) {
                        // 見やすく2スペースだけインデント
                        tooltip.add(Component.literal("  ").append(line));
                    }
                }
            }
        }
    }

    private record Resolved(ExSkill skill, int level) {}
}
