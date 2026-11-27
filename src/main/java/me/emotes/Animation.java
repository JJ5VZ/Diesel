package me.emotes;

import org.bukkit.configuration.ConfigurationSection;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class Animation {
    final int length;
    private final Map<String, TreeMap<Integer, Vector3f>> tracks = new HashMap<>();

    Animation(ConfigurationSection section) {
        length = section.getInt("length", 40);
        ConfigurationSection frames = section.getConfigurationSection("frames");
        if (frames == null) return;

        for (String time : frames.getKeys(false)) {
            ConfigurationSection frame = frames.getConfigurationSection(time);
            if (frame == null) continue;

            for (String bone : frame.getKeys(false)) {
                tracks.computeIfAbsent(bone, k -> new TreeMap<>())
                        .put(Integer.parseInt(time), vector(frame.getList(bone)));
            }
        }
    }

    static Vector3f vector(List<?> list) {
        if (list == null || list.size() < 3) return new Vector3f();
        return new Vector3f(
                ((Number) list.get(0)).floatValue(),
                ((Number) list.get(1)).floatValue(),
                ((Number) list.get(2)).floatValue());
    }

    Vector3f sample(String bone, int tick) {
        TreeMap<Integer, Vector3f> track = tracks.get(bone);
        if (track == null) return new Vector3f();

        var before = track.floorEntry(tick);
        var after = track.ceilingEntry(tick);
        if (before == null) return new Vector3f(after.getValue());
        if (after == null || before.getKey().equals(after.getKey())) {
            return new Vector3f(before.getValue());
        }

        float t = (tick - before.getKey()) / (float) (after.getKey() - before.getKey());
        return new Vector3f(before.getValue()).lerp(after.getValue(), t);
    }
}
