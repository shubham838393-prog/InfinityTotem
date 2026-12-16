package com.example.infinitytotem;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.EntityEffect;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.List;

/**
 * Adds an "Infinity" option for Totems of Undying.
 *
 * Players combine a Totem of Undying with an Enchanted Book that has
 * Infinity in an anvil. The resulting totem is marked as infinite and is
 * never used up when it saves the player from death.
 */
public class InfinityTotemPlugin extends JavaPlugin implements Listener {

    private NamespacedKey infiniteKey;
    private Enchantment infinity;

    @Override
    public void onEnable() {
        infiniteKey = new NamespacedKey(this, "infinite_totem");
        infinity = Registry.ENCHANTMENT.get(NamespacedKey.minecraft("infinity"));
        if (infinity == null) {
            getLogger().severe("Could not find the Infinity enchantment. The plugin will not work.");
            return;
        }
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("InfinityTotem enabled.");
    }

    /** Anvil: Totem of Undying + Enchanted Book (Infinity) = Infinity Totem. */
    @EventHandler
    public void onAnvil(PrepareAnvilEvent event) {
        if (infinity == null) return;

        ItemStack left = event.getInventory().getFirstItem();
        ItemStack right = event.getInventory().getSecondItem();
        if (left == null || right == null) return;
        if (left.getType() != Material.TOTEM_OF_UNDYING) return;
        if (right.getType() != Material.ENCHANTED_BOOK) return;
        if (!(right.getItemMeta() instanceof EnchantmentStorageMeta books)) return;
        if (!books.hasStoredEnchant(infinity)) return;
        if (isInfinite(left)) return;

        ItemStack result = left.clone();
        ItemMeta meta = result.getItemMeta();
        meta.getPersistentDataContainer().set(infiniteKey, PersistentDataType.BYTE, (byte) 1);
        meta.lore(List.of(Component.text("Infinity", NamedTextColor.AQUA)));
        meta.setEnchantmentGlintOverride(true);
        result.setItemMeta(meta);

        event.setResult(result);
    }

    /**
     * Intercepts lethal damage before vanilla's totem logic runs. If the
     * player holds an infinite totem, the death is cancelled, the vanilla
     * totem effects are applied, and the totem is not used up.
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (event.getCause() == DamageCause.VOID || event.getCause() == DamageCause.SUICIDE) return;

        double damageLeft = player.getHealth() - event.getFinalDamage();
        if (damageLeft > 0) return; // not a lethal hit

        if (!holdsInfiniteTotem(player)) return;

        event.setCancelled(true);
        player.setHealth(1.0);
        player.setFireTicks(0);
        player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 800, 1));
        player.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 100, 1));
        player.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 800, 0));
        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 800, 0));
        player.playEffect(EntityEffect.TOTEM_RESURRECT);
    }

    private boolean holdsInfiniteTotem(Player player) {
        return isInfinite(player.getInventory().getItemInMainHand())
                || isInfinite(player.getInventory().getItemInOffHand());
    }

    private boolean isInfinite(ItemStack item) {
        if (item == null || item.getType() != Material.TOTEM_OF_UNDYING) return false;
        ItemMeta meta = item.getItemMeta();
        return meta != null && meta.getPersistentDataContainer().has(infiniteKey, PersistentDataType.BYTE);
    }
          }
