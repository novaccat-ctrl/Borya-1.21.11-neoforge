package com.borya.networking;

import com.borya.BoryaMod;
import com.borya.ai.decision.GoalType;
import com.borya.dialogue.DialogueContext;
import com.borya.entity.BoryaEntity;
import com.borya.skills.SkillNode;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class BoryaNetworking {

    private BoryaNetworking() {
    }

    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(BoryaSyncPayload.TYPE, BoryaSyncPayload.STREAM_CODEC);
        registrar.playToServer(BoryaCommandPayload.TYPE, BoryaCommandPayload.STREAM_CODEC, BoryaNetworking::handleCommandOnServer);
    }

    private static void handleCommandOnServer(BoryaCommandPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        Entity entity = level.getEntity(payload.entityId());
        if (!(entity instanceof BoryaEntity borya)) {
            return;
        }
        if (borya.getOwnerUuid() != null && !borya.getOwnerUuid().equals(player.getUUID())) {
            player.sendSystemMessage(Component.translatable("message.borya.not_owner"));
            return;
        }

        switch (payload.command()) {
            case FOLLOW -> {
                borya.setWaiting(false);
                borya.setFollowing(true);
                borya.getBoryaBrain().requestGoal(GoalType.FOLLOW_OWNER);
                player.sendSystemMessage(Component.translatable("message.borya.follow_on"));
            }
            case WAIT -> {
                borya.setWaiting(true);
                borya.setFollowing(false);
                borya.getBoryaBrain().requestGoal(GoalType.WAIT_AT_POST);
                player.sendSystemMessage(Component.translatable("message.borya.follow_off"));
            }
            case RETURN_HOME -> {
                borya.setWaiting(false);
                borya.getBoryaBrain().requestGoal(GoalType.RETURN_HOME_AND_REST);
                borya.say(DialogueContext.Situation.RETURNING_HOME, "");
            }
            case EXPLORE -> {
                borya.setWaiting(false);
                borya.getBoryaBrain().requestGoal(GoalType.EXPLORE_AREA);
                borya.say(DialogueContext.Situation.JOURNEY_START, "");
            }
            case REST -> {
                borya.setWaiting(false);
                borya.getBoryaBrain().requestGoal(GoalType.SLEEP_OR_REST);
                borya.say(DialogueContext.Situation.RESTING, "");
            }
            case HELP -> {
                borya.setWaiting(false);
                borya.getBoryaBrain().requestGoal(GoalType.TEND_FARM);
            }
            case ADVENTURE_TOGETHER -> {
                borya.setWaiting(false);
                borya.setFollowing(true);
                borya.getRelationships().onAdventureTogether();
                borya.getBoryaBrain().requestGoal(GoalType.FOLLOW_OWNER);
                borya.say(DialogueContext.Situation.JOURNEY_START, "");
            }
            case MARK_BED -> {
                HitResult hit = player.pick(5.0D, 0.0F, false);
                if (hit instanceof BlockHitResult bhr) {
                    BlockPos pos = bhr.getBlockPos();
                    if (level.getBlockState(pos).getBlock() instanceof BedBlock) {
                        borya.markBedLocation(pos);
                        player.sendSystemMessage(Component.literal("§b[Боря]§r Кровать запомнил! Теперь я знаю, где наш дом."));
                    } else {
                        player.sendSystemMessage(Component.literal("§e[Боря]§r Посмотри прямо на кровать, чтобы я её запомнил."));
                    }
                }
            }
            case UNLOCK_SKILL -> {
                SkillNode node = SkillNode.byId(payload.argument());
                if (node != null && borya.getSkills().unlock(node)) {
                    player.sendSystemMessage(Component.literal("§a[Боря]§r Изучен навык: " + node.getRuName()));
                }
            }
            case DIAGNOSTIC_MARK -> {
                borya.getBoryaBrain().getDiagnostics().recordNote("USER_MARK: " + payload.argument());
                BoryaMod.LOGGER.info("BORYA DIAGNOSTIC SNAPSHOT | Entity={} | State={} | Goal={} | {}",
                        borya.getUUID(),
                        borya.getBoryaBrain().getCurrentState(),
                        borya.getBoryaBrain().getCurrentGoal(),
                        borya.getBoryaBrain().getDiagnostics().formatSummary());
                player.sendSystemMessage(Component.literal("§7[Боря Диагностика] Момент зафиксирован: "
                        + borya.getBoryaBrain().getDiagnostics().formatSummary()));
            }
            case WAKE_UP -> borya.wakeUp();
            case REQUEST_SYNC -> {
            }
        }

        PacketDistributor.sendToPlayer(player, BoryaSyncPayload.fromEntity(borya));
    }
}
