package me.emotes;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.EnumMap;
import java.util.Map;

public class Rig {
    private static final float HIP = 0.7f;

    private final EmotePlugin plugin;
    private final Animation animation;
    private final Map<Part, ItemDisplay> displays = new EnumMap<>(Part.class);
    final Player owner;
    private int tick;

    Rig(EmotePlugin plugin, Player owner, Animation animation) {
        this.plugin = plugin;
        this.owner = owner;
        this.animation = animation;

        Location spot = owner.getLocation();
        spot.setYaw(owner.getBodyYaw() + 180);
        spot.setPitch(0);

        for (Part part : Part.values()) {
            ItemStack head = skin(part);
            displays.put(part, spot.getWorld().spawn(spot, ItemDisplay.class, d -> {
                d.setPersistent(false);
                d.setVisibleByDefault(false);
                d.setItemStack(head);
                d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.THIRDPERSON_RIGHTHAND);
                d.setViewRange(0.6f);
                pose(part, d);
            }));
        }
    }

    private ItemStack skin(Part part) {
        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) item.getItemMeta();
        meta.setPlayerProfile(owner.getPlayerProfile());
        String prefix = plugin.getConfig().getString("model-prefix");
        meta.setItemModel(new NamespacedKey("animated_java", prefix + part.id()));
        item.setItemMeta(meta);
        return item;
    }

    private Quaternionf rotation(String bone) {
        Vector3f deg = animation.sample(bone, tick);
        return new Quaternionf().rotationZYX(
                (float) Math.toRadians(deg.z),
                (float) Math.toRadians(deg.y),
                (float) Math.toRadians(deg.x));
    }

    private void pose(Part part, ItemDisplay display) {
        Quaternionf root = rotation("root");
        Vector3f pivot = Animation.vector(plugin.getConfig().getList("rig." + part.id()));

        pivot.sub(0, HIP, 0).rotate(root).add(0, HIP, 0);
        pivot.add(animation.sample("root_pos", tick));
        pivot.y -= part.offset;

        Quaternionf turn = new Quaternionf(root).mul(rotation(part.id()));
        display.setTransformation(new Transformation(pivot, turn, new Vector3f(1), new Quaternionf()));
    }

    void show(Player viewer) {
        if (plugin.isBedrock(viewer)) return;
        displays.values().forEach(d -> viewer.showEntity(plugin, d));
        if (!viewer.equals(owner)) viewer.hidePlayer(plugin, owner);
    }

    boolean step() {
        tick += 2;
        if (tick > animation.length) return false;

        displays.forEach((part, display) -> {
            display.setInterpolationDelay(0);
            display.setInterpolationDuration(2);
            pose(part, display);
        });
        return true;
    }

    void remove() {
        displays.values().forEach(ItemDisplay::remove);
        plugin.getServer().getOnlinePlayers().forEach(p -> p.showPlayer(plugin, owner));
    }
}
