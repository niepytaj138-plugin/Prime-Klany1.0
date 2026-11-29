package pl.twojserwer.klany;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.title.Title;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.io.File;
import java.io.IOException;
import java.time.Duration;
import java.util.*;

public class KlanyPlugin extends JavaPlugin implements CommandExecutor, Listener {

    private Economy econ;
    private final String PREFIX = "§8[§6§lᴋʟᴀɴʏ§8] §7";
    private final double CREATE_COST = 5000.0;
    private final int MAX_MEMBERS = 10;

    private final Map<String, Clan> clans = new HashMap<>();
    private final Map<UUID, String> playerClan = new HashMap<>();
    private final Map<UUID, Set<String>> invites = new HashMap<>();
    private File dataFile;
    private FileConfiguration dataConfig;

    @Override
    public void onEnable() {
        if (!setupEconomy()) {
            getLogger().severe("Brak pluginu Vault lub ekonomii! Wylaczanie pluginu.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        loadData();
        getCommand("klan").setExecutor(this);
        getCommand("adminklan-usun").setExecutor(this);
        getCommand("adminklan-info").setExecutor(this);
        getCommand("adminklan-kasa").setExecutor(this);
        getServer().getPluginManager().registerEvents(this, this);
        Bukkit.getOnlinePlayers().forEach(this::updateNametag);
    }

    @Override
    public void onDisable() {
        saveData();
    }

    private boolean setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) return false;
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) return false;
        econ = rsp.getProvider();
        return econ != null;
    }

    public void updateNametag(Player p) {
        Scoreboard sb = Bukkit.getScoreboardManager().getMainScoreboard();
        for (Team t : sb.getTeams()) {
            if (t.getName().startsWith("klan_") && t.hasEntry(p.getName())) {
                t.removeEntry(p.getName());
            }
        }
        String tag = playerClan.get(p.getUniqueId());
        if (tag != null && clans.containsKey(tag)) {
            String teamName = "klan_" + tag;
            Team team = sb.getTeam(teamName);
            if (team == null) team = sb.registerNewTeam(teamName);
            team.prefix(Component.text("§8[§6" + tag + "§8] §f"));
            team.addEntry(p.getName());
        }
    }

    private void sendClanMsg(Clan clan, String msg) {
        for (UUID uuid : clan.getMembers()) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null && p.isOnline()) {
                p.sendMessage("§8[§6" + clan.getTag() + "§8] " + msg);
            }
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (cmd.getName().equalsIgnoreCase("adminklan-usun")) {
            if (args.length < 1) {
                sender.sendMessage(PREFIX + "§cᴘᴏᴘʀᴀᴡɴᴇ ᴜᴢʏᴄɪᴇ: §e/adminklan-usun <ᴛᴀɢ>");
                return true;
            }
            String tag = args[0].toUpperCase();
            Clan clan = clans.remove(tag);
            if (clan == null) {
                sender.sendMessage(PREFIX + "§cᴋʟᴀɴ ᴏ ᴛᴀɢᴜ §e" + tag + " §cɴɪᴇ ɪꜱᴛɴɪᴇᴊᴇ!");
                return true;
            }
            for (UUID u : clan.getMembers()) {
                playerClan.remove(u);
                Player online = Bukkit.getPlayer(u);
                if (online != null) updateNametag(online);
            }
            saveData();
            sender.sendMessage(PREFIX + "§aᴘʀᴢʏᴍᴜꜱᴏᴡᴏ ᴜꜱᴜɴɪᴇᴛᴏ ᴋʟᴀɴ §8[§6" + tag + "§8]§a!");
            return true;
        }

        if (cmd.getName().equalsIgnoreCase("adminklan-info")) {
            if (args.length < 1) {
                sender.sendMessage(PREFIX + "§cᴘᴏᴘʀᴀᴡɴᴇ ᴜᴢʏᴄɪᴇ: §e/adminklan-info <ᴛᴀɢ>");
                return true;
            }
            Clan clan = clans.get(args[0].toUpperCase());
            if (clan == null) {
                sender.sendMessage(PREFIX + "§cᴋʟᴀɴ ɴɪᴇ ɪꜱᴛɴɪᴇᴊᴇ!");
                return true;
            }
            OfflinePlayer leader = Bukkit.getOfflinePlayer(clan.getLeader());
            sender.sendMessage("§8§m---------------------------------");
            sender.sendMessage("§6§lɪɴꜰᴏʀᴍᴀᴄᴊᴇ ᴏ ᴋʟᴀɴɪᴇ §8[§e" + clan.getTag() + "§8]");
            sender.sendMessage("§7ɴᴀᴢᴡᴀ: §f" + clan.getName());
            sender.sendMessage("§7ʟɪᴅᴇʀ: §f" + leader.getName());
            sender.sendMessage("§7ꜱᴋᴀʀʙɪᴇᴄ: §a" + clan.getBank() + "$");
            sender.sendMessage("§7ᴢᴀʙᴏᴊꜱᴛᴡᴀ: §c" + clan.getTotalKills());
            sender.sendMessage("§7ᴄᴢʟᴏɴᴋᴏᴡɪᴇ: §f" + clan.getMembers().size() + "/" + MAX_MEMBERS);
            sender.sendMessage("§8§m---------------------------------");
            if (sender instanceof Player p && clan.getBase() != null) {
                p.teleport(clan.getBase());
                p.sendMessage(PREFIX + "§aᴘʀᴢᴇᴛᴇʟᴇᴘᴏʀᴛᴏᴡᴀɴᴏ ᴅᴏ ʙᴀᴢʏ ᴋʟᴀɴᴜ!");
            }
            return true;
        }

        if (cmd.getName().equalsIgnoreCase("adminklan-kasa")) {
            if (args.length < 2) {
                sender.sendMessage(PREFIX + "§cᴘᴏᴘʀᴀᴡɴᴇ ᴜᴢʏᴄɪᴇ: §e/adminklan-kasa <ᴛᴀɢ> <ᴋᴡᴏᴛᴀ>");
                return true;
            }
            Clan clan = clans.get(args[0].toUpperCase());
            if (clan == null) {
                sender.sendMessage(PREFIX + "§cᴋʟᴀɴ ɴɪᴇ ɪꜱᴛɴɪᴇᴊᴇ!");
                return true;
            }
            try {
                double val = Double.parseDouble(args[1]);
                clan.setBank(clan.getBank() + val);
                saveData();
                sender.sendMessage(PREFIX + "§aɴᴏᴡʏ ꜱᴛᴀɴ ꜱᴋᴀʀʙᴄᴀ: §e" + clan.getBank() + "$");
            } catch (NumberFormatException e) {
                sender.sendMessage(PREFIX + "§cᴘᴏᴅᴀᴊ ᴘʀᴀᴡɪᴅʟᴏᴡᴀ ʟɪᴄᴢʙᴇ!");
            }
            return true;
        }

        if (!(sender instanceof Player p)) return true;
        UUID u = p.getUniqueId();
        String currentTag = playerClan.get(u);

        if (args.length == 0) {
            if (currentTag == null) {
                p.sendMessage(PREFIX + "§cɴɪᴇ ɴᴀʟᴇᴢʏꜱᴢ ᴅᴏ ᴢᴀᴅɴᴇɢᴏ ᴋʟᴀɴᴜ!");
                p.sendMessage("§7ᴜᴢʏᴊ §e/ᴋʟᴀɴ ꜱᴛᴡᴏʀᴢ <ᴛᴀɢ> <ɴᴀᴢᴡᴀ> §7(ᴋᴏꜱᴢᴛ: §a" + CREATE_COST + "$§7)");
                return true;
            }
            openMainGUI(p, clans.get(currentTag));
            return true;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "stworz" -> {
                if (currentTag != null) {
                    p.sendMessage(PREFIX + "§cɴᴀʟᴇᴢʏꜱᴢ ᴊᴜᴢ ᴅᴏ ᴋʟᴀɴᴜ!");
                    return true;
                }
                if (args.length < 3) {
                    p.sendMessage(PREFIX + "§cᴘᴏᴘʀᴀᴡɴᴇ ᴜᴢʏᴄɪᴇ: §e/ᴋʟᴀɴ ꜱᴛᴡᴏʀᴢ <ᴛᴀɢ> <ɴᴀᴢᴡᴀ>");
                    return true;
                }
                String tag = args[1].toUpperCase();
                if (tag.length() < 2 || tag.length() > 5) {
                    p.sendMessage(PREFIX + "§cᴛᴀɢ ᴍᴜꜱɪ ᴍɪᴇᴄ ᴏᴅ 2 ᴅᴏ 5 ᴢɴᴀᴋᴏᴡ!");
                    return true;
                }
                if (clans.containsKey(tag)) {
                    p.sendMessage(PREFIX + "§cᴋʟᴀɴ ᴏ ᴛᴀᴋɪᴍ ᴛᴀɢᴜ ᴊᴜᴢ ɪꜱᴛɴɪᴇᴊᴇ!");
                    return true;
                }
                if (!econ.has(p, CREATE_COST)) {
                    p.sendMessage(PREFIX + "§cᴘᴏᴛʀᴢᴇʙᴜᴊᴇꜱᴢ §e" + CREATE_COST + "$§c!");
                    return true;
                }
                econ.withdrawPlayer(p, CREATE_COST);
                Clan clan = new Clan(tag, args[2], u);
                clans.put(tag, clan);
                playerClan.put(u, tag);
                updateNametag(p);
                saveData();
                Bukkit.broadcast(Component.text(PREFIX + "§7ɢʀᴀᴄᴢ §e" + p.getName() + " §7ᴢᴀʟᴏᴢʏʟ ᴋʟᴀɴ §8[§6" + tag + "§8] §e" + args[2] + "§7!"));
            }
            case "zapros" -> {
                if (currentTag == null) return true;
                Clan clan = clans.get(currentTag);
                if (!clan.isManager(u)) {
                    p.sendMessage(PREFIX + "§cᴛʏʟᴋᴏ ʟɪᴅᴇʀ ɪ ᴢᴀꜱᴛᴇᴘᴄᴀ ᴍᴏɢᴀ ᴢᴀᴘʀᴀꜱᴢᴀᴄ!");
                    return true;
                }
                if (args.length < 2) return true;
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null) {
                    p.sendMessage(PREFIX + "§cɢʀᴀᴄᴢ ᴊᴇꜱᴛ ᴏꜰꜰʟɪɴᴇ!");
                    return true;
                }
                if (playerClan.containsKey(target.getUniqueId())) {
                    p.sendMessage(PREFIX + "§cᴛᴇɴ ɢʀᴀᴄᴢ ᴍᴀ ᴊᴜᴢ ᴋʟᴀɴ!");
                    return true;
                }
                invites.computeIfAbsent(target.getUniqueId(), k -> new HashSet<>()).add(currentTag);
                p.sendMessage(PREFIX + "§aᴡʏꜱʟᴀɴᴏ ᴢᴀᴘʀᴏꜱᴢᴇɴɪᴇ ᴅᴏ §e" + target.getName() + "§a!");
                target.sendMessage(PREFIX + "§7ᴏᴛʀᴢʏᴍᴀʟᴇꜱ ᴢᴀᴘʀᴏꜱᴢᴇɴɪᴇ ᴅᴏ §8[§6" + currentTag + "§8]§7! ᴡᴘɪꜱᴢ §a/ᴋʟᴀɴ ᴅᴏʟᴀᴄᴢ " + currentTag);
            }
            case "dolacz" -> {
                if (currentTag != null || args.length < 2) return true;
                String tag = args[1].toUpperCase();
                Clan clan = clans.get(tag);
                if (clan == null || !invites.getOrDefault(u, Collections.emptySet()).contains(tag)) {
                    p.sendMessage(PREFIX + "§cɴɪᴇ ᴍᴀꜱᴢ ᴢᴀᴘʀᴏꜱᴢᴇɴɪᴀ ᴅᴏ ᴛᴇɢᴏ ᴋʟᴀɴᴜ!");
                    return true;
                }
                if (clan.getMembers().size() >= MAX_MEMBERS) {
                    p.sendMessage(PREFIX + "§cᴋʟᴀɴ ᴊᴇꜱᴛ ᴘᴇʟɴʏ!");
                    return true;
                }
                invites.get(u).remove(tag);
                clan.getMembers().add(u);
                clan.getPlayerKills().put(u, 0);
                playerClan.put(u, tag);
                updateNametag(p);
                saveData();
                sendClanMsg(clan, "§aɢʀᴀᴄᴢ §e" + p.getName() + " §aᴅᴏʟᴀᴄᴢʏʟ ᴅᴏ ᴋʟᴀɴᴜ!");
            }
            case "wyrzuc" -> {
                if (currentTag == null || args.length < 2) return true;
                Clan clan = clans.get(currentTag);
                if (!clan.isManager(u)) return true;
                OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
                UUID tu = target.getUniqueId();
                if (!clan.getMembers().contains(tu) || clan.getLeader().equals(tu)) return true;
                clan.getMembers().remove(tu);
                clan.getDeputies().remove(tu);
                clan.getPlayerKills().remove(tu);
                playerClan.remove(tu);
                if (target.isOnline() && target.getPlayer() != null) {
                    updateNametag(target.getPlayer());
                    target.getPlayer().sendMessage(PREFIX + "§cᴢᴏꜱᴛᴀʟᴇꜱ ᴡʏʀᴢᴜᴄᴏɴʏ ᴢ ᴋʟᴀɴᴜ!");
                }
                saveData();
                sendClanMsg(clan, "§cɢʀᴀᴄᴢ §e" + target.getName() + " §cᴢᴏꜱᴛᴀʟ ᴡʏʀᴢᴜᴄᴏɴʏ!");
            }
            case "zastepca" -> {
                if (currentTag == null || args.length < 2) return true;
                Clan clan = clans.get(currentTag);
                if (!clan.getLeader().equals(u)) return true;
                OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
                UUID tu = target.getUniqueId();
                if (!clan.getMembers().contains(tu) || tu.equals(u)) return true;
                if (clan.getDeputies().contains(tu)) {
                    clan.getDeputies().remove(tu);
                    sendClanMsg(clan, "§e" + target.getName() + " §cꜱᴛʀᴀᴄɪʟ ʀᴀɴɢᴇ ᴢᴀꜱᴛᴇᴘᴄʏ.");
                } else {
                    clan.getDeputies().add(tu);
                    sendClanMsg(clan, "§e" + target.getName() + " §aᴢᴏꜱᴛᴀʟ ᴢᴀꜱᴛᴇᴘᴄᴀ ᴋʟᴀɴᴜ!");
                }
                saveData();
            }
            case "opusc" -> {
                if (currentTag == null) return true;
                Clan clan = clans.get(currentTag);
                if (clan.getLeader().equals(u)) {
                    p.sendMessage(PREFIX + "§cᴜᴢʏᴊ §e/ᴋʟᴀɴ ᴜꜱᴜɴ§c, ᴀʙʏ ʀᴏᴢᴡɪᴀᴢᴀᴄ ᴋʟᴀɴ!");
                    return true;
                }
                clan.getMembers().remove(u);
                clan.getDeputies().remove(u);
                playerClan.remove(u);
                updateNametag(p);
                saveData();
                sendClanMsg(clan, "§cɢʀᴀᴄᴢ §e" + p.getName() + " §cᴏᴘᴜꜱᴄɪʟ ᴋʟᴀɴ!");
            }
            case "usun" -> {
                if (currentTag == null) return true;
                Clan clan = clans.get(currentTag);
                if (!clan.getLeader().equals(u)) return true;
                clans.remove(currentTag);
                for (UUID mu : clan.getMembers()) {
                    playerClan.remove(mu);
                    Player online = Bukkit.getPlayer(mu);
                    if (online != null) updateNametag(online);
                }
                saveData();
                Bukkit.broadcast(Component.text(PREFIX + "§7ᴋʟᴀɴ §8[§6" + currentTag + "§8] §7ᴢᴏꜱᴛᴀʟ ʀᴏᴢᴡɪᴀᴢᴀɴʏ!"));
            }
            case "wplac" -> {
                if (currentTag == null || args.length < 2) return true;
                Clan clan = clans.get(currentTag);
                try {
                    double amt = Double.parseDouble(args[1]);
                    if (amt <= 0 || !econ.has(p, amt)) {
                        p.sendMessage(PREFIX + "§cɴɪᴇ ᴍᴀꜱᴢ ᴛʏʟᴇ ᴘɪᴇɴɪᴇᴅᴢʏ!");
                        return true;
                    }
                    econ.withdrawPlayer(p, amt);
                    clan.setBank(clan.getBank() + amt);
                    saveData();
                    sendClanMsg(clan, "§aɢʀᴀᴄᴢ §e" + p.getName() + " §aᴡᴘʟᴀᴄɪʟ §e" + amt + "$ §aᴅᴏ ꜱᴋᴀʀʙᴄᴀ!");
                } catch (NumberFormatException ignored) {}
            }
            case "bazau" -> {
                if (currentTag == null) return true;
                Clan clan = clans.get(currentTag);
                if (!clan.isManager(u)) return true;
                clan.setBase(p.getLocation());
                saveData();
                sendClanMsg(clan, "§aᴜꜱᴛᴀᴡɪᴏɴᴏ ɴᴏᴡᴀ ʙᴀᴢᴇ ᴋʟᴀɴᴜ!");
            }
            case "baza" -> {
                if (currentTag == null) return true;
                teleportToBase(p, clans.get(currentTag));
            }
            case "pvp" -> {
                if (currentTag == null) return true;
                Clan clan = clans.get(currentTag);
                if (!clan.isManager(u)) return true;
                clan.setPvp(!clan.isPvp());
                saveData();
                sendClanMsg(clan, clan.isPvp() ? "§aᴘᴠᴘ ᴡ ᴋʟᴀɴɪᴇ ᴡʟᴀᴄᴢᴏɴᴇ!" : "§cᴘᴠᴘ ᴡ ᴋʟᴀɴɪᴇ ᴡʏʟᴀᴄᴢᴏɴᴇ!");
            }
        }
        return true;
    }

    private void teleportToBase(Player p, Clan clan) {
        if (clan.getBase() == null) {
            p.sendMessage(PREFIX + "§cᴋʟᴀɴ ɴɪᴇ ᴍᴀ ᴜꜱᴛᴀᴡɪᴏɴᴇᴊ ʙᴀᴢʏ!");
            return;
        }
        Location start = p.getLocation();
        new BukkitRunnable() {
            int sec = 5;
            @Override
            public void run() {
                if (!p.isOnline()) { cancel(); return; }
                if (p.getLocation().distance(start) > 0.3) {
                    p.showTitle(Title.title(Component.text("§c§lᴀɴᴜʟᴏᴡᴀɴᴏ!"), Component.text("§7ᴘᴏʀᴜꜱᴢʏʟᴇꜱ ꜱɪᴇ!"), Title.Times.times(Duration.ZERO, Duration.ofSeconds(2), Duration.ofMillis(500))));
                    cancel();
                    return;
                }
                if (sec <= 0) {
                    p.teleport(clan.getBase());
                    p.showTitle(Title.title(Component.text("§a§lʙᴀᴢᴀ ᴋʟᴀɴᴜ"), Component.text("§7ᴘʀᴢᴇᴛᴇʟᴇᴘᴏʀᴛᴏᴡᴀɴᴏ!"), Title.Times.times(Duration.ZERO, Duration.ofSeconds(2), Duration.ofMillis(500))));
                    cancel();
                    return;
                }
                p.showTitle(Title.title(Component.text("§e§lᴛᴇʟᴇᴘᴏʀᴛᴀᴄᴊᴀ ᴢᴀ §c§l" + sec), Component.text("§7ɴɪᴇ ʀᴜꜱᴢᴀᴊ ꜱɪᴇ!"), Title.Times.times(Duration.ZERO, Duration.ofMillis(1200), Duration.ZERO)));
                p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 1f, 1f);
                sec--;
            }
        }.runTaskTimer(this, 0L, 20L);
    }

    private ItemStack createItem(Material mat, String name, String... lore) {
        ItemStack is = new ItemStack(mat);
        ItemMeta meta = is.getItemMeta();
        meta.displayName(Component.text(name));
        List<Component> l = new ArrayList<>();
        for (String s : lore) l.add(Component.text(s));
        meta.lore(l);
        is.setItemMeta(meta);
        return is;
    }

    private void openMainGUI(Player p, Clan clan) {
        Inventory gui = Bukkit.createInventory(null, 27, Component.text("§8§lᴘᴀɴᴇʟ ᴋʟᴀɴᴜ: §e" + clan.getTag()));
        ItemStack glass = createItem(Material.GRAY_STAINED_GLASS_PANE, "§8");
        for (int i = 0; i < 27; i++) gui.setItem(i, glass);

        String pvpStr = clan.isPvp() ? "§aᴡʟᴀᴄᴢᴏɴᴇ" : "§cᴡʏʟᴀᴄᴢᴏɴᴇ";
        String leaderName = Bukkit.getOfflinePlayer(clan.getLeader()).getName();

        gui.setItem(10, createItem(Material.BOOK, "§6§lɪɴꜰᴏʀᴍᴀᴄᴊᴇ ᴏ ᴋʟᴀɴɪᴇ",
                "§7ᴛᴀɢ: §e[" + clan.getTag() + "]",
                "§7ɴᴀᴢᴡᴀ: §f" + clan.getName(),
                "§7ʟɪᴅᴇʀ: §f" + leaderName,
                "§7ᴄᴢʟᴏɴᴋᴏᴡɪᴇ: §f" + clan.getMembers().size() + "/" + MAX_MEMBERS,
                "§7ꜱᴋᴀʀʙɪᴇᴄ: §a" + clan.getBank() + "$",
                "§7ᴢᴀʙᴏᴊꜱᴛᴡᴀ: §c" + clan.getTotalKills(),
                "§7ᴘᴠᴘ: " + pvpStr));

        gui.setItem(12, createItem(Material.PLAYER_HEAD, "§e§lᴄᴢʟᴏɴᴋᴏᴡɪᴇ ᴋʟᴀɴᴜ", "§7ᴋʟɪᴋɴɪᴊ ʟᴘᴍ, ᴀʙʏ ᴢᴏʙᴀᴄᴢʏᴄ ʟɪꜱᴛᴇ!"));
        gui.setItem(14, createItem(Material.CHEST, "§6§lᴍᴀɢᴀᴢʏɴ ᴋʟᴀɴᴏᴡʏ", "§7ᴋʟɪᴋɴɪᴊ ʟᴘᴍ, ᴀʙʏ ᴏᴛᴡᴏʀᴢʏᴄ ꜱᴋʀᴢʏɴɪᴇ!"));
        gui.setItem(16, createItem(Material.LIME_BED, "§a§lʙᴀᴢᴀ ᴋʟᴀɴᴏᴡᴀ", "§7ᴋʟɪᴋɴɪᴊ ʟᴘᴍ, ᴀʙʏ ꜱɪᴇ ᴛᴇᴘɴᴀᴄ!"));
        gui.setItem(22, createItem(Material.IRON_SWORD, "§c§lᴘᴠᴘ ᴡ ᴋʟᴀɴɪᴇ: " + pvpStr, "§7ᴋʟɪᴋɴɪᴊ, ᴀʙʏ ᴘʀᴢᴇʟᴀᴄᴢʏᴄ!"));
        p.openInventory(gui);
    }

    private void openMembersGUI(Player p, Clan clan) {
        Inventory gui = Bukkit.createInventory(null, 27, Component.text("§8§lᴄᴢʟᴏɴᴋᴏᴡɪᴇ ᴋʟᴀɴᴜ"));
        ItemStack glass = createItem(Material.GRAY_STAINED_GLASS_PANE, "§8");
        for (int i = 0; i < 27; i++) gui.setItem(i, glass);

        int slot = 0;
        for (UUID mu : clan.getMembers()) {
            OfflinePlayer off = Bukkit.getOfflinePlayer(mu);
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta sm = (SkullMeta) head.getItemMeta();
            sm.setOwningPlayer(off);
            sm.displayName(Component.text("§e§l" + off.getName()));
            String role = clan.getLeader().equals(mu) ? "§c§lʟɪᴅᴇʀ" : (clan.getDeputies().contains(mu) ? "§6§lᴢᴀꜱᴛᴇᴘᴄᴀ" : "§7ᴄᴢʟᴏɴᴇᴋ");
            String status = off.isOnline() ? "§aᴏɴʟɪɴᴇ" : "§cᴏꜰꜰʟɪɴᴇ";
            int kills = clan.getPlayerKills().getOrDefault(mu, 0);
            sm.lore(List.of(Component.text("§7ʀᴀɴɢᴀ: " + role), Component.text("§7ꜱᴛᴀᴛᴜꜱ: " + status), Component.text("§7ᴢᴀʙᴏᴊꜱᴛᴡᴀ: §c" + kills)));
            head.setItemMeta(sm);
            gui.setItem(slot++, head);
        }
        gui.setItem(22, createItem(Material.ARROW, "§c§lᴘᴏᴡʀᴏᴛ"));
        p.openInventory(gui);
    }

    @EventHandler
    public void onInvClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        String title = LegacyComponentSerializer.legacySection().serialize(e.getView().title());
        String tag = playerClan.get(p.getUniqueId());
        if (tag == null) return;
        Clan clan = clans.get(tag);

        if (title.startsWith("§8§lᴘᴀɴᴇʟ ᴋʟᴀɴᴜ:")) {
            e.setCancelled(true);
            int slot = e.getRawSlot();
            if (slot == 12) openMembersGUI(p, clan);
            else if (slot == 14) p.openInventory(clan.getVault());
            else if (slot == 16) { p.closeInventory(); teleportToBase(p, clan); }
            else if (slot == 22 && clan.isManager(p.getUniqueId())) {
                clan.setPvp(!clan.isPvp());
                saveData();
                openMainGUI(p, clan);
            }
        } else if (title.equals("§8§lᴄᴢʟᴏɴᴋᴏᴡɪᴇ ᴋʟᴀɴᴜ")) {
            e.setCancelled(true);
            if (e.getRawSlot() == 22) openMainGUI(p, clan);
        }
    }

    @EventHandler
    public void onInvClose(InventoryCloseEvent e) {
        String title = LegacyComponentSerializer.legacySection().serialize(e.getView().title());
        if (title.startsWith("§8§lᴍᴀɢᴀᴢʏɴ ᴋʟᴀɴᴏᴡʏ:")) saveData();
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        updateNametag(e.getPlayer());
    }

    @EventHandler
    public void onDamage(EntityDamageByEntityEvent e) {
        if (e.getEntity() instanceof Player victim && e.getDamager() instanceof Player attacker) {
            String t1 = playerClan.get(attacker.getUniqueId());
            String t2 = playerClan.get(victim.getUniqueId());
            if (t1 != null && t1.equals(t2) && !clans.get(t1).isPvp()) {
                e.setCancelled(true);
                attacker.sendMessage(PREFIX + "§cᴘᴠᴘ ᴡ ᴋʟᴀɴɪᴇ ᴊᴇꜱᴛ ᴡʏʟᴀᴄᴢᴏɴᴇ!");
            }
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        Player killer = e.getEntity().getKiller();
        if (killer != null && !killer.equals(e.getEntity())) {
            String tag = playerClan.get(killer.getUniqueId());
            if (tag != null) {
                clans.get(tag).addKill(killer.getUniqueId());
                saveData();
            }
        }
    }

    @EventHandler
    public void onChat(AsyncChatEvent e) {
        Player p = e.getPlayer();
        String tag = playerClan.get(p.getUniqueId());
        String msg = PlainTextComponentSerializer.plainText().serialize(e.message());

        if (tag != null) {
            Clan clan = clans.get(tag);
            if (msg.startsWith("!") && msg.length() > 1) {
                e.setCancelled(true);
                sendClanMsg(clan, "§e" + p.getName() + "§8: §f" + msg.substring(1));
                return;
            }
            e.renderer((source, sourceDisplayName, message, viewer) ->
                    Component.text("§8[§6" + tag + "§8] §7" + p.getName() + "§8: §f").append(message));
        }
    }

    private void saveData() {
        dataFile = new File(getDataFolder(), "data.yml");
        dataConfig = new YamlConfiguration();
        for (Clan c : clans.values()) {
            String p = "clans." + c.getTag();
            dataConfig.set(p + ".name", c.getName());
            dataConfig.set(p + ".leader", c.getLeader().toString());
            dataConfig.set(p + ".bank", c.getBank());
            dataConfig.set(p + ".pvp", c.isPvp());
            dataConfig.set(p + ".kills", c.getTotalKills());
            dataConfig.set(p + ".base", c.getBase());
            dataConfig.set(p + ".members", c.getMembers().stream().map(UUID::toString).toList());
            dataConfig.set(p + ".deputies", c.getDeputies().stream().map(UUID::toString).toList());
            dataConfig.set(p + ".vault", c.getVault().getContents());
        }
        try { dataConfig.save(dataFile); } catch (IOException e) { e.printStackTrace(); }
    }

    private void loadData() {
        dataFile = new File(getDataFolder(), "data.yml");
        if (!dataFile.exists()) return;
        dataConfig = YamlConfiguration.loadConfiguration(dataFile);
        if (!dataConfig.contains("clans")) return;
        for (String tag : dataConfig.getConfigurationSection("clans").getKeys(false)) {
            String p = "clans." + tag;
            String name = dataConfig.getString(p + ".name");
            UUID leader = UUID.fromString(dataConfig.getString(p + ".leader"));
            Clan c = new Clan(tag, name, leader);
            c.setBank(dataConfig.getDouble(p + ".bank"));
            c.setPvp(dataConfig.getBoolean(p + ".pvp"));
            c.setTotalKills(dataConfig.getInt(p + ".kills"));
            c.setBase(dataConfig.getLocation(p + ".base"));
            for (String m : dataConfig.getStringList(p + ".members")) {
                UUID mu = UUID.fromString(m);
                c.getMembers().add(mu);
                playerClan.put(mu, tag);
            }
            for (String d : dataConfig.getStringList(p + ".deputies")) {
                c.getDeputies().add(UUID.fromString(d));
            }
            List<?> vaultList = dataConfig.getList(p + ".vault");
            if (vaultList != null) {
                c.setVaultContents(vaultList.toArray(new ItemStack[0]));
            }
            clans.put(tag, c);
        }
    }
}
