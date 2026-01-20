package com.div.expansionskills.skill;

import com.div.expansionskills.ExpansionSkills;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Mod.EventBusSubscriber(modid = ExpansionSkills.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ExSkillsCommand {

    private ExSkillsCommand() {}

    // ------------------------------------------------------------
    // Register
    // ------------------------------------------------------------
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("exskills")
                        .requires(src -> src.hasPermission(2))

                        // /exskills list  -> ID + 名前だけ
                        .then(Commands.literal("list")
                                .executes(ctx -> cmdList(ctx.getSource()))
                        )

                        // /exskills skilldata <id>
                        // /exskills skilldata <min> <max>
                        .then(Commands.literal("skilldata")
                                .then(Commands.argument("from", IntegerArgumentType.integer(0))
                                        .executes(ctx -> cmdSkillDataRange(
                                                ctx.getSource(),
                                                IntegerArgumentType.getInteger(ctx, "from"),
                                                IntegerArgumentType.getInteger(ctx, "from")
                                        ))
                                        .then(Commands.argument("to", IntegerArgumentType.integer(0))
                                                .executes(ctx -> cmdSkillDataRange(
                                                        ctx.getSource(),
                                                        IntegerArgumentType.getInteger(ctx, "from"),
                                                        IntegerArgumentType.getInteger(ctx, "to")
                                                ))
                                        )
                                )
                        )

                        // /exskills skill add ...
                        .then(Commands.literal("skill")
                                .then(Commands.literal("add")
                                        .then(Commands.argument("targets", EntityArgument.players())
                                                .then(Commands.argument("skillId", IntegerArgumentType.integer(0))
                                                        .executes(ctx -> cmdAdd(
                                                                ctx.getSource(),
                                                                EntityArgument.getPlayers(ctx, "targets"),
                                                                IntegerArgumentType.getInteger(ctx, "skillId"),
                                                                1,
                                                                TargetSlot.MAINHAND,
                                                                -1
                                                        ))
                                                        .then(Commands.argument("level", IntegerArgumentType.integer(1, 255))
                                                                .executes(ctx -> cmdAdd(
                                                                        ctx.getSource(),
                                                                        EntityArgument.getPlayers(ctx, "targets"),
                                                                        IntegerArgumentType.getInteger(ctx, "skillId"),
                                                                        IntegerArgumentType.getInteger(ctx, "level"),
                                                                        TargetSlot.MAINHAND,
                                                                        -1
                                                                ))
                                                                .then(Commands.literal("mainhand").executes(ctx -> cmdAddFromSlot(ctx, TargetSlot.MAINHAND)))
                                                                .then(Commands.literal("offhand").executes(ctx -> cmdAddFromSlot(ctx, TargetSlot.OFFHAND)))
                                                                .then(Commands.literal("helmet").executes(ctx -> cmdAddFromSlot(ctx, TargetSlot.HELMET)))
                                                                .then(Commands.literal("chest").executes(ctx -> cmdAddFromSlot(ctx, TargetSlot.CHEST)))
                                                                .then(Commands.literal("legs").executes(ctx -> cmdAddFromSlot(ctx, TargetSlot.LEGS)))
                                                                .then(Commands.literal("boots").executes(ctx -> cmdAddFromSlot(ctx, TargetSlot.BOOTS)))
                                                                .then(Commands.literal("inv")
                                                                        .then(Commands.argument("invSlot", IntegerArgumentType.integer(0, 35))
                                                                                .executes(ctx -> cmdAdd(
                                                                                        ctx.getSource(),
                                                                                        EntityArgument.getPlayers(ctx, "targets"),
                                                                                        IntegerArgumentType.getInteger(ctx, "skillId"),
                                                                                        IntegerArgumentType.getInteger(ctx, "level"),
                                                                                        TargetSlot.INV,
                                                                                        IntegerArgumentType.getInteger(ctx, "invSlot")
                                                                                ))
                                                                        )
                                                                )
                                                        )
                                                )
                                        )
                                )
                        )
        );
    }

    // /exskills list  (ID + 名前だけ)

    private static int cmdList(CommandSourceStack src) {
        // ★ SkillRegistry.getAllRegistered() を追加している前提
        Map<Integer, ExSkill> all = SkillRegistry.getAllRegistered();

        if (all.isEmpty()) {
            src.sendSuccess(() -> Component.literal("[Eskills] no skills registered."), false);
            return 1;
        }

        src.sendSuccess(() -> Component.literal("[Eskills] Registered skills: " + all.size()), false);

        List<Integer> ids = new ArrayList<>(all.keySet());
        Collections.sort(ids);

        for (int id : ids) {
            ExSkill s = all.get(id);
            if (s == null) continue;
            src.sendSuccess(() -> Component.literal(
                    " - #" + id + " " + s.id()
            ), false);
        }

        return 1;
    }

    // ------------------------------------------------------------
    // /exskills skilldata <id>
    // /exskills skilldata <min> <max>
    // ------------------------------------------------------------
    private static int cmdSkillDataRange(CommandSourceStack src, int from, int to) {
        Map<Integer, ExSkill> all = SkillRegistry.getAllRegistered();

        if (all.isEmpty()) {
            src.sendSuccess(() -> Component.literal("[Eskills] no skills registered."), false);
            return 1;
        }

        int min = Math.min(from, to);
        int max = Math.max(from, to);

        List<Integer> ids = new ArrayList<>(all.keySet());
        Collections.sort(ids);

        int shown = 0;

        for (int id : ids) {
            if (id < min || id > max) continue;

            ExSkill s = all.get(id);
            if (s == null) continue;

            src.sendSuccess(() -> Component.literal(
                    " - #" + id +
                            " " + s.id() +
                            " role=" + s.role() +
                            " triggers=" + s.triggers() +
                            " valid=" + s.validSlots() +
                            " attach=" + s.allowedAttachSlots()
            ), false);
            shown++;
        }

        if (shown == 0) {
            src.sendSuccess(() -> Component.literal("[Eskills] no skills in range: " + min + ".." + max), false);
        } else {
            int finalShown = shown;
            src.sendSuccess(() -> Component.literal("[Eskills] skilldata shown: " + finalShown), false);
        }

        return 1;
    }

    // ------------------------------------------------------------
    // /exskills skill add <targets> <skillId> [level] [slot.] .
    // ------------------------------------------------------------
    private static int cmdAddFromSlot(
            com.mojang.brigadier.context.CommandContext<CommandSourceStack> ctx,
            TargetSlot slot
    ) {
        try {
            return cmdAdd(
                    ctx.getSource(),
                    EntityArgument.getPlayers(ctx, "targets"),
                    IntegerArgumentType.getInteger(ctx, "skillId"),
                    IntegerArgumentType.getInteger(ctx, "level"),
                    slot,
                    -1
            );
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            ctx.getSource().sendFailure(
                    net.minecraft.network.chat.Component.literal("[Eskills] invalid player selector: " + e.getMessage())
            );
            return 0;
        }
    }

    private static int cmdAdd(CommandSourceStack src,
                              java.util.Collection<? extends Player> targets,
                              int skillId,
                              int level,
                              TargetSlot slot,
                              int invSlot) {

        ExSkill skill = SkillRegistry.getByNumericId(skillId);
        if (skill == null) {
            src.sendFailure(Component.literal("[Eskills] unknown skillId: " + skillId));
            return 0;
        }

        int appliedPlayers = 0;

        for (Player p : targets) {
            ItemStack stack = getStack(p, slot, invSlot);

            if (stack.isEmpty()) {
                src.sendFailure(Component.literal("[Eskills] target stack is empty: " + p.getName().getString() + " (" + slot + ")"));
                continue;
            }

            // NBTに追加（既存があればmerge）
            SkillNBTUtil.enforceUniqueRightClickActive(stack, skillId);

// NBTに追加（既存があればmerge）
            SkillNBTUtil.addOrMergeSkill(stack, skillId, level, true);
            // 念のためスロットに戻す（参照が切れるケースを潰す）
            setStack(p, slot, invSlot, stack);

            appliedPlayers++;
        }

        int finalAppliedPlayers = appliedPlayers;
        src.sendSuccess(() -> Component.literal(
                "[Eskills] added skill #" + skillId + " (" + skill.id() + ") lv=" + level +
                        " to " + finalAppliedPlayers + " player(s) slot=" + slot + (slot == TargetSlot.INV ? (" invSlot=" + invSlot) : "")
        ), true);

        return 1;
    }

    private static ItemStack getStack(Player p, TargetSlot slot, int invSlot) {
        return switch (slot) {
            case MAINHAND -> p.getMainHandItem();
            case OFFHAND -> p.getOffhandItem();
            case HELMET -> p.getItemBySlot(EquipmentSlot.HEAD);
            case CHEST -> p.getItemBySlot(EquipmentSlot.CHEST);
            case LEGS -> p.getItemBySlot(EquipmentSlot.LEGS);
            case BOOTS -> p.getItemBySlot(EquipmentSlot.FEET);
            case INV -> p.getInventory().getItem(invSlot);
        };
    }

    private static void setStack(Player p, TargetSlot slot, int invSlot, ItemStack stack) {
        switch (slot) {
            case MAINHAND -> p.setItemInHand(InteractionHand.MAIN_HAND, stack);
            case OFFHAND -> p.setItemInHand(InteractionHand.OFF_HAND, stack);
            case HELMET -> p.setItemSlot(EquipmentSlot.HEAD, stack);
            case CHEST -> p.setItemSlot(EquipmentSlot.CHEST, stack);
            case LEGS -> p.setItemSlot(EquipmentSlot.LEGS, stack);
            case BOOTS -> p.setItemSlot(EquipmentSlot.FEET, stack);
            case INV -> p.getInventory().setItem(invSlot, stack);
        }
    }

    private enum TargetSlot {
        MAINHAND, OFFHAND, HELMET, CHEST, LEGS, BOOTS, INV
    }
}
