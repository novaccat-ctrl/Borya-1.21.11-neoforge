package com.borya.memory;

import com.borya.entity.BoryaEntity;
import com.borya.relationships.BoryaRelationships;
import com.borya.skills.BoryaSkills;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

public final class BoryaWorldMemory extends SavedData {

    public record CompanionArchive(BoryaMemory memory, BoryaLearning learning, long lastSeenGameTime) {
        public static final Codec<CompanionArchive> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BoryaMemory.CODEC.fieldOf("memory").forGetter(CompanionArchive::memory),
                BoryaLearning.CODEC.fieldOf("learning").forGetter(CompanionArchive::learning),
                Codec.LONG.fieldOf("lastSeenGameTime").forGetter(CompanionArchive::lastSeenGameTime)
        ).apply(instance, CompanionArchive::new));
    }

    public record OwnerBackup(
            BoryaMemory memory,
            BoryaLearning learning,
            BoryaRelationships relationships,
            BoryaSkills skills,
            List<ItemStack> inventoryItems,
            boolean pendingRevive,
            int livesUsed,
            long reviveAtGameTime,
            String companionName,
            String skinId,
            int dyeColor
    ) {
        public static final Codec<OwnerBackup> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BoryaMemory.CODEC.fieldOf("memory").forGetter(OwnerBackup::memory),
                BoryaLearning.CODEC.fieldOf("learning").forGetter(OwnerBackup::learning),
                BoryaRelationships.CODEC.fieldOf("relationships").forGetter(OwnerBackup::relationships),
                BoryaSkills.CODEC.fieldOf("skills").forGetter(OwnerBackup::skills),
                ItemStack.CODEC.listOf().fieldOf("inventory").forGetter(OwnerBackup::inventoryItems),
                Codec.BOOL.fieldOf("pendingRevive").forGetter(OwnerBackup::pendingRevive),
                Codec.INT.fieldOf("livesUsed").forGetter(OwnerBackup::livesUsed),
                Codec.LONG.fieldOf("reviveAtGameTime").forGetter(OwnerBackup::reviveAtGameTime),
                Codec.STRING.optionalFieldOf("companionName", "Боря").forGetter(OwnerBackup::companionName),
                Codec.STRING.optionalFieldOf("skinId", "borya").forGetter(OwnerBackup::skinId),
                Codec.INT.optionalFieldOf("dyeColor", -1).forGetter(OwnerBackup::dyeColor)
        ).apply(instance, OwnerBackup::new));
    }

    private static final Codec<BoryaWorldMemory> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(Codec.STRING, CompanionArchive.CODEC)
                    .fieldOf("archives")
                    .forGetter(data -> data.archives),
            Codec.unboundedMap(Codec.STRING, OwnerBackup.CODEC)
                    .optionalFieldOf("ownerBackups", Map.of())
                    .forGetter(data -> data.ownerBackups)
    ).apply(instance, BoryaWorldMemory::new));

    public static final SavedDataType<BoryaWorldMemory> TYPE = new SavedDataType<>(
            "borya_world_memory",
            (Supplier<BoryaWorldMemory>) BoryaWorldMemory::new,
            CODEC,
            (DataFixTypes) null
    );

    private final Map<String, CompanionArchive> archives;
    private final Map<String, OwnerBackup> ownerBackups;

    public BoryaWorldMemory() {
        this(new HashMap<>(), new HashMap<>());
    }

    private BoryaWorldMemory(Map<String, CompanionArchive> archives, Map<String, OwnerBackup> ownerBackups) {
        this.archives = new HashMap<>(archives);
        this.ownerBackups = new HashMap<>(ownerBackups);
    }

    public static BoryaWorldMemory get(ServerLevel level) {
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(TYPE);
    }

    public void saveArchive(UUID boryaUuid, BoryaMemory memory, BoryaLearning learning, long gameTime) {
        this.archives.put(boryaUuid.toString(), new CompanionArchive(memory, learning, gameTime));
        this.setDirty();
    }

    public CompanionArchive getArchive(UUID boryaUuid) {
        return this.archives.get(boryaUuid.toString());
    }

    public boolean hasCompanionRecord(UUID ownerUuid) {
        return this.ownerBackups.containsKey(ownerUuid.toString());
    }

    public void saveOwnerBackup(UUID ownerUuid, BoryaEntity borya, boolean pendingRevive, int livesUsed, long reviveAtGameTime) {
        List<ItemStack> items = new ArrayList<>();
        for (int i = 0; i < borya.getBoryaInventory().getContainerSize(); i++) {
            ItemStack s = borya.getBoryaInventory().getItem(i);
            if (!s.isEmpty()) {
                items.add(s.copy());
            }
        }
        ItemStack mainHand = borya.getMainHandItem();
        if (!mainHand.isEmpty()) {
            items.add(mainHand.copy());
        }
        this.ownerBackups.put(ownerUuid.toString(), new OwnerBackup(
                borya.getMemory(),
                borya.getLearning(),
                borya.getRelationships(),
                borya.getSkills(),
                items,
                pendingRevive,
                livesUsed,
                reviveAtGameTime,
                borya.getCompanionName(),
                borya.getSkinId(),
                borya.getDyeColor()
        ));
        this.setDirty();
    }

    public Optional<OwnerBackup> getOwnerBackup(UUID ownerUuid) {
        return Optional.ofNullable(this.ownerBackups.get(ownerUuid.toString()));
    }

    public void clearPendingRevive(UUID ownerUuid) {
        OwnerBackup existing = this.ownerBackups.get(ownerUuid.toString());
        if (existing != null && existing.pendingRevive()) {
            this.ownerBackups.put(ownerUuid.toString(), new OwnerBackup(
                    existing.memory(), existing.learning(), existing.relationships(), existing.skills(),
                    existing.inventoryItems(), false, existing.livesUsed(), 0L,
                    existing.companionName(), existing.skinId(), existing.dyeColor()
            ));
            this.setDirty();
        }
    }

    public Map<String, OwnerBackup> getOwnerBackupsSnapshot() {
        return Map.copyOf(this.ownerBackups);
    }
}
