package com.rebelo.messgame.map;

/**
 * Procedurally generates a futuristic-dystopian city district with pockets of
 * Japanese / spiritual natural architecture connected by 4-tile-wide 2-lane roads:
 *   - Zen Garden (NW)
 *   - Buddhist Monastery (NE)
 *   - Police Station (SW)
 *   - Hospital (SE)
 *   - Prison (Far NE block)
 */
public class CityGenerator {

    private CityGenerator() {
    }

    public static void generate(MessMap map) {
        // -------------------------------------------------------------------
        // 1) Main 4-tile-wide 2-lane avenues + 2-tile-wide sidewalks
        // -------------------------------------------------------------------
        // Horizontal Avenue: y = 20..23 (4 tiles wide = two 2-tile car/truck lanes)
        for (int x = 4; x <= 70; x++) {
            for (int y = 20; y <= 23; y++) map.setGroundTileRaw(x, y, TileType.STREET);
            map.setGroundTileRaw(x, 18, TileType.SIDEWALK);
            map.setGroundTileRaw(x, 19, TileType.SIDEWALK);
            map.setGroundTileRaw(x, 24, TileType.SIDEWALK);
            map.setGroundTileRaw(x, 25, TileType.SIDEWALK);
        }

        // Vertical Avenue: x = 28..31 (4 tiles wide)
        for (int y = 2; y <= 48; y++) {
            for (int x = 28; x <= 31; x++) map.setGroundTileRaw(x, y, TileType.STREET);
            if (y < 20 || y > 23) {
                map.setGroundTileRaw(26, y, TileType.SIDEWALK);
                map.setGroundTileRaw(27, y, TileType.SIDEWALK);
                map.setGroundTileRaw(32, y, TileType.SIDEWALK);
                map.setGroundTileRaw(33, y, TileType.SIDEWALK);
            }
        }

        // East service avenue leading to the Prison: x = 50..53
        for (int y = 20; y <= 46; y++) {
            for (int x = 50; x <= 53; x++) map.setGroundTileRaw(x, y, TileType.STREET);
            if (y > 23) {
                map.setGroundTileRaw(49, y, TileType.SIDEWALK);
                map.setGroundTileRaw(54, y, TileType.SIDEWALK);
            }
        }

        // Warm amber street lights lining the main wide avenues
        for (int x = 10; x <= 64; x += 8) {
            if (x >= 26 && x <= 33) continue;
            if (x >= 49 && x <= 54) continue;
            map.placeLightInternal(TileType.STREET_LIGHT, x, 19, false);
            map.placeLightInternal(TileType.STREET_LIGHT, x, 24, false);
        }
        for (int y = 6; y <= 44; y += 8) {
            if (y >= 18 && y <= 25) continue;
            map.placeLightInternal(TileType.STREET_LIGHT, 27, y, false);
            map.placeLightInternal(TileType.STREET_LIGHT, 32, y, false);
        }

        // -------------------------------------------------------------------
        // 2) Zen Garden (NW quadrant: x=10..23, y=28..39)
        // -------------------------------------------------------------------
        fillRect(map, 10, 28, 23, 39, TileType.FLOOR_ZEN_SAND);
        // Tranquil koi pond pocket in the center
        fillRect(map, 14, 32, 18, 35, TileType.FLOOR_KOI_WATER);
        // Stepping-stone cobblestone path leading from sidewalk into the garden
        for (int y = 26; y <= 31; y++) {
            map.setGroundTileRaw(16, y, TileType.WALKWAY);
            map.setGroundTileRaw(17, y, TileType.WALKWAY);
        }
        for (int x = 12; x <= 21; x++) {
            map.setGroundTileRaw(x, 30, TileType.WALKWAY);
        }
        // Soft natural grass pockets inside corners
        fillRect(map, 10, 37, 12, 39, TileType.GRASS);
        fillRect(map, 21, 37, 23, 39, TileType.GRASS);
        // Low shoji-timber perimeter frame with open south gateway
        wrapRectWithEdgeWalls(map, 10, 28, 23, 39, TileType.WALL_SHOJI, 16, 28, 17, 28);
        // Soft cyan-teal lantern bollards around the koi pond
        map.placeLightInternal(TileType.WALKWAY_LIGHT, 13, 32, false);
        map.placeLightInternal(TileType.WALKWAY_LIGHT, 19, 32, false);
        map.placeLightInternal(TileType.WALKWAY_LIGHT, 13, 35, false);
        map.placeLightInternal(TileType.WALKWAY_LIGHT, 19, 35, false);
        // Garden occupants
        map.addProp("agent_monk", 15, 36, 180f);
        map.addProp("agent_civilian", 19, 30, 90f);

        // -------------------------------------------------------------------
        // 3) Buddhist Monastery (NE quadrant: x=36..47, y=28..40)
        // -------------------------------------------------------------------
        // Courtyard walkway approach
        fillRect(map, 36, 26, 47, 28, TileType.WALKWAY);
        // Quiet koi reflection pool in front of sanctuary
        fillRect(map, 37, 28, 39, 29, TileType.FLOOR_KOI_WATER);
        fillRect(map, 44, 28, 46, 29, TileType.FLOOR_KOI_WATER);
        // Main tatami sanctuary floor
        fillRect(map, 36, 30, 47, 40, TileType.FLOOR_MONASTERY);
        // Shoji-timber perimeter walls with wide south entrance
        wrapRectWithEdgeWalls(map, 36, 30, 47, 40, TileType.WALL_SHOJI, 41, 30, 42, 30);
        // Interior meditation shrine lights (warm amber + serene cyan accents)
        map.placeLightInternal(TileType.STREET_LIGHT, 41, 38, false);
        map.placeLightInternal(TileType.WALKWAY_LIGHT, 37, 31, false);
        map.placeLightInternal(TileType.WALKWAY_LIGHT, 46, 31, false);
        map.placeLightInternal(TileType.WALKWAY_LIGHT, 40, 27, false);
        map.placeLightInternal(TileType.WALKWAY_LIGHT, 43, 27, false);
        // Monks inside sanctuary
        map.addProp("agent_monk", 41, 36, 180f);
        map.addProp("agent_monk", 39, 34, 90f);
        map.addProp("agent_monk", 44, 34, 270f);
        map.addProp("agent_civilian", 42, 27, 0f);

        // -------------------------------------------------------------------
        // 4) Police Station (SW quadrant: x=10..23, y=5..15)
        // -------------------------------------------------------------------
        fillRect(map, 10, 5, 23, 15, TileType.FLOOR_POLICE);
        // Sidewalk apron connecting to avenue
        fillRect(map, 10, 16, 23, 17, TileType.SIDEWALK);
        // Concrete edge-aligned perimeter walls with wide north doorway
        wrapRectWithEdgeWalls(map, 10, 5, 23, 15, TileType.WALL_CONCRETE, 16, 15, 17, 15);
        // Interior briefing / holding room divider
        for (int x = 10; x <= 14; x++) map.setEdgeWallInternal(x, 10, TileType.WALL_CONCRETE, TileAutotiler.MASK_N);
        map.placeLightInternal(TileType.WALKWAY_LIGHT, 15, 14, false);
        map.placeLightInternal(TileType.WALKWAY_LIGHT, 18, 14, false);
        map.placeLightInternal(TileType.STREET_LIGHT, 16, 8, false);
        // Parked police vehicles on the wide avenue lanes outside
        map.addProp("veh_police", 15, 20.5f, 90f);
        map.addProp("veh_motorcycle", 21, 20.5f, 90f);
        map.addProp("veh_sedan", 12, 22.5f, 270f);
        // Officers
        map.addProp("agent_police", 16, 13, 0f);
        map.addProp("agent_police", 19, 17, 180f);
        map.addProp("agent_civilian", 12, 8, 90f);

        // -------------------------------------------------------------------
        // 5) Hospital (SE quadrant: x=36..50, y=5..15)
        // -------------------------------------------------------------------
        fillRect(map, 36, 5, 50, 15, TileType.FLOOR_HOSPITAL);
        fillRect(map, 36, 16, 50, 17, TileType.SIDEWALK);
        // Concrete perimeter walls with wide north ambulance bay doorway
        wrapRectWithEdgeWalls(map, 36, 5, 50, 15, TileType.WALL_CONCRETE, 42, 15, 44, 15);
        // Triage wing divider
        for (int y = 5; y <= 11; y++) map.setEdgeWallInternal(43, y, TileType.WALL_CONCRETE, TileAutotiler.MASK_E);
        map.placeLightInternal(TileType.WALKWAY_LIGHT, 41, 16, false);
        map.placeLightInternal(TileType.WALKWAY_LIGHT, 45, 16, false);
        map.placeLightInternal(TileType.STREET_LIGHT, 39, 10, false);
        map.placeLightInternal(TileType.STREET_LIGHT, 47, 10, false);
        // Parked ambulance + sedan in front of hospital
        map.addProp("veh_ambulance", 42, 20.5f, 90f);
        map.addProp("veh_sedan", 38, 22.5f, 270f);
        // Medical staff & patient/visitor
        map.addProp("agent_medic", 43, 13, 0f);
        map.addProp("agent_medic", 39, 8, 90f);
        map.addProp("agent_civilian", 46, 8, 270f);

        // -------------------------------------------------------------------
        // 6) Prison (Far NE block: x=56..69, y=28..43)
        // -------------------------------------------------------------------
        // Dirt security yard outside the cellblock
        fillRect(map, 56, 28, 69, 34, TileType.DIRT);
        // Cellblock dark concrete floor
        fillRect(map, 56, 35, 69, 43, TileType.FLOOR_PRISON);
        // Heavy concrete perimeter wall around the whole compound (west gate at y=31..32)
        wrapRectWithEdgeWalls(map, 56, 28, 69, 43, TileType.WALL_CONCRETE, 56, 31, 56, 32);
        // Interior steel prison bar cells along the north side!
        for (int x = 56; x <= 69; x++) {
            if (x == 62 || x == 63) continue; // central corridor gate
            map.setEdgeWallInternal(x, 38, TileType.WALL_PRISON, TileAutotiler.MASK_S);
        }
        for (int cx = 58; cx <= 66; cx += 4) {
            for (int y = 39; y <= 43; y++) {
                map.setEdgeWallInternal(cx, y, TileType.WALL_CONCRETE, TileAutotiler.MASK_E);
            }
        }
        // Bright security floodlights
        map.placeLightInternal(TileType.STREET_LIGHT, 57, 29, false);
        map.placeLightInternal(TileType.STREET_LIGHT, 68, 29, false);
        map.placeLightInternal(TileType.STREET_LIGHT, 62, 36, false);
        map.placeLightInternal(TileType.WALKWAY_LIGHT, 57, 42, false);
        map.placeLightInternal(TileType.WALKWAY_LIGHT, 67, 42, false);
        // Armored prison transport truck on the service avenue
        map.addProp("veh_truck", 51.5f, 31f, 0f);
        // Guards & inmates
        map.addProp("agent_guard", 58, 32, 270f);
        map.addProp("agent_guard", 63, 35, 0f);
        map.addProp("agent_inmate", 57, 41, 180f);
        map.addProp("agent_inmate", 61, 41, 180f);
        map.addProp("agent_inmate", 65, 41, 180f);
    }

