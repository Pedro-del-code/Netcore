package dev.networkcore.menu;

import dev.networkcore.message.MessageService;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

/**
 * Item (bússola) que abre o menu de modos. Útil no Bedrock, onde digitar
 * comandos é mais incômodo. O item é marcado com PersistentDataContainer,
 * então renomeá-lo ou trocar o texto na config não quebra a detecção.
 */
public final class JoinItemListener implements Listener {

    private final JavaPlugin plugin;
    private final MessageService messages;
    private final ModeMenu modeMenu;
    private final NamespacedKey key;

    public JoinItemListener(JavaPlugin plugin, MessageService messages, ModeMenu modeMenu) {
        this.plugin = plugin;
        this.messages = messages;
        this.modeMenu = modeMenu;
        this.key = new NamespacedKey(plugin, "mode_selector");
    }

    /** Entrega o item se estiver ativado e o jogador ainda não tiver um. */
    public void give(Player player) {
        ConfigurationSection c = plugin.getConfig().getConfigurationSection("join-item");
        if (c == null || !c.getBoolean("enabled", true) || hasItem(player)) {
            return;
        }
        Material material = Material.matchMaterial(c.getString("material", "COMPASS"));
        if (material == null || !material.isItem()) {
            material = Material.COMPASS;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(ModeMenu.noItalic(messages.parse(c.getString("name", "Modos"))));
        List<Component> lore = c.getStringList("lore").stream()
                .map(line -> ModeMenu.noItalic(messages.parse(line))).toList();
        meta.lore(lore);
        meta.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);

        PlayerInventory inventory = player.getInventory();
        int slot = c.getInt("slot", 4);
        ItemStack current = (slot >= 0 && slot <= 8) ? inventory.getItem(slot) : null;
        if (slot >= 0 && slot <= 8 && (current == null || current.getType().isAir())) {
            inventory.setItem(slot, item);
        } else {
            inventory.addItem(item);
        }
    }

    private boolean hasItem(Player player) {
        for (ItemStack stack : player.getInventory().getContents()) {
            if (isModeItem(stack)) {
                return true;
            }
        }
        return false;
    }

    private boolean isModeItem(ItemStack stack) {
        return stack != null && stack.hasItemMeta()
                && stack.getItemMeta().getPersistentDataContainer().has(key, PersistentDataType.BYTE);
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        if (isModeItem(event.getItem())) {
            event.setCancelled(true);
            modeMenu.open(event.getPlayer());
        }
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        if (plugin.getConfig().getBoolean("join-item.prevent-drop", true)
                && isModeItem(event.getItemDrop().getItemStack())) {
            event.setCancelled(true);
        }
    }
}
