package com.borya.networking;

import com.borya.BoryaMod;
import com.borya.entity.BoryaEntity;
import com.borya.memory.KnownLocation;
import com.borya.memory.MemoryEntry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

public record BoryaSyncPayload(
        int entityId,
        String stateName,
        String activeGoalName,
        String lastDialogue,
        float health,
        float maxHealth,
        boolean following,
        boolean waiting,
        boolean unconscious,
        double[] needs,
        int trust,
        int friendship,
        int homeAttachment,
        int interactionLevel,
        String tierName,
        int[] branchLevels,
        int[] branchXp,
        int skillPoints,
        List<String> unlockedSkills,
        List<String> recentMemories,
        List<String> knownPlaces,
        String diagnosticsSummary,
        int inventoryUsedSlots,
        int inventoryTotalSlots,
        String neededHint,
        String whereText,
        String mainHandItemId,
        boolean hasPickaxe,
        boolean hasAxe,
        boolean hasWeapon,
        boolean hasFood,
        String companionName,
        String skinId,
        int dyeColor,
        boolean openCustomize
) implements CustomPacketPayload {

    public static final Type<BoryaSyncPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(BoryaMod.MOD_ID, "sync"));

    public static final StreamCodec<FriendlyByteBuf, BoryaSyncPayload> STREAM_CODEC = StreamCodec.of(
            BoryaSyncPayload::encode,
            BoryaSyncPayload::decode
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static BoryaSyncPayload fromEntity(BoryaEntity borya) {
        return fromEntity(borya, false);
    }

    public static BoryaSyncPayload fromEntity(BoryaEntity borya, boolean openCustomize) {
        List<String> mems = new ArrayList<>();
        for (MemoryEntry e : borya.getMemory().getRecentEpisodes(12)) {
            mems.add(e.summary() + " [" + e.x() + "," + e.y() + "," + e.z() + "]");
        }
        List<String> places = new ArrayList<>();
        for (KnownLocation loc : borya.getMemory().getSpatialSnapshot()) {
            places.add(loc.label() + " (" + loc.x() + ", " + loc.y() + ", " + loc.z() + ")");
        }
        String where = String.format("X:%d Y:%d Z:%d", borya.getBlockX(), borya.getBlockY(), borya.getBlockZ());
        String handId = borya.getMainHandItem().isEmpty()
                ? ""
                : BuiltInRegistries.ITEM.getKey(borya.getMainHandItem().getItem()).toString();
        var inv = borya.getBoryaInventory();
        return new BoryaSyncPayload(
                borya.getId(),
                borya.getBoryaBrain().getCurrentState().getRuTitle(),
                borya.getBoryaBrain().getCurrentGoal().getRuTitle(),
                borya.getLastDialogue(),
                borya.getHealth(),
                borya.getMaxHealth(),
                borya.isFollowing(),
                borya.isWaiting(),
                borya.isUnconscious(),
                borya.getNeeds().toArray(),
                borya.getRelationships().getTrust(),
                borya.getRelationships().getFriendship(),
                borya.getRelationships().getHomeAttachment(),
                borya.getRelationships().getInteractionLevel(),
                borya.getRelationships().getTier().getRuTitle(),
                borya.getSkills().levelsArray(),
                borya.getSkills().xpArray(),
                borya.getSkills().getSkillPoints(),
                borya.getSkills().unlockedIds(),
                mems,
                places,
                borya.getBoryaBrain().getDiagnostics().formatSummary(),
                inv.getUsedSlots(),
                inv.getContainerSize(),
                borya.getBoryaBrain().computeNeededHint(),
                where,
                handId,
                inv.hasPickaxe(),
                inv.hasAxe(),
                inv.hasWeapon(),
                inv.findBestFoodSlot(borya.getLearning()) >= 0,
                borya.getCompanionName(),
                borya.getSkinId(),
                borya.getDyeColor(),
                openCustomize
        );
    }

    private static void encode(FriendlyByteBuf buf, BoryaSyncPayload p) {
        buf.writeVarInt(p.entityId);
        buf.writeUtf(p.stateName);
        buf.writeUtf(p.activeGoalName);
        buf.writeUtf(p.lastDialogue);
        buf.writeFloat(p.health);
        buf.writeFloat(p.maxHealth);
        buf.writeBoolean(p.following);
        buf.writeBoolean(p.waiting);
        buf.writeBoolean(p.unconscious);
        writeDoubleArray(buf, p.needs);
        buf.writeVarInt(p.trust);
        buf.writeVarInt(p.friendship);
        buf.writeVarInt(p.homeAttachment);
        buf.writeVarInt(p.interactionLevel);
        buf.writeUtf(p.tierName);
        writeIntArray(buf, p.branchLevels);
        writeIntArray(buf, p.branchXp);
        buf.writeVarInt(p.skillPoints);
        writeStringList(buf, p.unlockedSkills);
        writeStringList(buf, p.recentMemories);
        writeStringList(buf, p.knownPlaces);
        buf.writeUtf(p.diagnosticsSummary);
        buf.writeVarInt(p.inventoryUsedSlots);
        buf.writeVarInt(p.inventoryTotalSlots);
        buf.writeUtf(p.neededHint);
        buf.writeUtf(p.whereText);
        buf.writeUtf(p.mainHandItemId);
        buf.writeBoolean(p.hasPickaxe);
        buf.writeBoolean(p.hasAxe);
        buf.writeBoolean(p.hasWeapon);
        buf.writeBoolean(p.hasFood);
        buf.writeUtf(p.companionName);
        buf.writeUtf(p.skinId);
        buf.writeVarInt(p.dyeColor);
        buf.writeBoolean(p.openCustomize);
    }

    private static BoryaSyncPayload decode(FriendlyByteBuf buf) {
        return new BoryaSyncPayload(
                buf.readVarInt(),
                buf.readUtf(),
                buf.readUtf(),
                buf.readUtf(),
                buf.readFloat(),
                buf.readFloat(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                readDoubleArray(buf),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readUtf(),
                readIntArray(buf),
                readIntArray(buf),
                buf.readVarInt(),
                readStringList(buf),
                readStringList(buf),
                readStringList(buf),
                buf.readUtf(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readUtf(),
                buf.readUtf(),
                buf.readUtf(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readUtf(),
                buf.readUtf(),
                buf.readVarInt(),
                buf.readBoolean()
        );
    }

    private static void writeDoubleArray(FriendlyByteBuf buf, double[] arr) {
        buf.writeVarInt(arr.length);
        for (double v : arr) buf.writeDouble(v);
    }

    private static double[] readDoubleArray(FriendlyByteBuf buf) {
        int len = Math.min(32, buf.readVarInt());
        double[] arr = new double[len];
        for (int i = 0; i < len; i++) arr[i] = buf.readDouble();
        return arr;
    }

    private static void writeIntArray(FriendlyByteBuf buf, int[] arr) {
        buf.writeVarInt(arr.length);
        for (int v : arr) buf.writeVarInt(v);
    }

    private static int[] readIntArray(FriendlyByteBuf buf) {
        int len = Math.min(32, buf.readVarInt());
        int[] arr = new int[len];
        for (int i = 0; i < len; i++) arr[i] = buf.readVarInt();
        return arr;
    }

    private static void writeStringList(FriendlyByteBuf buf, List<String> list) {
        buf.writeVarInt(list.size());
        for (String s : list) buf.writeUtf(s);
    }

    private static List<String> readStringList(FriendlyByteBuf buf) {
        int len = Math.min(64, buf.readVarInt());
        List<String> out = new ArrayList<>(len);
        for (int i = 0; i < len; i++) out.add(buf.readUtf());
        return out;
    }
}
