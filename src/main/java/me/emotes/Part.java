package me.emotes;

public enum Part {
    HEAD(0),
    RIGHT_ARM(1024),
    LEFT_ARM(2048),
    TORSO(3072),
    RIGHT_LEG(4096),
    LEFT_LEG(5120);

    final float offset;

    Part(float offset) {
        this.offset = offset;
    }

    String id() {
        return name().toLowerCase();
    }
}
