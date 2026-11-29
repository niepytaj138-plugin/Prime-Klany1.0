package pl.twojserwer.klany;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import java.util.*;

public class Clan {
    private final String tag;
    private final String name;
    private UUID leader;
    private final Set<UUID> deputies = new HashSet<>();
    private final Set<UUID> members = new HashSet<>();
    private final Map<UUID, Integer> playerKills = new HashMap<>();
    private double bank = 0;
    private boolean pvp = false;
    private int totalKills = 0;
    private Location base;
    private final Inventory vault;

    public Clan(String tag, String name, UUID leader) {
        this.tag = tag.toUpperCase();
        this.name = name;
        this.leader = leader;
        this.members.add(leader);
        this.playerKills.put(leader, 0);
        this.vault = Bukkit.createInventory(null, 27, "§8§lᴍᴀɢᴀᴢʏɴ ᴋʟᴀɴᴏᴡʏ: §e" + this.tag);
    }

    public String getTag() { return tag; }
    public String getName() { return name; }
    public UUID getLeader() { return leader; }
    public Set<UUID> getDeputies() { return deputies; }
    public Set<UUID> getMembers() { return members; }
    public Map<UUID, Integer> getPlayerKills() { return playerKills; }
    public double getBank() { return bank; }
    public void setBank(double bank) { this.bank = Math.max(0, bank); }
    public boolean isPvp() { return pvp; }
    public void setPvp(boolean pvp) { this.pvp = pvp; }
    public int getTotalKills() { return totalKills; }
    public void setTotalKills(int totalKills) { this.totalKills = totalKills; }
    public Location getBase() { return base; }
    public void setBase(Location base) { this.base = base; }
    public Inventory getVault() { return vault; }

    public boolean isManager(UUID uuid) {
        return leader.equals(uuid) || deputies.contains(uuid);
    }

    public void addKill(UUID killer) {
        totalKills++;
        playerKills.put(killer, playerKills.getOrDefault(killer, 0) + 1);
    }

    public void setVaultContents(ItemStack[] items) {
        if (items != null) vault.setContents(items);
    }
}

