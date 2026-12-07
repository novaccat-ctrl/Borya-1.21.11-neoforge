package com.borya.interaction;

import com.borya.entity.BoryaEntity;
import com.borya.memory.BoryaWorldMemory;
import com.borya.memory.KnownLocation;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Comparator;

public final class BoryaCommands {

    private BoryaCommands() {
    }

    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("borya")
                .then(Commands.literal("status").executes(ctx -> executeStatus(ctx.getSource())))
                .then(Commands.literal("ochnis").executes(ctx -> executeWakeUp(ctx.getSource())))
                .then(Commands.literal("diag").executes(ctx -> executeDiag(ctx.getSource())))
                .then(Commands.literal("resetstuck").executes(ctx -> executeResetStuck(ctx.getSource())))
                .then(Commands.literal("home").executes(ctx -> executeHome(ctx.getSource())))
                .then(Commands.literal("revive").executes(ctx -> executeRevive(ctx.getSource())))
        );
    }

    private static BoryaEntity findNearestOwnedBorya(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            return null;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return null;
        }
        AABB box = player.getBoundingBox().inflate(128.0D);
        return level.getEntitiesOfClass(BoryaEntity.class, box,
                        b -> b.getOwnerUuid() == null || b.getOwnerUuid().equals(player.getUUID()))
                .stream()
                .min(Comparator.comparingDouble(b -> b.distanceToSqr(player)))
                .orElse(null);
    }

    private static int executeStatus(CommandSourceStack source) {
        BoryaEntity borya = findNearestOwnedBorya(source);
        if (borya == null) {
            source.sendFailure(Component.literal("Боря поблизости не найден."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal(String.format(
                "Боря | Состояние: %s | Цель: %s | HP: %.1f/%.1f | Дружба: %s",
                borya.getBoryaBrain().getCurrentState().getRuTitle(),
                borya.getBoryaBrain().getCurrentGoal().getRuTitle(),
                borya.getHealth(),
                borya.getMaxHealth(),
                borya.getRelationships().getTier().getRuTitle()
        )), false);
        return 1;
    }

    private static int executeWakeUp(CommandSourceStack source) {
        BoryaEntity borya = findNearestOwnedBorya(source);
        if (borya == null) {
            source.sendFailure(Component.literal("Боря поблизости не найден."));
            return 0;
        }
        borya.wakeUp();
        source.sendSuccess(() -> Component.literal("Боря пришёл в себя."), false);
        return 1;
    }

    private static int executeDiag(CommandSourceStack source) {
        BoryaEntity borya = findNearestOwnedBorya(source);
        if (borya == null) {
            source.sendFailure(Component.literal("Боря поблизости не найден."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal(borya.getBoryaBrain().getDiagnostics().formatSummary()), false);
        return 1;
    }

    private static int executeResetStuck(CommandSourceStack source) {
        BoryaEntity borya = findNearestOwnedBorya(source);
        if (borya == null) {
            source.sendFailure(Component.literal("Боря поблизости не найден."));
            return 0;
        }
        borya.getBoryaBrain().resetStuckState();
        source.sendSuccess(() -> Component.literal("Навигация и текущий план Бори сброшены."), false);
        return 1;
    }

    private static int executeHome(CommandSourceStack source) {
        BoryaEntity borya = findNearestOwnedBorya(source);
        if (borya == null) {
            source.sendFailure(Component.literal("Боря поблизости не найден."));
            return 0;
        }
        String dim = borya.level().dimension().identifier().toString();
        KnownLocation home = borya.getMemory().getHome(dim).orElse(null);
        if (home == null) {
            source.sendSuccess(() -> Component.literal("Боря пока не запомнил дом."), false);
        } else {
            source.sendSuccess(() -> Component.literal(String.format(
                    "Известный дом: %d, %d, %d", home.x(), home.y(), home.z()
            )), false);
        }
        return 1;
    }

    private static int executeRevive(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            return 0;
        }
        BoryaEntity alive = findNearestOwnedBorya(source);
        if (alive != null) {
            source.sendSuccess(() -> Component.literal("Боря уже жив и находится рядом!"), false);
            return 1;
        }
        var backupOpt = BoryaWorldMemory.get(player.level()).getOwnerBackup(player.getUUID());
        if (backupOpt.isEmpty()) {
            source.sendFailure(Component.literal("Сохранённый архив Бори пока не найден."));
            return 0;
        }
        if (BoryaWorldEvents.reviveForOwner(player, backupOpt.get())) {
            return 1;
        }
        source.sendFailure(Component.literal("Не удалось возродить Борю."));
        return 0;
    }
}
