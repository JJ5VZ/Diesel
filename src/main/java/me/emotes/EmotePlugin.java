package me.emotes;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.geysermc.geyser.api.GeyserApi;
import org.geysermc.geyser.api.event.EventRegistrar;
import org.geysermc.geyser.api.event.bedrock.ClientEmoteEvent;
// annoying...
// funnily enough thisis the first time i wont shorten shit because its my first time using java

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class EmotePlugin extends JavaPlugin implements Listener, EventRegistrar {
    private final Map<String, Animation> animations = new HashMap<>();
    private final Map<UUID, Rig> rigs = new HashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();

        ConfigurationSection section = getConfig().getConfigurationSection("animations");
        if (section != null) {
            for (String name : section.getKeys(false)) {
                animations.put(name, new Animation(section.getConfigurationSection(name)));
                // im sorry what the actual fuck was i doing here i came back here like a day later
            }
        }

        getServer().getPluginManager().registerEvents(this, this);
        GeyserApi.api().eventBus().register(this, this);
        GeyserApi.api().eventBus().subscribe(this, ClientEmoteEvent.class, this::onEmote);
        // no way i got the hang of it (ill forget it 3 days later)

        Bukkit.getScheduler().runTaskTimer(this, () -> rigs.values().removeIf(rig -> {
            if (rig.step()) return false;
            rig.remove();
            return true;
        }), 2, 2);
    }

    @Override
    public void onDisable() {
        rigs.values().forEach(Rig::remove);
        rigs.clear();
    }

    private void onEmote(ClientEmoteEvent event) {
        UUID uuid = event.connection().javaUuid();
        String emote = event.emoteId();

        Bukkit.getScheduler().runTask(this, () -> {
            Player player = Bukkit.getPlayer(uuid);
            if (player == null) return;

            String name = getConfig().getString("emotes." + emote);
            if (name == null) {
                getLogger().info(player.getName() + " used unknown string /e " + emote);
                name = getConfig().getString("fallback");
            }
            play(player, name);
            // opsec
        });
    }

    private boolean play(Player player, String name) {
        Animation animation = animations.get(name);
        if (animation == null || player.isInsideVehicle() || player.isDead()) return false;

        stop(player);
        Rig rig = new Rig(this, player, animation);
        rigs.put(player.getUniqueId(), rig);
        Bukkit.getOnlinePlayers().forEach(rig::show);
        return true;
    }

    private void stop(Player player) {
        Rig rig = rigs.remove(player.getUniqueId());
        if (rig != null) rig.remove();
    }

    boolean isBedrock(Player player) {
        return GeyserApi.api().isBedrockPlayer(player.getUniqueId());
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player) || args.length != 1) return false;
        if (!play(player, args[0])) {
            player.sendMessage("cant play that emote, try " + String.join(", ", animations.keySet()));
        }
        return true;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        rigs.values().forEach(rig -> rig.show(event.getPlayer()));
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (event.hasChangedPosition()) stop(event.getPlayer());
    }

    @EventHandler
    public void onTeleport(PlayerTeleportEvent event) {
        stop(event.getPlayer());
    }

    @EventHandler
    public void onSneak(PlayerToggleSneakEvent event) {
        if (event.isSneaking()) stop(event.getPlayer());
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        stop(event.getEntity());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        stop(event.getPlayer());
    }
}
