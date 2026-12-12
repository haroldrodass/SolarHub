package dev.eychro.solarHub.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;

import java.util.ArrayList;
import java.util.List;

public class ItemBuilder {

    private final ItemStack item;
    private final ItemMeta meta;

    public ItemBuilder(Material material) {
        this(material, 1);
    }

    public ItemBuilder(Material material, int amount) {
        Material safe = (material == null || !material.isItem() || material.isAir()) ? Material.STONE : material;
        this.item = new ItemStack(safe, Math.clamp(amount, 1, 99));
        this.meta = this.item.getItemMeta();
    }

    public ItemBuilder name(String name) {
        return name(null, name);
    }

    public ItemBuilder name(Player player, String name) {
        if (meta != null && name != null) {
            meta.displayName(TextUtil.format(player, name)
                    .decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE));
        }
        return this;
    }

    public ItemBuilder name(Component component) {
        if (meta != null && component != null) {
            meta.displayName(component.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE));
        }
        return this;
    }

    public ItemBuilder lore(List<String> lines) {
        return lore(null, lines);
    }

    public ItemBuilder lore(Player player, List<String> lines) {
        if (meta != null && lines != null) {
            List<Component> components = new ArrayList<>(lines.size());
            for (String line : lines) {
                components.add(TextUtil.format(player, line)
                        .decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE));
            }
            meta.lore(components);
        }
        return this;
    }

    public ItemBuilder amount(int amount) {
        item.setAmount(Math.clamp(amount, 1, 99));
        return this;
    }

    public ItemBuilder glow(boolean glow) {
        if (meta != null && glow) {
            meta.setEnchantmentGlintOverride(true);
        }
        return this;
    }

    public ItemBuilder hideFlags() {
        if (meta != null) {
            meta.addItemFlags(ItemFlag.values());
        }
        return this;
    }

    public ItemBuilder customModelData(int data) {
        if (meta != null && data > 0) {
            CustomModelDataComponent component = meta.getCustomModelDataComponent();
            component.setFloats(List.of((float) data));
            meta.setCustomModelDataComponent(component);
        }
        return this;
    }

    public ItemBuilder skullOwner(Player player) {
        if (meta instanceof SkullMeta skullMeta && player != null) {
            skullMeta.setOwningPlayer(player);
        }
        return this;
    }

    public ItemBuilder leatherColor(Color color) {
        if (meta instanceof LeatherArmorMeta leatherMeta && color != null) {
            leatherMeta.setColor(color);
        }
        return this;
    }

    public ItemStack build() {
        if (meta != null) {
            item.setItemMeta(meta);
        }
        return item;
    }
}