    private static void fillRect(MessMap map, int x0, int y0, int x1, int y1, TileType type) {
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                map.setGroundTileRaw(x, y, type);
            }
        }
    }

    /**
     * Wraps a rectangular area with crisp edge-aligned perimeter walls, leaving an
     * optional doorway gap between (doorX0, doorY0) and (doorX1, doorY1).
     */
    public static void wrapRectWithEdgeWalls(MessMap map, int x0, int y0, int x1, int y1,
                                             TileType wallType, int doorX0, int doorY0, int doorX1, int doorY1) {
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                int mask = 0;
                if (y == y1) mask |= TileAutotiler.MASK_N;
                if (y == y0) mask |= TileAutotiler.MASK_S;
                if (x == x0) mask |= TileAutotiler.MASK_W;
                if (x == x1) mask |= TileAutotiler.MASK_E;

                // Carve doorway opening on matching border cells
                if (x >= doorX0 && x <= doorX1 && y >= doorY0 && y <= doorY1) {
                    if (y == y0) mask &= ~TileAutotiler.MASK_S;
                    if (y == y1) mask &= ~TileAutotiler.MASK_N;
                    if (x == x0) mask &= ~TileAutotiler.MASK_W;
                    if (x == x1) mask &= ~TileAutotiler.MASK_E;
                }

                if (mask != 0) {
                    map.setEdgeWallInternal(x, y, wallType, mask);
                }
            }
        }
    }
}
