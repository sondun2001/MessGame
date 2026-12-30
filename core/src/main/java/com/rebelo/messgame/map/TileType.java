package com.rebelo.messgame.map;

/**
 * Defines all world tile types across ground terrains, autotiled walls, and lights.
 * Ground terrains are ordered by transition priority (higher priority terrains overlap
 * lower priority neighbors using transparent edge overlay tiles).
 */
public enum TileType {
    // Ground terrains (lowest -> highest overlap priority)
    STREET(10, Category.GROUND, 0, "street", "street_lane_"),
    DIRT(11, Category.GROUND, 1, "dirt", "dirt_edge_"),
    GRASS(12, Category.GROUND, 2, "grass", "grass_edge_"),
    WALKWAY(13, Category.GROUND, 3, "walkway", "walkway_edge_"),
    SIDEWALK(14, Category.GROUND, 4, "sidewalk", "sidewalk_edge_"),

    // Autotiled building walls (unfinished materials)
    WALL_WOOD(1, Category.WALL, 0, "wall_wood_0", "wall_wood_"),
    WALL_CONCRETE(3, Category.WALL, 0, "wall_concrete_0", "wall_concrete_"),

    // Lights
    STREET_LIGHT(2, Category.LIGHT, 0, "street_light_on", "street_light_off"),
    WALKWAY_LIGHT(4, Category.LIGHT, 0, "walkway_light_on", "walkway_light_off");

    public enum Category {
        GROUND,
        WALL,
        LIGHT
    }

    public final int id;
    public final Category category;
    public final int priority;
    public final String baseRegion;
    public final String variantPrefixOrOffRegion;

    TileType(int id, Category category, int priority, String baseRegion, String variantPrefixOrOffRegion) {
        this.id = id;
        this.category = category;
        this.priority = priority;
        this.baseRegion = baseRegion;
        this.variantPrefixOrOffRegion = variantPrefixOrOffRegion;
    }

    public boolean isGround() {
        return category == Category.GROUND;
    }

    public boolean isWall() {
        return category == Category.WALL;
    }

    public boolean isLight() {
        return category == Category.LIGHT;
    }

    public String getDisplayName() {
        switch (this) {
            case STREET: return "Street";
            case DIRT: return "Dirt";
            case GRASS: return "Grass";
            case WALKWAY: return "Walkway";
            case SIDEWALK: return "Sidewalk";
            case WALL_WOOD: return "Wood Wall (Unfinished)";
            case WALL_CONCRETE: return "Concrete Wall (Unfinished)";
            case STREET_LIGHT: return "Street Light";
            case WALKWAY_LIGHT: return "Walkway Light";
            default: return name();
        }
    }

    public static TileType fromId(int id) {
        for (TileType type : values()) {
            if (type.id == id) return type;
        }
        return null;
    }

    public static TileType fromName(String name) {
        if (name == null) return null;
        for (TileType type : values()) {
            if (type.name().equalsIgnoreCase(name)) return type;
        }
        return null;
    }

    /** Ground types that cast transparent edge overlays onto lower-priority neighbors. */
    public static final TileType[] OVERLAY_TERRAINS = {
        DIRT, GRASS, WALKWAY, SIDEWALK
    };
}
