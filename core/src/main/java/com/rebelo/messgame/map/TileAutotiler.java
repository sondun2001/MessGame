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
 * Supports:
 *   1. Layered transparent ground edge transitions (5 rotatable shapes per terrain)
 *   2. Wide 4-tile-wide 2-lane roads (outer curb edges, dashed amber center divider, crosswalks)
 *   3. Edge-aligned perimeter walls (N/E/S/W wall bands sit cleanly on tile borders!)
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
    private final ObjectMap<TileType, StaticTiledMapTile[]> _wallEdgeTiles = new ObjectMap<TileType, StaticTiledMapTile[]>();

    private final StaticTiledMapTile[] _streetLaneTiles = new StaticTiledMapTile[6];
    private final StaticTiledMapTile _roadOuterEdgeTile;
    private final StaticTiledMapTile _roadCenterLineTile;
    private final StaticTiledMapTile _roadCrosswalkTile;
    private final StaticTiledMapTile _roadStopBarTile;

    public TileAutotiler(TextureAtlas atlas) {
        // Ground & floor base tiles
        for (TileType type : TileType.values()) {
            if (!type.isGround()) continue;
            TextureRegion primary = atlas.findRegion(type.baseRegion);
            TextureRegion variant = atlas.findRegion(type.baseRegion + "_var");
            if (variant != null) {
                _baseGroundTiles.put(type, new StaticTiledMapTile[]{
                    makeTile(primary, type.id, TiledMapTile.BlendMode.NONE),
                    makeTile(variant, type.id, TiledMapTile.BlendMode.NONE)
                });
            } else {
                _baseGroundTiles.put(type, new StaticTiledMapTile[]{
                    makeTile(primary, type.id, TiledMapTile.BlendMode.NONE)
                });
            }

            if (type == TileType.STREET) {
                loadFamily(atlas, type.variantPrefixOrOffRegion, type.id, true, _streetLaneTiles);
            } else if (type.variantPrefixOrOffRegion != null && type.category == TileType.Category.GROUND) {
                StaticTiledMapTile[] edges = new StaticTiledMapTile[6];
                loadFamily(atlas, type.variantPrefixOrOffRegion, type.id, false, edges);
                _edgeOverlayTiles.put(type, edges);
            }
        }

        // Wide multi-lane road overlay tiles
        _roadOuterEdgeTile = makeTile(atlas.findRegion("road_outer_edge"), TileType.STREET.id, TiledMapTile.BlendMode.ALPHA);
        _roadCenterLineTile = makeTile(atlas.findRegion("road_center_line"), TileType.STREET.id, TiledMapTile.BlendMode.ALPHA);
        _roadCrosswalkTile = makeTile(atlas.findRegion("road_crosswalk"), TileType.STREET.id, TiledMapTile.BlendMode.ALPHA);
        _roadStopBarTile = makeTile(atlas.findRegion("road_stop_bar"), TileType.STREET.id, TiledMapTile.BlendMode.ALPHA);

        // Edge-aligned perimeter wall families
        for (TileType type : TileType.values()) {
            if (!type.isWall()) continue;
            StaticTiledMapTile[] shapes = new StaticTiledMapTile[6];
            loadFamily(atlas, type.variantPrefixOrOffRegion, type.id, false, shapes);
            _wallEdgeTiles.put(type, shapes);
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
        int h = (x * 73856093) ^ (y * 19349663);
        return tiles[(h & 0x7fffffff) % tiles.length];
    }

    /**
     * Maps a 4-bit cardinal mask (N=1, E=2, S=4, W=8) to one of the 5/6 rotatable shapes.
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
            case MASK_N:
                shape = SHAPE_1; rotation = Cell.ROTATE_0; break;
            case MASK_W:
                shape = SHAPE_1; rotation = Cell.ROTATE_90; break;
            case MASK_S:
                shape = SHAPE_1; rotation = Cell.ROTATE_180; break;
            case MASK_E:
                shape = SHAPE_1; rotation = Cell.ROTATE_270; break;
            case MASK_N | MASK_E:
                shape = SHAPE_2_ADJ; rotation = Cell.ROTATE_0; break;
            case MASK_N | MASK_W:
                shape = SHAPE_2_ADJ; rotation = Cell.ROTATE_90; break;
            case MASK_S | MASK_W:
                shape = SHAPE_2_ADJ; rotation = Cell.ROTATE_180; break;
            case MASK_E | MASK_S:
                shape = SHAPE_2_ADJ; rotation = Cell.ROTATE_270; break;
            case MASK_N | MASK_S:
                shape = SHAPE_2_OPP; rotation = Cell.ROTATE_0; break;
            case MASK_E | MASK_W:
                shape = SHAPE_2_OPP; rotation = Cell.ROTATE_90; break;
            case MASK_N | MASK_E | MASK_S:
                shape = SHAPE_3; rotation = Cell.ROTATE_0; break;
            case MASK_N | MASK_E | MASK_W:
                shape = SHAPE_3; rotation = Cell.ROTATE_90; break;
            case MASK_N | MASK_S | MASK_W:
                shape = SHAPE_3; rotation = Cell.ROTATE_180; break;
            case MASK_E | MASK_S | MASK_W:
                shape = SHAPE_3; rotation = Cell.ROTATE_270; break;
            case MASK_N | MASK_E | MASK_S | MASK_W:
            default:
                shape = SHAPE_4; rotation = Cell.ROTATE_0; break;
        }

        StaticTiledMapTile tile = family[shape];
        if (tile == null) return false;
        cell.setTile(tile);
        cell.setRotation(rotation);
        return true;
    }

    public boolean applyWallEdgeMask(Cell cell, TileType wallType, int edgeMask) {
        StaticTiledMapTile[] family = _wallEdgeTiles.get(wallType);
        if (family == null || (edgeMask & 0xF) == 0) return false;
        return applyMask(cell, family, edgeMask);
    }

    public boolean applyStreetLaneMask(Cell cell, int mask) {
        return applyMask(cell, _streetLaneTiles, mask);
    }

    public boolean applyTerrainEdgeMask(Cell cell, TileType overlayType, int mask) {
        StaticTiledMapTile[] family = _edgeOverlayTiles.get(overlayType);
        if (family == null || mask == 0) return false;
        return applyMask(cell, family, mask);
    }

    /**
     * Autotiles a STREET cell supporting both 1-tile alleys AND 4-tile-wide 2-lane roads!
     * For wide roads (where a cell belongs to a 2+ tile thick span):
     *   - Outer border edges get crisp white/cyan curb shoulder lines
     *   - The middle seam between the 2 lanes (2 tiles from each outer curb) gets the dashed amber centerline!
     *   - Intersections stay clean open asphalt with subtle crosswalk accents.
     */
    public void applyWideRoadMarkings(TiledMapTileLayer ground, TiledMapTileLayer laneLayer, TiledMapTileLayer edgeLayer, int x, int y) {
        int id = TileType.STREET.id;
        boolean n = isType(ground, x, y + 1, id);
        boolean s = isType(ground, x, y - 1, id);
        boolean e = isType(ground, x + 1, y, id);
        boolean w = isType(ground, x - 1, y, id);

        // Compute horizontal & vertical road span thickness at (x, y)
        int leftSpan = countRun(ground, x, y, -1, 0, id, 6);
        int rightSpan = countRun(ground, x, y, 1, 0, id, 6);
        int downSpan = countRun(ground, x, y, 0, -1, id, 6);
        int upSpan = countRun(ground, x, y, 0, 1, id, 6);

        int hWidth = leftSpan + 1 + rightSpan;
        int vWidth = downSpan + 1 + upSpan;

        boolean isWideNS = hWidth >= 3 && hWidth <= 5 && vWidth > 5;
        boolean isWideEW = vWidth >= 3 && vWidth <= 5 && hWidth > 5;
        boolean isIntersection = hWidth > 5 && vWidth > 5;

        // 1) Outer edge shoulder line (on edgeLayer)
        if (!isIntersection) {
            if (!w && isWideNS) {
                setTile(edgeLayer, x, y, _roadOuterEdgeTile, Cell.ROTATE_0);
            } else if (!e && isWideNS) {
                setTile(edgeLayer, x, y, _roadOuterEdgeTile, Cell.ROTATE_180);
            } else if (!n && isWideEW) {
                setTile(edgeLayer, x, y, _roadOuterEdgeTile, Cell.ROTATE_270);
            } else if (!s && isWideEW) {
                setTile(edgeLayer, x, y, _roadOuterEdgeTile, Cell.ROTATE_90);
            } else {
                edgeLayer.setCell(x, y, null);
            }
        } else {
            edgeLayer.setCell(x, y, null);
        }

        // 2) Dashed amber center lane divider (on laneLayer)
        if (isWideNS && leftSpan == (hWidth / 2) - 1) {
            // Left-of-center tile draws dashed amber line on its EAST edge
            setTile(laneLayer, x, y, _roadCenterLineTile, Cell.ROTATE_0);
        } else if (isWideEW && downSpan == (vWidth / 2) - 1) {
            // Bottom-of-center tile draws dashed amber line on its NORTH edge
            setTile(laneLayer, x, y, _roadCenterLineTile, Cell.ROTATE_90);
        } else if (isIntersection) {
            // Draw crisp crosswalk bars right where wide roads enter the intersection box
            if (isType(ground, x, y + 1, id) && !isWideOpen(ground, x, y + 1, id)) {
                setTile(laneLayer, x, y, _roadCrosswalkTile, Cell.ROTATE_0);
            } else if (isType(ground, x, y - 1, id) && !isWideOpen(ground, x, y - 1, id)) {
                setTile(laneLayer, x, y, _roadCrosswalkTile, Cell.ROTATE_0);
            } else if (isType(ground, x + 1, y, id) && !isWideOpen(ground, x + 1, y, id)) {
                setTile(laneLayer, x, y, _roadCrosswalkTile, Cell.ROTATE_90);
            } else if (isType(ground, x - 1, y, id) && !isWideOpen(ground, x - 1, y, id)) {
                setTile(laneLayer, x, y, _roadCrosswalkTile, Cell.ROTATE_90);
            } else {
                laneLayer.setCell(x, y, null);
            }
        } else if (hWidth <= 2 && vWidth <= 2) {
            // Narrow 1-tile alley fallback
            int mask = computeMask(ground, x, y, id);
            Cell laneCell = getOrCreateCell(laneLayer, x, y);
            applyStreetLaneMask(laneCell, mask);
        } else {
            laneLayer.setCell(x, y, null);
        }
    }

    private boolean isWideOpen(TiledMapTileLayer ground, int x, int y, int id) {
        int h = countRun(ground, x, y, -1, 0, id, 6) + 1 + countRun(ground, x, y, 1, 0, id, 6);
        int v = countRun(ground, x, y, 0, -1, id, 6) + 1 + countRun(ground, x, y, 0, 1, id, 6);
        return h > 5 && v > 5;
    }

    private int countRun(TiledMapTileLayer layer, int x, int y, int dx, int dy, int matchId, int maxSteps) {
        int count = 0;
        for (int i = 1; i <= maxSteps; i++) {
            if (isType(layer, x + dx * i, y + dy * i, matchId)) {
                count++;
            } else {
                break;
            }
        }
        return count;
    }

    private boolean isType(TiledMapTileLayer layer, int x, int y, int matchId) {
        return getCellId(layer, x, y) == matchId;
    }

    private Cell getOrCreateCell(TiledMapTileLayer layer, int x, int y) {
        Cell cell = layer.getCell(x, y);
        if (cell == null) {
            cell = new Cell();
            layer.setCell(x, y, cell);
        }
        return cell;
    }

    private void setTile(TiledMapTileLayer layer, int x, int y, StaticTiledMapTile tile, int rotation) {
        Cell cell = getOrCreateCell(layer, x, y);
        cell.setTile(tile);
        cell.setRotation(rotation);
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
