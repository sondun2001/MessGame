package com.rebelo.messgame.map;

import com.badlogic.gdx.utils.Array;

/**
 * Simple JSON-serializable save container for player-placed world tiles.
 * Saved on exit to {@code saves/world_map.json} and loaded on boot.
 */
public class WorldSaveData {
    public static final int CURRENT_VERSION = 2;

    // Default to 0 so legacy files missing a "version" field don't masquerade as CURRENT_VERSION
    public int version = 0;
    public Array<SavedTile> tiles = new Array<SavedTile>();

    public WorldSaveData() {
    }

    public static class SavedTile {
        public int x;
        public int y;
        public String type;
        public int mask;

        public SavedTile() {
        }

        public SavedTile(int x, int y, String type) {
            this(x, y, type, 0);
        }

        public SavedTile(int x, int y, String type, int mask) {
            this.x = x;
            this.y = y;
            this.type = type;
            this.mask = mask;
        }
    }
}
