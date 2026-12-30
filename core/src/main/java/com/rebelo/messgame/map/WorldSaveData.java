package com.rebelo.messgame.map;

import com.badlogic.gdx.utils.Array;

/**
 * Simple JSON-serializable save container for player-placed world tiles.
 * Saved on exit to {@code saves/world_map.json} and loaded on boot.
 */
public class WorldSaveData {
    public int version = 1;
    public Array<SavedTile> tiles = new Array<SavedTile>();

    public WorldSaveData() {
    }

    public static class SavedTile {
        public int x;
        public int y;
        public String type;

        public SavedTile() {
        }

        public SavedTile(int x, int y, String type) {
            this.x = x;
            this.y = y;
            this.type = type;
        }
    }
}
