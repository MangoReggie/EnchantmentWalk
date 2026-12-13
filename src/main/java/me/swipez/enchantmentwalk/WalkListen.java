package me.swipez.enchantmentwalk;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;


public class WalkListen implements Listener {
    EnchantmentWalk plugin;

    public WalkListen(EnchantmentWalk plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerWalk(PlayerMoveEvent e){
        // Check if game has started
        if (plugin.gamestarted && e.getTo() != null){
            Player p = e.getPlayer();
            Location block = e.getTo().getBlock().getLocation();
            Location lastLoc = plugin.newloc.get(p.getUniqueId());
            // Only trigger when horizontal block coordinates (X or Z) change, so jumping/falling doesn't double-count
            if (lastLoc == null || lastLoc.getBlockX() != block.getBlockX() || lastLoc.getBlockZ() != block.getBlockZ()){
                // Inventory enchant system
                ItemStack[] inventory = p.getInventory().getContents();
                List<Integer> slotswithitems = getSlotsWithItems(p.getInventory());
                Random rand = new Random();
                int listsize = slotswithitems.size();
                if (listsize > 0){
                    int randomslot = rand.nextInt(listsize);
                    enchantInventory(inventory, plugin.getConfig().getBoolean("enchantfullinventory"), p, block, slotswithitems, randomslot);
                } else {
                    plugin.newloc.put(p.getUniqueId(), block);
                }
            }
        }
    }
    public static List<Integer> getSlotsWithItems(Inventory inventory){
        List<Integer> itemslots = new ArrayList<>();
        for (int i=0;i<inventory.getSize();i++){
            if (inventory.getItem(i) != null){
                itemslots.add(i);
            }
        }
        return itemslots;
    }
    private Enchantment getRandomEnchantment() {
        List<Enchantment> enchantments = Registry.ENCHANTMENT.stream().toList();
        return enchantments.get((int) (Math.random() * enchantments.size()));
    }

    public void enchantInventory(ItemStack[] inventory, Boolean configoption, Player p, Location block, List<Integer> slotswithitems, Integer randomslot){
        plugin.newloc.put(p.getUniqueId(), block);
        addOneToCounter(p, plugin);
        if (configoption){
            for (ItemStack item : inventory){
                if (item != null){
                    enchantItem(item);
                }
            }
        }
        else {
            ItemStack item = inventory[slotswithitems.get(randomslot)];
            enchantItem(item);
        }
    }

    private void enchantItem(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return;
        }
        boolean nosilktouch = plugin.getConfig().getBoolean("nosilktouch");
        boolean allowCurses = plugin.getConfig().getBoolean("curses", true);
        Enchantment randEnchant = pickEnchantment(nosilktouch, allowCurses);
        Map<Enchantment, Integer> enchants = meta.getEnchants();

        Enchantment target = enchants.containsKey(randEnchant) ? randEnchant : pickEnchantment(nosilktouch, allowCurses);
        boolean limitEnchants = plugin.getConfig().getBoolean("enchantlimit", true);
        if (enchants.containsKey(target)) {
            int enchvalue = computeNextLevel(enchants.get(target));
            meta.addEnchant(target, enchvalue, !limitEnchants);
        } else {
            meta.addEnchant(target, 1, !limitEnchants);
        }
        item.setItemMeta(meta);
    }

    private Enchantment pickEnchantment(boolean nosilktouch, boolean allowCurses) {
        Enchantment ench;
        int attempts = 0;
        do {
            ench = getRandomEnchantment();
            attempts++;
        } while (attempts < 50 && ((nosilktouch && ench.equals(Enchantment.SILK_TOUCH)) || (!allowCurses && isCurse(ench))));
        return ench;
    }

    private boolean isCurse(Enchantment ench) {
        return ench.equals(Enchantment.BINDING_CURSE) || ench.equals(Enchantment.VANISHING_CURSE);
    }

    private int computeNextLevel(int currentLevel) {
        int next = currentLevel + 1;
        if (!plugin.getConfig().getBoolean("enchantlimit", true)) {
            int max = plugin.getConfig().getInt("maxenchant", 255);
            if (next > max) {
                next = max;
            }
        }
        return next;
    }
    public static void addOneToCounter(Player p, EnchantmentWalk plugin){
        int numofench = plugin.numofench.get(p.getUniqueId()) + 1;
        plugin.numofench.put(p.getUniqueId(), numofench);
        // Dummy Counter
        int hundcount = plugin.hundcount.get(p.getUniqueId()) + 1;
        plugin.hundcount.put(p.getUniqueId(), hundcount);
        // Checks every 100, then resets back to 0, triggering the if statement
        if (plugin.hundcount.get(p.getUniqueId()) >= 100) {
            plugin.hundcount.put(p.getUniqueId(), 0);
            p.sendMessage("[" + ChatColor.LIGHT_PURPLE + "!" + ChatColor.WHITE + "]" + " You have been enchanted " + ChatColor.LIGHT_PURPLE + ChatColor.BOLD + plugin.numofench.get(p.getUniqueId()) + " times!");
        }
    }
    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent e){
        if (plugin.gamestarted){
            Player player = e.getPlayer();
            Location block = player.getWorld().getBlockAt(player.getLocation()).getLocation();
            plugin.newloc.put(player.getUniqueId(), block);
        }
    }
}
