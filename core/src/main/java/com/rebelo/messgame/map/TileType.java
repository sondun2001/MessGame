package com.rebelo.messgame.map;

/**
 * Defines all world tile types across ground terrains, interior floors,
 * edge-aligned autotiled walls, and lights.
 */
public enum TileType {
    // Ground terrains (lowest -> highest overlap priority)
    STREET(10, Category.GROUND, 0, "street", "street_lane_"),
    DIRT(11, Category.GROUND, 1, "dirt", "dirt_edge_"),
    GRASS(12, Category.GROUND, 2, "grass", "grass_edge_"),
    WALKWAY(13, Category.GROUND, 3, "walkway", "walkway_edge_"),
    SIDEWALK(14, Category.GROUND, 4, "sidewalk", "sidewalk_edge_"),

    // Property / interior floors (auto-frame with edge walls when placed)
    FLOOR_ZEN_SAND(15, Category.FLOOR, 3, "floor_zen_sand", null),
    FLOOR_KOI_WATER(16, Category.FLOOR, 3, "floor_koi_water", null),
    FLOOR_POLICE(17, Category.FLOOR, 4, "floor_police", null),
    FLOOR_HOSPITAL(18, Category.FLOOR, 4, "floor_hospital", null),
    FLOOR_MONASTERY(19, Category.FLOOR, 4, "floor_monastery", null),
    FLOOR_PRISON(20, Category.FLOOR, 4, "floor_prison", null),

    // Edge-aligned autotiled perimeter walls (sit on outer 6px edge of the tile!)
    WALL_WOOD(1, Category.WALL, 0, "wall_wood_edge_1", "wall_wood_edge_"),
    WALL_CONCRETE(3, Category.WALL, 0, "wall_concrete_edge_1", "wall_concrete_edge_"),
    WALL_PRISON(5, Category.WALL, 0, "wall_prison_edge_1", "wall_prison_edge_"),
    WALL_SHOJI(6, Category.WALL, 0, "wall_shoji_edge_1", "wall_shoji_edge_"),

    // Lights
    STREET_LIGHT(2, Category.LIGHT, 0, "street_light_on", "street_light_off"),
    WALKWAY_LIGHT(4, Category.LIGHT, 0, "walkway_light_on", "walkway_light_off");

    public enum Category {
        GROUND,
        FLOOR,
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
        return category == Category.GROUND || category == Category.FLOOR;
    }

    public boolean isFloor() {
        return category == Category.FLOOR;
    }

    public boolean isWall() {
        return category == Category.WALL;
    }

    public boolean isLight() {
        return category == Category.LIGHT;
    }

    public String getDisplayName() {
        switch (this) {
            case STREET: return "Street (2-Lane Wide)";
            case DIRT: return "Dirt";
            case GRASS: return "Grass";
            case WALKWAY: return "Walkway";
            case SIDEWALK: return "Sidewalk";
            case FLOOR_ZEN_SAND: return "Zen Sand Floor";
            case FLOOR_KOI_WATER: return "Koi Pond Water";
            case FLOOR_POLICE: return "Police Floor";
            case FLOOR_HOSPITAL: return "Hospital Floor";
            case FLOOR_MONASTERY: return "Monastery Tatami";
            case FLOOR_PRISON: return "Prison Concrete Floor";
            case WALL_WOOD: return "Wood Edge Wall";
            case WALL_CONCRETE: return "Concrete Edge Wall";
            case WALL_PRISON: return "Prison Bar Wall";
            case WALL_SHOJI: return "Shoji Timber Wall";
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
