package com.rebelo.messgame.map;

import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.maps.tiled.TiledMapTile;
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer;
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer.Cell;
import com.badlogic.gdx.maps.tiled.tiles.StaticTiledMapTile;
import com.badlogic.gdx.utils.ObjectMap;

/**
 * Minimal-tile 4-bit cardinal autotiling engine using rotatable base shapes.
 *
 * Instead of authoring 16 tiles per autotile family (or O(N^2) pairwise terrain transitions),
 * each family uses only 5 or 6 canonical shapes rotated via libGDX Cell rotation:
 *   - 0     : isolated (optional; empty for transparent terrain fringes)
 *   - 1     : N
 *   - 2_adj : N + E
 *   - 2_opp : N + S
 *   - 3     : N + E + S
 *   - 4     : N + E + S + W
 *
 * Bitmask values: N = 1, E = 2, S = 4, W = 8.
 */
public class TileAutotiler {
    public static final int MASK_N = 1;
    public static final int MASK_E = 2;
    public static final int MASK_S = 4;
    public static final int MASK_W = 8;

    private static final int SHAPE_0 = 0;
    private static final int SHAPE_1 = 1;
    private static final int SHAPE_2_ADJ = 2;
    private static final int SHAPE_2_OPP = 3;
    private static final int SHAPE_3 = 4;
    private static final int SHAPE_4 = 5;

    private final ObjectMap<TileType, StaticTiledMapTile[]> _baseGroundTiles = new ObjectMap<TileType, StaticTiledMapTile[]>();
    private final ObjectMap<TileType, StaticTiledMapTile[]> _edgeOverlayTiles = new ObjectMap<TileType, StaticTiledMapTile[]>();
    private final ObjectMap<TileType, StaticTiledMapTile[]> _wallTiles = new ObjectMap<TileType, StaticTiledMapTile[]>();
    private final StaticTiledMapTile[] _streetLaneTiles = new StaticTiledMapTile[6];

    public TileAutotiler(TextureAtlas atlas) {
        // Ground base tiles (plus optional variation tile)
        for (TileType type : TileType.values()) {
            if (!type.isGround()) continue;
            TextureRegion primary = atlas.findRegion(type.baseRegion);
            TextureRegion variant = atlas.findRegion(type.baseRegion + "_var");
            if (variant != null) {
                StaticTiledMapTile t0 = makeTile(primary, type.id, TiledMapTile.BlendMode.NONE);
                StaticTiledMapTile t1 = makeTile(variant, type.id, TiledMapTile.BlendMode.NONE);
                _baseGroundTiles.put(type, new StaticTiledMapTile[]{ t0, t1 });
            } else {
                StaticTiledMapTile t0 = makeTile(primary, type.id, TiledMapTile.BlendMode.NONE);
                _baseGroundTiles.put(type, new StaticTiledMapTile[]{ t0 });
            }

            if (type == TileType.STREET) {
                loadFamily(atlas, type.variantPrefixOrOffRegion, type.id, true, _streetLaneTiles);
            } else {
                StaticTiledMapTile[] edges = new StaticTiledMapTile[6];
                loadFamily(atlas, type.variantPrefixOrOffRegion, type.id, false, edges);
                _edgeOverlayTiles.put(type, edges);
            }
        }

        // Wall autotile families
        for (TileType type : TileType.values()) {
            if (!type.isWall()) continue;
            StaticTiledMapTile[] shapes = new StaticTiledMapTile[6];
            loadFamily(atlas, type.variantPrefixOrOffRegion, type.id, true, shapes);
            _wallTiles.put(type, shapes);
        }
    }

    private StaticTiledMapTile makeTile(TextureRegion region, int id, TiledMapTile.BlendMode blendMode) {
        StaticTiledMapTile tile = new StaticTiledMapTile(region);
        tile.setId(id);
        tile.setBlendMode(blendMode);
        return tile;
    }

    private void loadFamily(TextureAtlas atlas, String prefix, int id, boolean hasIsolated, StaticTiledMapTile[] out) {
        if (hasIsolated) {
            TextureRegion r0 = atlas.findRegion(prefix + "0");
            if (r0 != null) out[SHAPE_0] = makeTile(r0, id, TiledMapTile.BlendMode.ALPHA);
        }
        out[SHAPE_1] = makeTile(atlas.findRegion(prefix + "1"), id, TiledMapTile.BlendMode.ALPHA);
        out[SHAPE_2_ADJ] = makeTile(atlas.findRegion(prefix + "2_adj"), id, TiledMapTile.BlendMode.ALPHA);
        out[SHAPE_2_OPP] = makeTile(atlas.findRegion(prefix + "2_opp"), id, TiledMapTile.BlendMode.ALPHA);
        out[SHAPE_3] = makeTile(atlas.findRegion(prefix + "3"), id, TiledMapTile.BlendMode.ALPHA);
        out[SHAPE_4] = makeTile(atlas.findRegion(prefix + "4"), id, TiledMapTile.BlendMode.ALPHA);
    }

