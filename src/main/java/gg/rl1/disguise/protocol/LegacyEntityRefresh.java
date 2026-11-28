package gg.rl1.disguise.protocol;

import gg.rl1.disguise.protocol.packet.PlayerInfoTabRefresh;

import gg.rl1.disguise.protocol.spawn.TrackedSpawnPackets;

import gg.rl1.disguise.protocol.entity.EntityRefreshPolicy;

import com.comphenix.protocol.PacketType;
import gg.rl1.disguise.api.DisguiseService;
import com.comphenix.protocol.ProtocolManager;
import com.comphenix.protocol.events.PacketContainer;
import com.comphenix.protocol.wrappers.WrappedDataWatcher;
import java.lang.reflect.InvocationTargetException;
import java.util.Objects;
import java.util.Collection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class LegacyEntityRefresh {
    private final ProtocolManager packets;
    private final PlayerInfoTabRefresh tab;
    private final TrackedSpawnPackets snapshots;
    private final DisguiseService disguises;

    public LegacyEntityRefresh(ProtocolManager packets, PlayerInfoTabRefresh tab,
                               TrackedSpawnPackets snapshots) {
        this(packets, tab, snapshots, null);
    }

    public LegacyEntityRefresh(ProtocolManager packets, PlayerInfoTabRefresh tab,
                               TrackedSpawnPackets snapshots, DisguiseService disguises) {
        this.packets = Objects.requireNonNull(packets, "packets");
        this.tab = Objects.requireNonNull(tab, "tab");
        this.snapshots = Objects.requireNonNull(snapshots, "snapshots");
        this.disguises = disguises;
    }

    private boolean mayRefreshNameplate(Player viewer, Player subject) {
        String alias = disguises == null ? null : disguises.getDisguiseFor(
                viewer.getUniqueId(), subject.getUniqueId())
                .map(disguise -> disguise.getName()).orElse(null);
        Player conflicting = alias == null ? null : Bukkit.getPlayerExact(alias);
        boolean aliasCollision = conflicting != null && conflicting.isOnline()
                && !conflicting.getUniqueId().equals(subject.getUniqueId());

        if (!aliasCollision && alias != null && disguises != null) {
            Set<UUID> subjects = disguises.subjectIds();
            Collection<UUID> candidates = subjects;
            if (subjects.isEmpty()) {
                List<UUID> onlineIds = new ArrayList<UUID>(Bukkit.getOnlinePlayers().size());
                for (Player online : Bukkit.getOnlinePlayers()) {
                    onlineIds.add(online.getUniqueId());
                }
                candidates = onlineIds;
            }
            aliasCollision = EntityRefreshPolicy.conflicts(
                    disguises, viewer.getUniqueId(), subject.getUniqueId(), alias, candidates);
        }

        return EntityRefreshPolicy.mayRefreshEntity(
                viewer.getScoreboard().getEntryTeam(subject.getName()) != null,
                alias != null && viewer.getScoreboard().getEntryTeam(alias) != null,
                aliasCollision);
    }

    public boolean refresh(Player viewer, Player subject) throws InvocationTargetException {
        if (!Bukkit.isPrimaryThread()) throw new IllegalStateException("Entity refresh must run on main thread");
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(subject, "subject");
        if (viewer.equals(subject) || !viewer.isOnline() || !subject.isOnline()) return false;
        if (!viewer.getWorld().equals(subject.getWorld())) return false;

        if (!mayRefreshNameplate(viewer, subject)) {
            return false;
        }

        TrackedSpawnPackets.Snapshot tracked = snapshots.lookup(viewer.getUniqueId(), subject.getUniqueId());
        boolean matchingSpawn = tracked != null && tracked.getEntityId() == subject.getEntityId();
        Location viewerLocation = viewer.getLocation();
        Location subjectLocation = subject.getLocation();
        if (!EntityRefreshPolicy.permitted(true, viewer.canSee(subject), true,
                subject.isDead(), subject.isSleeping(), subject.isInsideVehicle() || subject.getPassenger() != null,
                "SPECTATOR".equals(subject.getGameMode().name())
                        || "SPECTATOR".equals(viewer.getGameMode().name()),
                EntityRefreshPolicy.withinTrackingRange(viewerLocation.distanceSquared(subjectLocation),
                        Bukkit.getViewDistance()), matchingSpawn)) return false;

        PacketContainer spawn = prepareSpawn(tracked, subject, subjectLocation);
        PacketContainer destroy = packets.createPacket(PacketType.Play.Server.ENTITY_DESTROY);
        destroy.getIntegerArrays().write(0, new int[]{tracked.getEntityId()});
        PacketContainer head = packets.createPacket(PacketType.Play.Server.ENTITY_HEAD_ROTATION);
        head.getIntegers().write(0, tracked.getEntityId());
        head.getBytes().write(0, angle(subjectLocation.getYaw()));
        PacketContainer[] gear = equipmentPackets(subject, tracked.getEntityId());

        tab.refresh(viewer, subject);

        EntityRefreshTransaction.execute(destroy, spawn, spawn.deepClone(), head,
                java.util.Arrays.asList(gear),
                packet -> packets.sendServerPacket(viewer, packet, false));
        return true;
    }

    private PacketContainer prepareSpawn(TrackedSpawnPackets.Snapshot tracked,
                                         Player subject, Location location) {
        PacketContainer spawn = tracked.getPacket();
        spawn.getIntegers().write(1, fixed(location.getX()));
        spawn.getIntegers().write(2, fixed(location.getY()));
        spawn.getIntegers().write(3, fixed(location.getZ()));
        spawn.getBytes().write(0, angle(location.getYaw()));
        spawn.getBytes().write(1, angle(location.getPitch()));
        spawn.getDataWatcherModifier().write(0, WrappedDataWatcher.getEntityWatcher(subject));

        ItemStack hand = subject.getItemInHand();
        spawn.getShorts().write(0, heldItemId(hand == null ? 0 : hand.getTypeId()));
        return spawn;
    }

    private PacketContainer[] equipmentPackets(Player subject, int entityId) {
        ItemStack[] equipment = new ItemStack[]{
                subject.getItemInHand(), subject.getInventory().getBoots(),
                subject.getInventory().getLeggings(), subject.getInventory().getChestplate(),
                subject.getInventory().getHelmet()};
        PacketContainer[] gear = new PacketContainer[equipment.length];
        for (int slot = 0; slot < equipment.length; slot++) {
            PacketContainer item = packets.createPacket(PacketType.Play.Server.ENTITY_EQUIPMENT);
            item.getIntegers().write(0, entityId);
            item.getShorts().write(0, equipmentSlot(slot));
            item.getItemModifier().write(0, equipment[slot]);
            gear[slot] = item;
        }
        return gear;
    }

    public static short heldItemId(int id) {
        if (id < 0 || id > Short.MAX_VALUE) throw new IllegalArgumentException("Invalid legacy item ID");
        return (short) id;
    }

    public static short equipmentSlot(int slot) {
        if (slot < 0 || slot > 4) throw new IllegalArgumentException("Invalid 1.8 equipment slot");
        return (short) slot;
    }

    public static int fixed(double position) { return (int) Math.floor(position * 32.0D); }
    public static byte angle(float degrees) { return (byte) (int) (degrees * 256.0F / 360.0F); }
}
