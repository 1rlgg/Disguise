package gg.rl1.disguise.command;

import gg.rl1.disguise.api.Disguise;
import gg.rl1.disguise.api.DisguiseService;
import gg.rl1.disguise.protocol.entity.EntityRefreshPolicy;
import gg.rl1.disguise.skin.MojangSkinSource;
import java.util.ArrayList;
import java.util.function.BiPredicate;
import java.util.function.Supplier;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class DisguiseCommand implements CommandExecutor {
    private final DisguiseService disguises;
    private final SkinCommandHandler skins;
    private final Supplier<List<String>> diagnostics;
    private final BiPredicate<UUID, UUID> manualRestore;

    public DisguiseCommand(DisguiseService disguises) {
        this(disguises, null, null);
    }

    public DisguiseCommand(DisguiseService disguises, SkinCommandHandler skins) {
        this(disguises, skins, null);
    }

    public DisguiseCommand(DisguiseService disguises, SkinCommandHandler skins,
                          Supplier<List<String>> diagnostics) {
        this(disguises, skins, diagnostics, (viewer, subject) -> false);
    }

    public DisguiseCommand(DisguiseService disguises, SkinCommandHandler skins,
                          Supplier<List<String>> diagnostics,
                          BiPredicate<UUID, UUID> manualRestore) {
        this.disguises = Objects.requireNonNull(disguises, "disguises");
        this.skins = skins;
        this.diagnostics = diagnostics;
        this.manualRestore = Objects.requireNonNull(manualRestore, "manualRestore");
    }

    private Player find(CommandSender sender, String name) {
        Player player = Bukkit.getPlayerExact(name);
        if (player == null || !player.isOnline()) {
            sender.sendMessage(ChatColor.RED + "Player must be online: " + name);
            return null;
        }
        return player;
    }

    private UUID skinSource(CommandSender sender, String input) {
        Player online = Bukkit.getPlayerExact(input);
        if (online != null && online.isOnline()) {
            return online.getUniqueId();
        }
        Optional<UUID> uuid = MojangSkinSource.parse(input);
        if (uuid.isPresent()) {
            return uuid.get();
        }
        sender.sendMessage(ChatColor.RED + "Source must be an online player name or complete UUID.");
        return null;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("disguise.admin")) {
            sender.sendMessage(ChatColor.RED + "You do not have permission.");
            return true;
        }
        if (args.length == 0) {
            usage(sender, label);
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reset":
                if (args.length != 1) break;
                if (skins != null) skins.clearPending();
                disguises.clear();
                sender.sendMessage(ChatColor.YELLOW + "All aliases cleared; restoration queued for online viewers.");
                return true;
            case "stats":
                if (args.length != 1) break;
                if (diagnostics == null) {
                    sender.sendMessage(ChatColor.RED + "Diagnostics unavailable.");
                } else {
                    for (String line : diagnostics.get()) {
                        sender.sendMessage(ChatColor.YELLOW + line);
                    }
                }
                return true;
            case "restore":
                if (args.length == 3) return restore(sender, args);
                break;
            case "inspect":
                if (args.length == 3) return inspect(sender, args);
                break;
            case "skin":
                if (args.length == 3) return setSkin(sender, args);
                break;
            case "viewskin":
                if (args.length == 4) return setViewerSkin(sender, args);
                break;
            case "set":
                if (args.length == 3) return setAlias(sender, args);
                break;
            case "clear":
                if (args.length == 2) return clearAlias(sender, args);
                break;
            case "status":
                if (args.length != 2) break;
                Player target = find(sender, args[1]);
                if (target != null) {
                    sender.sendMessage(ChatColor.YELLOW + "Global alias: "
                            + disguises.getDisguise(target.getUniqueId())
                            .map(Disguise::getName).orElse("(none)"));
                }
                return true;
            case "view":
            case "unview":
            case "viewstatus":
                if (args.length >= 3) return viewerAlias(sender, label, args);
                break;
            default:
                break;
        }
        usage(sender, label);
        return true;
    }

    private boolean viewerAlias(CommandSender sender, String label, String[] args) {
        String action = args[0].toLowerCase(Locale.ROOT);
        if (action.equals("view") && args.length != 4) {
            usage(sender, label);
            return true;
        }
        if (!action.equals("view") && args.length != 3) {
            usage(sender, label);
            return true;
        }
        Player viewer = find(sender, args[1]);
        Player target = find(sender, args[2]);
        if (viewer == null || target == null) {
            return true;
        }
        if (action.equals("view")) {
            try {
                disguises.setDisguiseFor(viewer.getUniqueId(), new Disguise(target.getUniqueId(), args[3]));
                if (skins != null) skins.cancel(viewer.getUniqueId(), target.getUniqueId());
                sender.sendMessage(ChatColor.GREEN + "Viewer override updated. World appearance unchanged.");
            } catch (IllegalArgumentException ex) {
                invalidAlias(sender);
            }
        } else if (action.equals("unview")) {
            if (skins != null) skins.cancel(viewer.getUniqueId(), target.getUniqueId());
            sender.sendMessage(disguises.removeDisguiseFor(viewer.getUniqueId(), target.getUniqueId())
                    ? ChatColor.GREEN + "Viewer override removed." : ChatColor.YELLOW + "No viewer override.");
        } else {
            sender.sendMessage(ChatColor.YELLOW + "Effective alias for " + viewer.getName() + ": "
                    + disguises.getDisguiseFor(viewer.getUniqueId(), target.getUniqueId())
                      .map(Disguise::getName).orElse("(none)"));
        }
        return true;
    }

    private boolean restore(CommandSender sender, String[] args) {
        Player viewer = find(sender, args[1]);
        Player subject = find(sender, args[2]);
        if (viewer == null || subject == null) {
            return true;
        }
        if (!viewer.canSee(subject)) {
            sender.sendMessage(ChatColor.RED + "Viewer cannot see player; restoration suppressed.");
        } else {
            boolean queued = manualRestore.test(viewer.getUniqueId(), subject.getUniqueId());
            sender.sendMessage(queued
                    ? ChatColor.GREEN + "Original tab profile restoration queued (not yet client-verified)."
                    : ChatColor.YELLOW + "No eligible applied alias, or restoration queue is full.");
        }
        return true;
    }

    private boolean inspect(CommandSender sender, String[] args) {
        Player viewer = find(sender, args[1]);
        Player subject = find(sender, args[2]);
        if (viewer == null || subject == null) {
            return true;
        }
        boolean sameWorld = viewer.getWorld().equals(subject.getWorld());
        boolean visible = viewer.canSee(subject);
        boolean teamOwned = viewer.getScoreboard().getEntryTeam(subject.getName()) != null;
        String alias = disguises.getDisguiseFor(viewer.getUniqueId(), subject.getUniqueId())
                .map(Disguise::getName).orElse(null);
        boolean aliasTeamOwned = alias != null
                && viewer.getScoreboard().getEntryTeam(alias) != null;
        Player aliasPlayer = alias == null ? null : Bukkit.getPlayerExact(alias);
        boolean aliasCollision = aliasPlayer != null && aliasPlayer.isOnline()
                && !aliasPlayer.getUniqueId().equals(subject.getUniqueId());
        List<UUID> onlineSubjects = new ArrayList<UUID>();
        for (Player online : Bukkit.getOnlinePlayers()) {
            onlineSubjects.add(online.getUniqueId());
        }
        boolean duplicateAlias = alias != null && EntityRefreshPolicy.conflicts(
                disguises, viewer.getUniqueId(), subject.getUniqueId(), alias, onlineSubjects);
        boolean spectator = "SPECTATOR".equals(viewer.getGameMode().name())
                || "SPECTATOR".equals(subject.getGameMode().name());
        sender.sendMessage(ChatColor.YELLOW + "Effective alias: "
                + (alias == null ? "(none)" : alias));
        sender.sendMessage(ChatColor.YELLOW + "Experimental world eligibility: "
                + EntityRefreshPolicy.nameplateReason(sameWorld, visible, teamOwned, aliasTeamOwned,
                        aliasCollision, duplicateAlias, spectator, viewer.equals(subject)));
        sender.sendMessage(ChatColor.GRAY + "Inspection only; no packets or scoreboard teams changed.");
        return true;
    }

    private boolean setSkin(CommandSender sender, String[] args) {
        if (skins == null) {
            sender.sendMessage(ChatColor.RED + "Skin lookup unavailable.");
            return true;
        }
        Player target = find(sender, args[1]);
        UUID source = skinSource(sender, args[2]);
        if (target != null && source != null) {
            skins.apply(sender, target, source);
        }
        return true;
    }

    private boolean setViewerSkin(CommandSender sender, String[] args) {
        if (skins == null) {
            sender.sendMessage(ChatColor.RED + "Skin lookup unavailable.");
            return true;
        }
        Player viewer = find(sender, args[1]);
        Player target = find(sender, args[2]);
        UUID source = skinSource(sender, args[3]);
        if (viewer != null && target != null && source != null) {
            skins.applyForViewer(sender, viewer, target, source);
        }
        return true;
    }

    private boolean setAlias(CommandSender sender, String[] args) {
        Player target = find(sender, args[1]);
        if (target != null) {
            try {
                disguises.setDisguise(new Disguise(target.getUniqueId(), args[2]));
                if (skins != null) skins.cancel(null, target.getUniqueId());
                sender.sendMessage(ChatColor.GREEN + "Global alias updated. World appearance unchanged.");
            } catch (IllegalArgumentException ex) {
                invalidAlias(sender);
            }
        }
        return true;
    }

    private boolean clearAlias(CommandSender sender, String[] args) {
        Player target = find(sender, args[1]);
        if (target != null) {
            if (skins != null) skins.cancel(null, target.getUniqueId());
            sender.sendMessage(disguises.removeDisguise(target.getUniqueId())
                    ? ChatColor.GREEN + "Global alias removed." : ChatColor.YELLOW + "No global alias.");
        }
        return true;
    }

    private static void invalidAlias(CommandSender sender) {
        sender.sendMessage(ChatColor.RED + "Alias must be 3-16 letters, digits or underscores.");
    }

    private static void usage(CommandSender sender, String label) {
        sender.sendMessage(ChatColor.YELLOW + "/" + label + " stats|reset");
        sender.sendMessage(ChatColor.YELLOW + "/" + label + " inspect|restore <viewer> <player>");
        sender.sendMessage(ChatColor.YELLOW + "/" + label + " set|clear|status <player> [alias]");
        sender.sendMessage(ChatColor.YELLOW + "/" + label + " view <viewer> <player> <alias>");
        sender.sendMessage(ChatColor.YELLOW + "/" + label + " unview|viewstatus <viewer> <player>");
        sender.sendMessage(ChatColor.YELLOW + "/" + label + " skin <online-target> <online-source|uuid>");
        sender.sendMessage(ChatColor.YELLOW + "/" + label + " viewskin <viewer> <target> <online-source|uuid>");
    }
}