    public StaticTiledMapTile getGroundBaseTile(TileType type, int x, int y) {
        StaticTiledMapTile[] tiles = _baseGroundTiles.get(type);
        if (tiles == null || tiles.length == 0) return null;
        if (tiles.length == 1) return tiles[0];
        // Deterministic spatial hash so variations never flicker on reload
        int h = (x * 73856093) ^ (y * 19349663);
        return tiles[(h & 0x7fffffff) % tiles.length];
    }

    /**
     * Applies the correct rotatable shape from {@code family} onto {@code cell}
     * based on the 4-bit cardinal bitmask (N=1, E=2, S=4, W=8).
     *
     * Note: libGDX Cell.ROTATE_90 rotates 90 degrees COUNTER-CLOCKWISE.
     */
    public boolean applyMask(Cell cell, StaticTiledMapTile[] family, int mask) {
        int shape;
        int rotation;

        switch (mask & 0xF) {
            case 0:
                shape = SHAPE_0;
                rotation = Cell.ROTATE_0;
                break;

            // Single cardinal neighbor (base shape = N)
            case MASK_N:
                shape = SHAPE_1;
                rotation = Cell.ROTATE_0;
                break;
            case MASK_W:
                shape = SHAPE_1;
                rotation = Cell.ROTATE_90;
                break;
            case MASK_S:
                shape = SHAPE_1;
                rotation = Cell.ROTATE_180;
                break;
            case MASK_E:
                shape = SHAPE_1;
                rotation = Cell.ROTATE_270;
                break;

            // Adjacent corner (base shape = N + E)
            case MASK_N | MASK_E:
                shape = SHAPE_2_ADJ;
                rotation = Cell.ROTATE_0;
                break;
            case MASK_N | MASK_W:
                shape = SHAPE_2_ADJ;
                rotation = Cell.ROTATE_90;
                break;
            case MASK_S | MASK_W:
                shape = SHAPE_2_ADJ;
                rotation = Cell.ROTATE_180;
                break;
            case MASK_E | MASK_S:
                shape = SHAPE_2_ADJ;
                rotation = Cell.ROTATE_270;
                break;

            // Opposite straight line (base shape = N + S)
            case MASK_N | MASK_S:
                shape = SHAPE_2_OPP;
                rotation = Cell.ROTATE_0;
                break;
            case MASK_E | MASK_W:
                shape = SHAPE_2_OPP;
                rotation = Cell.ROTATE_90;
                break;

            // T-junction (base shape = N + E + S, missing W)
            case MASK_N | MASK_E | MASK_S:
                shape = SHAPE_3;
                rotation = Cell.ROTATE_0;
                break;
            case MASK_N | MASK_E | MASK_W:
                shape = SHAPE_3;
                rotation = Cell.ROTATE_90;
                break;
            case MASK_N | MASK_S | MASK_W:
                shape = SHAPE_3;
                rotation = Cell.ROTATE_180;
                break;
            case MASK_E | MASK_S | MASK_W:
                shape = SHAPE_3;
                rotation = Cell.ROTATE_270;
                break;

            // All 4 neighbors
            case MASK_N | MASK_E | MASK_S | MASK_W:
            default:
                shape = SHAPE_4;
                rotation = Cell.ROTATE_0;
                break;
        }

        StaticTiledMapTile tile = family[shape];
        if (tile == null) {
            return false;
        }
        cell.setTile(tile);
        cell.setRotation(rotation);
        return true;
    }

    public boolean applyWallMask(Cell cell, TileType wallType, int mask) {
        StaticTiledMapTile[] family = _wallTiles.get(wallType);
        if (family == null) return false;
        return applyMask(cell, family, mask);
    }

    public boolean applyStreetLaneMask(Cell cell, int mask) {
        return applyMask(cell, _streetLaneTiles, mask);
    }

    public boolean applyTerrainEdgeMask(Cell cell, TileType overlayType, int mask) {
        StaticTiledMapTile[] family = _edgeOverlayTiles.get(overlayType);
        if (family == null || mask == 0) return false;
        return applyMask(cell, family, mask);
    }

    public static int computeMask(TiledMapTileLayer layer, int x, int y, int matchId) {
        int mask = 0;
        if (getCellId(layer, x, y + 1) == matchId) mask |= MASK_N;
        if (getCellId(layer, x + 1, y) == matchId) mask |= MASK_E;
        if (getCellId(layer, x, y - 1) == matchId) mask |= MASK_S;
        if (getCellId(layer, x - 1, y) == matchId) mask |= MASK_W;
        return mask;
    }

    public static int getCellId(TiledMapTileLayer layer, int x, int y) {
        if (layer == null || x < 0 || y < 0 || x >= layer.getWidth() || y >= layer.getHeight()) {
            return -1;
        }
        Cell cell = layer.getCell(x, y);
        if (cell == null || cell.getTile() == null) {
            return -1;
        }
        return cell.getTile().getId();
    }
}
