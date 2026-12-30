package com.rebelo.messgame.map;

import box2dLight.RayHandler;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.Sprite;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.maps.MapLayers;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer;
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer.Cell;
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer;
import com.badlogic.gdx.maps.tiled.tiles.StaticTiledMapTile;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.BoundingBox;
import com.badlogic.gdx.physics.box2d.*;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.ObjectMap;
import com.badlogic.gdx.utils.ObjectSet;
import com.badlogic.gdx.utils.TimeUtils;
import com.rebelo.messgame.MessGame;
import com.rebelo.messgame.ai.steering.Box2dSteeringEntity;
import com.rebelo.messgame.controllers.AIAgentController;
import com.rebelo.messgame.controllers.ButtonDownEvent;
import com.rebelo.messgame.controllers.GamepadAgentController;
import com.rebelo.messgame.controllers.IGamePadConsumer;
import com.rebelo.messgame.controllers.KeyboardAgentController;
import com.rebelo.messgame.entities.*;
import com.rebelo.messgame.models.Agent;
import com.rebelo.messgame.services.*;
import com.rebelo.messgame.utils.OrthoCamController;
import org.newdawn.slick.util.pathfinding.AStarPathFinder;
import org.newdawn.slick.util.pathfinding.PathFindingContext;
import org.newdawn.slick.util.pathfinding.TileBasedMap;

import java.util.Iterator;

/**
 * Created by sondun2001 on 12/15/13.
 */
// TODO: Pass in data from the server to generate original map
public class MessMap extends InputAdapter implements TileBasedMap, IGamePadConsumer
{
    public static final int LAYER_GROUND = 0;
    public static final int LAYER_BUILDING = 1;
    public static final int LAYER_TALL = 2;

    private static final String SAVE_FILE_PATH = "saves/world_map.json";

    private static final int MAX_LOCAL_SLOTS = 3;

    private static final float MIN_LIGHT = 0.2f;
    private static final float MAX_LIGHT = 0.5f;
    private static final float LIGHT_DELTA = 0.1f;

    private static final float PHYSICS_STEP = 1/60f;
    public static final int VELOCITYITERATIONS = 6;
    public static final int POSITIONITERATIONS = 3;

    // TODO: Make this configurable from the server
    private static final float DAY_NIGHT_LENGTH = 50f;

    private TiledMap _map;
    private OrthographicCamera _camera;
    private OrthogonalTiledMapRenderer _renderer;
    private OrthoCamController _cameraController;
    private Batch _tileMapSpriteBatch;
    private Vector3 _worldCoordinates;
    private InputMultiplexer _multiplexer;
    private AStarPathFinder _aStarPathFinder;

    // Build Mode Variables
    private TileType _selectedBuildType = null;

    // Lights
    private float _currentAmbientLight = 0.25f;
    private float _currentElapsedTOD;
    private boolean _gettingDark;

    // Layers
    private TiledMapTileLayer _groundLayer;
    private TiledMapTileLayer _streetLaneLayer;
    private ObjectMap<TileType, TiledMapTileLayer> _transitionLayers = new ObjectMap<TileType, TiledMapTileLayer>();
    private TiledMapTileLayer _buildingLayer;
    private TiledMapTileLayer _objectLayer;

    // Autotiler
    private TileAutotiler _autotiler;

    // Sparse tracking of modified/placed tiles for fast save & validation
    private ObjectMap<Long, TileType> _placedGround = new ObjectMap<Long, TileType>();
    private ObjectMap<Long, TileType> _placedObjects = new ObjectMap<Long, TileType>();

    public TextureAtlas getAtlas() {
        return _atlas;
    }

    // Sprites
    private TextureAtlas _atlas;
    private Sprite _agentPlaceholderSprite;
    private Sprite _streetLightOn;
    private Sprite _streetLightOff;
    private Sprite _walkwayLightOn;
    private Sprite _walkwayLightOff;

    private ObjectMap<Cell, GameObject> _gameObjectByCell = new ObjectMap<TiledMapTileLayer.Cell, GameObject>();
    private ObjectSet<GameObject> _activeCells = new ObjectSet<GameObject>();
    private Array<GameObject> _gameObjects = new Array<GameObject>();
    public Array<HumanAgent> getAgents() {
        return _agents;
    }

    private Array<HumanAgent> _agents = new Array<HumanAgent>(true, MAX_LOCAL_SLOTS, HumanAgent.class);

    public int width;
    public int height;
    public int tileWidth;
    public int tileHeight;
    public MapLayers layers;

    public static RayHandler rayHandler;
    public static World world;

    public MessMap(OrthographicCamera camera, World world)
    {
        this.world = world;

        world.setContactListener(new ContactListener() {
            @Override
            public void beginContact(Contact contact) {
                Fixture fixtureA = contact.getFixtureA();
                Fixture fixtureB = contact.getFixtureB();

                if (!fixtureA.isSensor() && !fixtureB.isSensor()) {
                    Gdx.app.log("beginContact", "between " + fixtureA.toString() + " and " + fixtureB.toString());
                }
            }

            @Override
            public void endContact(Contact contact) {
            }

            @Override
            public void preSolve(Contact contact, Manifold oldManifold) {
            }

            @Override
            public void postSolve(Contact contact, ContactImpulse impulse) {
            }
        });

        ControllerManager.getInstance().registerSubscriber(this);

        // Load atlas & build autotiler
        _atlas = new TextureAtlas("data/MessAssets.pack");
        _autotiler = new TileAutotiler(_atlas);

        _agentPlaceholderSprite = _atlas.createSprite("support");
        _streetLightOn = _atlas.createSprite("street_light_on");
        _streetLightOff = _atlas.createSprite("street_light_off");
        _walkwayLightOn = _atlas.createSprite("walkway_light_on");
        _walkwayLightOff = _atlas.createSprite("walkway_light_off");

        _map = new TiledMap();
        layers = _map.getLayers();

        _gameObjects.ordered = false;

        // Default map properties
        width = 512;
        height = 512;
        tileWidth = 32;
        tileHeight = 32;

        // Camera Setup
        _camera = camera;
        _cameraController = new OrthoCamController(this, camera);

        // For input
        _worldCoordinates = new Vector3();

        // Our pathfinder
        _aStarPathFinder = new AStarPathFinder(this, 32, false);

        _renderer = new OrthogonalTiledMapRenderer(_map);
        _tileMapSpriteBatch = _renderer.getBatch();

        // Input processing
        _multiplexer = new InputMultiplexer();
        _multiplexer.addProcessor(this);
        _multiplexer.addProcessor(_cameraController);
        Gdx.input.setInputProcessor(_multiplexer);

        // PC Settings
        RayHandler.useDiffuseLight(true);
        rayHandler = new RayHandler(this.world);
        rayHandler.setCombinedMatrix(_camera);
        rayHandler.setShadows(true);
        rayHandler.setBlur(true);
        rayHandler.setCulling(true);
        _setAmbientLight(_currentAmbientLight);

        // Layer 0: Base opaque ground layer (default filled with Grass)
        _groundLayer = new TiledMapTileLayer(width, height, tileWidth, tileHeight);
        for (int x = 0; x < width; x++)
        {
            for (int y = 0; y < height; y++)
            {
                Cell cell = new Cell();
                cell.setTile(_autotiler.getGroundBaseTile(TileType.GRASS, x, y));
                _groundLayer.setCell(x, y, cell);
            }
        }
        layers.add(_groundLayer);

        // Layer 1: Transparent street lane markings & crosswalks
        _streetLaneLayer = new TiledMapTileLayer(width, height, tileWidth, tileHeight);
        layers.add(_streetLaneLayer);

        // Layers 2..5: Sparse transparent terrain edge transition layers (priority ordered)
        for (TileType overlayType : TileType.OVERLAY_TERRAINS) {
            TiledMapTileLayer tLayer = new TiledMapTileLayer(width, height, tileWidth, tileHeight);
            _transitionLayers.put(overlayType, tLayer);
            layers.add(tLayer);
        }

        // Buildings & lights (autotiled walls + dynamic light fixtures)
        _buildingLayer = new TiledMapTileLayer(width, height, tileWidth, tileHeight);
        layers.add(_buildingLayer);

        // Tall objects that display over buildings
        _objectLayer = new TiledMapTileLayer(width, height, tileWidth, tileHeight);
        layers.add(_objectLayer);

        // Load saved world tiles or seed an atmospheric starter block
        if (!loadWorld()) {
            seedStarterBlock();
        }
        validateAutotiling();

        HumanAgent agent = HumanAgentFactory.getInstance().createAgent(_agentPlaceholderSprite, new Agent(), this, 240, 240);
        agent.setController(new AIAgentController(agent));
        _agents.add(agent);

        agent = HumanAgentFactory.getInstance().createAgent(_agentPlaceholderSprite, new Agent(), this, 280, 260);
        agent.setController(new GamepadAgentController(agent));
        _agents.add(agent);

        agent = HumanAgentFactory.getInstance().createAgent(_agentPlaceholderSprite, new Agent(), this, 320, 240);
        agent.setController(new KeyboardAgentController(agent, _camera));
        _agents.add(agent);

        setCameraTarget(agent);

        EventBus.getInstance().register(this);
    }

    public String getBuildModeName() {
        return (_selectedBuildType == null) ? "Play" : _selectedBuildType.getDisplayName();
    }

    private long tileKey(int x, int y) {
        return (((long) x) << 32) | (y & 0xffffffffL);
    }

    private boolean inBounds(int x, int y) {
        return x >= 0 && y >= 0 && x < width && y < height;
    }

    /**
     * Seeds a compact starter urban alley block near spawn so all tile types,
     * transparent layered transitions, autotiled walls, lane markings, and
     * neon lighting are immediately visible on first boot.
     */
    private void seedStarterBlock() {
        // Horizontal wet street with a north-south intersection
        for (int x = 2; x <= 20; x++) {
            setGroundTileInternal(x, 10, TileType.STREET);
            setGroundTileInternal(x, 11, TileType.SIDEWALK);
            setGroundTileInternal(x, 9, TileType.SIDEWALK);
        }
        for (int y = 4; y <= 18; y++) {
            setGroundTileInternal(11, y, TileType.STREET);
            if (y != 10) {
                setGroundTileInternal(10, y, TileType.SIDEWALK);
                setGroundTileInternal(12, y, TileType.SIDEWALK);
            }
        }

        // Cobblestone alley walkway branching east from sidewalk
        for (int x = 13; x <= 18; x++) {
            setGroundTileInternal(x, 12, TileType.WALKWAY);
            setGroundTileInternal(x, 13, TileType.WALKWAY);
        }

        // Dirt construction lot around the unfinished walls
        for (int x = 4; x <= 8; x++) {
            for (int y = 12; y <= 16; y++) {
                setGroundTileInternal(x, y, TileType.DIRT);
            }
        }

        // Unfinished wood wall frame (L + corner)
        for (int x = 4; x <= 7; x++) _createBuildingComponent(TileType.WALL_WOOD, x, 15, false);
        _createBuildingComponent(TileType.WALL_WOOD, 4, 14, false);
        _createBuildingComponent(TileType.WALL_WOOD, 4, 13, false);
        _createBuildingComponent(TileType.WALL_WOOD, 7, 14, false);

        // Unfinished concrete wall structure
        for (int x = 14; x <= 18; x++) _createBuildingComponent(TileType.WALL_CONCRETE, x, 15, false);
        _createBuildingComponent(TileType.WALL_CONCRETE, 14, 14, false);
        _createBuildingComponent(TileType.WALL_CONCRETE, 18, 14, false);

        // Warm amber street lights along the street
        _createLight(TileType.STREET_LIGHT, 8, 11, false);
        _createLight(TileType.STREET_LIGHT, 12, 9, false);
        _createLight(TileType.STREET_LIGHT, 10, 15, false);

        // Cyan neon walkway bollard lights along the cobblestone alley
        _createLight(TileType.WALKWAY_LIGHT, 14, 12, false);
        _createLight(TileType.WALKWAY_LIGHT, 17, 13, false);
    }

    public void setCameraTarget(Box2dSteeringEntity target) {
        _cameraController.setTarget(target);
    }

    public Box2dSteeringEntity getCameraTarget() {
        return _cameraController.getTarget();
    }

    public void buttonDown(ButtonDownEvent event) {
        HumanAgent[] agents = getAgents().items;
        for (int i = 0; i < agents.length; i++) {
            HumanAgent agent = agents[i];
            if (agent.getController() instanceof AIAgentController) {
                GamepadAgentController gamepadAgentController = new GamepadAgentController(agent);
                gamepadAgentController.setGamepad(event.controller);
                agent.setController(gamepadAgentController);
                Gdx.app.log("GamepadAgentController", "Assigning controller to agent: " + event.controller.getName());
                break;
            }
        }
    }

    public void dispose()
    {
        saveWorld();

        _multiplexer.clear();
        Gdx.input.setInputProcessor(null);

        if (_activeCells != null) {
            _activeCells.clear();
            _activeCells = null;
        }

        Iterator itr = _gameObjects.iterator();
        while(itr.hasNext())
        {
            GameObject obj = (GameObject) itr.next();
            obj.dispose();
        }
        _gameObjects.clear();

        if (_gameObjectByCell != null) {
            _gameObjectByCell.clear();
            _gameObjectByCell = null;
        }

        // Dispose RayHandler AFTER GameLight objects so lights aren't double-disposed
        if (rayHandler != null) {
            rayHandler.dispose();
            rayHandler = null;
        }

        _aStarPathFinder = null;

        if (_atlas != null) {
            _atlas.dispose();
            _atlas = null;
        }
    }

    // -----------------------------------------------------------------------
    // Save / Load World Tiles
    // -----------------------------------------------------------------------
    public void saveWorld() {
        try {
            WorldSaveData data = new WorldSaveData();
            for (ObjectMap.Entry<Long, TileType> entry : _placedGround.entries()) {
                int x = (int) (entry.key >> 32);
                int y = (int) (entry.key & 0xffffffffL);
                data.tiles.add(new WorldSaveData.SavedTile(x, y, entry.value.name()));
            }
            for (ObjectMap.Entry<Long, TileType> entry : _placedObjects.entries()) {
                int x = (int) (entry.key >> 32);
                int y = (int) (entry.key & 0xffffffffL);
                data.tiles.add(new WorldSaveData.SavedTile(x, y, entry.value.name()));
            }

            FileHandle file = Gdx.files.local(SAVE_FILE_PATH);
            file.parent().mkdirs();
            Json json = new Json();
            file.writeString(json.prettyPrint(data), false);
            Gdx.app.log("MessMap", "Saved " + data.tiles.size + " tiles to " + file.path());
        } catch (Exception e) {
            Gdx.app.error("MessMap", "Failed to save world tiles", e);
        }
    }

    public boolean loadWorld() {
        try {
            FileHandle file = Gdx.files.local(SAVE_FILE_PATH);
            if (!file.exists()) {
                return false;
            }
            Json json = new Json();
            WorldSaveData data = json.fromJson(WorldSaveData.class, file);
            if (data == null || data.tiles == null || data.tiles.size == 0) {
                return false;
            }

            int loaded = 0;
            for (WorldSaveData.SavedTile saved : data.tiles) {
                TileType type = TileType.fromName(saved.type);
                if (type == null || !inBounds(saved.x, saved.y)) continue;

                if (type.isGround()) {
                    setGroundTileInternal(saved.x, saved.y, type);
                    loaded++;
                } else if (type.isWall()) {
                    if (_createBuildingComponent(type, saved.x, saved.y, false)) loaded++;
                } else if (type.isLight()) {
                    if (_createLight(type, saved.x, saved.y, false)) loaded++;
                }
            }
            Gdx.app.log("MessMap", "Loaded " + loaded + " tiles from " + file.path());
            return loaded > 0;
        } catch (Exception e) {
            Gdx.app.error("MessMap", "Failed to load world tiles", e);
            return false;
        }
    }

    double currentTime;
    double accumulator;

    void updatePhysics(float step) {
        ProjectileFactory.getInstance().update(step);
    }

    void interpolateObjects(float alpha) {
    }

    void drawObjects() {
        _tileMapSpriteBatch.begin();

        // Draw projectiles below agents and above the ground
        ProjectileFactory.getInstance().draw(_tileMapSpriteBatch);

        Iterator itr = _agents.iterator();
        while(itr.hasNext())
        {
            HumanAgent agent = (HumanAgent) itr.next();
            agent.draw(_tileMapSpriteBatch);
        }

        _tileMapSpriteBatch.end();
    }

    public void renderMap() {
        _cameraController.update();
        _renderer.setView(_camera);
        _renderer.render();
    }

    public void updateAndRender(OrthographicCamera camera, Matrix4 cameraMatrix)
    {
        double newTime = TimeUtils.millis() / 1000.0;
        double frameTime = Math.min(newTime - currentTime, 0.25);

        accumulator += frameTime;
        currentTime = newTime;

        while (accumulator >= PHYSICS_STEP)
        {
            updatePhysics(PHYSICS_STEP);
            this.world.step(PHYSICS_STEP, VELOCITYITERATIONS, POSITIONITERATIONS);
            accumulator -= PHYSICS_STEP;
        }

        for (GameObject obj : _gameObjects) {
            BoundingBox box = obj.boundingBox;
            if (box != null) {
               boolean inFrustum = this._camera.frustum.boundsInFrustum(box);
               if (inFrustum && !_activeCells.contains(obj)) {
                   obj.setActive(true);
                   _activeCells.add(obj);
               } else if (!inFrustum && _activeCells.contains(obj)) {
                   obj.setActive(false);
                   _activeCells.remove(obj);
               }
            }

            if (obj.type == GameObject.TYPE_LIGHT_POINT || obj.type == GameObject.TYPE_LIGHT_CONE) {
                obj.setActive(_currentAmbientLight < 0.35f);
            }
        }

        double alpha = accumulator / PHYSICS_STEP;
        interpolateObjects((float)alpha);

        drawObjects();

        for (HumanAgent agent : _agents) {
            agent.update(Gdx.graphics.getDeltaTime());
        }

        processDayAndTime();

        float camWidthMeters = (camera.viewportWidth * camera.zoom) / MessGame.PIXELS_PER_METER;
        float camHeightMeters = (camera.viewportHeight * camera.zoom) / MessGame.PIXELS_PER_METER;
        float camXMeters = camera.position.x / MessGame.PIXELS_PER_METER;
        float camYMeters = camera.position.y / MessGame.PIXELS_PER_METER;
        rayHandler.setCombinedMatrix(cameraMatrix, camXMeters, camYMeters, camWidthMeters, camHeightMeters);
        rayHandler.updateAndRender();
    }

    public void resize(int width, int height) {
        if (rayHandler != null && width > 0 && height > 0) {
            rayHandler.useCustomViewport(0, 0, width, height);
        }
    }

    private void processDayAndTime() {
        float _elapsedTime = Gdx.graphics.getDeltaTime();
        _currentElapsedTOD += _elapsedTime;

        if (_currentAmbientLight < MAX_LIGHT && !_gettingDark)
        {
            _setAmbientLight(_currentAmbientLight + LIGHT_DELTA * _elapsedTime);
        }
        else if (_currentAmbientLight >= MAX_LIGHT && !_gettingDark && _currentElapsedTOD >= DAY_NIGHT_LENGTH)
        {
            _gettingDark = true;
            _currentElapsedTOD = 0;
        }
        else if (_gettingDark && _currentAmbientLight > MIN_LIGHT)
        {
            _setAmbientLight(_currentAmbientLight - LIGHT_DELTA * _elapsedTime);
        }
        else if (_gettingDark && _currentAmbientLight <= MIN_LIGHT && _currentElapsedTOD >= DAY_NIGHT_LENGTH)
        {
            _gettingDark = false;
            _currentElapsedTOD = 0;
        }
    }

    // -----------------------------------------------------------------------
    // Input Handling (Build Modes & Placement)
    // -----------------------------------------------------------------------
    @Override
    public boolean touchUp(int screenX, int screenY, int pointer, int button)
    {
        if (button != Input.Buttons.LEFT) return false;
        if (_selectedBuildType == null) return false;

        _camera.unproject(_worldCoordinates.set(screenX, screenY, 0));

        int tileX = (int) Math.floor(_worldCoordinates.x / tileWidth);
        int tileY = (int) Math.floor(_worldCoordinates.y / tileHeight);
        if (!inBounds(tileX, tileY)) return false;

        if (_selectedBuildType.isGround()) {
            setGroundTile(tileX, tileY, _selectedBuildType);
            return true;
        }

        TiledMapTileLayer.Cell cell = _buildingLayer.getCell(tileX, tileY);
        if (cell != null && cell.getTile() != null)
        {
            TileType existing = TileType.fromId(cell.getTile().getId());
            Gdx.app.log("MessMap", "Removing cell type=" + existing + " at (" + tileX + "," + tileY + ")");
            if (existing != null && existing.isWall())
            {
                _destroyBuildingComponent(tileX, tileY);
                return true;
            }
            else if (existing != null && existing.isLight())
            {
                _destroyLightComponent(tileX, tileY);
                return true;
            }
            return false;
        }

        if (_selectedBuildType.isWall())
        {
            return _createBuildingComponent(_selectedBuildType, tileX, tileY, true);
        }
        else if (_selectedBuildType.isLight())
        {
            return _createLight(_selectedBuildType, tileX, tileY, true);
        }

        return false;
    }

    @Override
    public boolean keyUp(int keycode)
    {
        switch (keycode) {
            case Input.Keys.NUM_1: _selectedBuildType = TileType.WALL_WOOD; return true;
            case Input.Keys.NUM_2: _selectedBuildType = TileType.WALL_CONCRETE; return true;
            case Input.Keys.NUM_3: _selectedBuildType = TileType.STREET_LIGHT; return true;
            case Input.Keys.NUM_4: _selectedBuildType = TileType.WALKWAY_LIGHT; return true;
            case Input.Keys.NUM_5: _selectedBuildType = TileType.GRASS; return true;
            case Input.Keys.NUM_6: _selectedBuildType = TileType.DIRT; return true;
            case Input.Keys.NUM_7: _selectedBuildType = TileType.WALKWAY; return true;
            case Input.Keys.NUM_8: _selectedBuildType = TileType.SIDEWALK; return true;
            case Input.Keys.NUM_9: _selectedBuildType = TileType.STREET; return true;
            case Input.Keys.NUM_0:
            case Input.Keys.ESCAPE:
                _selectedBuildType = null;
                return true;
            case Input.Keys.V:
                validateAutotiling();
                return true;
            default:
                return false;
        }
    }

    public TiledMap getMap()
    {
        return _map;
    }
    public int getPixelWidth() { return width * tileWidth; }
    public int getPixelHeight() { return height * tileHeight; }

    // -----------------------------------------------------------------------
    // Ground & Autotiling Operations (Event-Driven: Only on Update/Validate)
    // -----------------------------------------------------------------------
    public void setGroundTile(int x, int y, TileType type) {
        if (!inBounds(x, y) || !type.isGround()) return;
        setGroundTileInternal(x, y, type);
        updateGroundNeighborhood(x, y);
    }

    private void setGroundTileInternal(int x, int y, TileType type) {
        Cell cell = _groundLayer.getCell(x, y);
        if (cell == null) {
            cell = new Cell();
            _groundLayer.setCell(x, y, cell);
        }
        cell.setTile(_autotiler.getGroundBaseTile(type, x, y));

        long key = tileKey(x, y);
        if (type == TileType.GRASS) {
            _placedGround.remove(key);
        } else {
            _placedGround.put(key, type);
        }
    }

    private void updateGroundNeighborhood(int cx, int cy) {
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                updateGroundCellVisuals(cx + dx, cy + dy);
            }
        }
    }

    private void updateGroundCellVisuals(int x, int y) {
        if (!inBounds(x, y)) return;

        int selfId = TileAutotiler.getCellId(_groundLayer, x, y);
        TileType selfType = TileType.fromId(selfId);
        if (selfType == null || !selfType.isGround()) return;

        // Street lane markings / intersections (only on STREET cells)
        if (selfType == TileType.STREET) {
            int streetMask = TileAutotiler.computeMask(_groundLayer, x, y, TileType.STREET.id);
            Cell laneCell = _streetLaneLayer.getCell(x, y);
            if (laneCell == null) {
                laneCell = new Cell();
                _streetLaneLayer.setCell(x, y, laneCell);
            }
            _autotiler.applyStreetLaneMask(laneCell, streetMask);
        } else {
            _streetLaneLayer.setCell(x, y, null);
        }

        // Transparent layered edge transitions for each higher-priority neighbor terrain
        for (TileType overlayType : TileType.OVERLAY_TERRAINS) {
            TiledMapTileLayer tLayer = _transitionLayers.get(overlayType);
            if (overlayType.priority <= selfType.priority) {
                tLayer.setCell(x, y, null);
                continue;
            }
            int mask = TileAutotiler.computeMask(_groundLayer, x, y, overlayType.id);
            if (mask == 0) {
                tLayer.setCell(x, y, null);
            } else {
                Cell edgeCell = tLayer.getCell(x, y);
                if (edgeCell == null) {
                    edgeCell = new Cell();
                    tLayer.setCell(x, y, edgeCell);
                }
                _autotiler.applyTerrainEdgeMask(edgeCell, overlayType, mask);
            }
        }
    }

    private void updateWallNeighborhood(int cx, int cy) {
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                updateWallCellVisuals(cx + dx, cy + dy);
            }
        }
    }

    private void updateWallCellVisuals(int x, int y) {
        if (!inBounds(x, y)) return;
        Cell cell = _buildingLayer.getCell(x, y);
        if (cell == null || cell.getTile() == null) return;
        TileType type = TileType.fromId(cell.getTile().getId());
        if (type == null || !type.isWall()) return;

        int mask = TileAutotiler.computeMask(_buildingLayer, x, y, type.id);
        _autotiler.applyWallMask(cell, type, mask);
    }

    /**
     * Recomputes autotiling for all placed ground, street, and wall tiles.
     * Intended to run on boot load and on manual validation (not per frame).
     */
    public void validateAutotiling() {
        ObjectSet<Long> dirtyGround = new ObjectSet<Long>();
        for (ObjectMap.Entry<Long, TileType> entry : _placedGround.entries()) {
            int x = (int) (entry.key >> 32);
            int y = (int) (entry.key & 0xffffffffL);
            for (int dy = -1; dy <= 1; dy++) {
                for (int dx = -1; dx <= 1; dx++) {
                    int nx = x + dx;
                    int ny = y + dy;
                    if (inBounds(nx, ny)) dirtyGround.add(tileKey(nx, ny));
                }
            }
        }
        for (Long key : dirtyGround) {
            updateGroundCellVisuals((int) (key >> 32), (int) (key & 0xffffffffL));
        }

        int wallsUpdated = 0;
        for (ObjectMap.Entry<Long, TileType> entry : _placedObjects.entries()) {
            if (!entry.value.isWall()) continue;
            int x = (int) (entry.key >> 32);
            int y = (int) (entry.key & 0xffffffffL);
            updateWallCellVisuals(x, y);
            wallsUpdated++;
        }

        Gdx.app.log("MessMap", "Validated autotiling: " + dirtyGround.size + " ground cells, " + wallsUpdated + " wall cells.");
    }

    // -----------------------------------------------------------------------
    // Building & Light Creation / Destruction
    // -----------------------------------------------------------------------
    private boolean _createBuildingComponent(TileType wallType, int x, int y, boolean autotileNow)
    {
        if (!inBounds(x, y) || _buildingLayer.getCell(x, y) != null) return false;

        Sprite initialSprite = _atlas.createSprite(wallType.baseRegion);
        BuildingComponent buildingComponent = BuildingFactory.getInstance().createBuildingComponent(this, _buildingLayer, initialSprite, wallType, x, y);
        _gameObjectByCell.put(buildingComponent.cell, buildingComponent);
        _gameObjects.add(buildingComponent);
        _placedObjects.put(tileKey(x, y), wallType);

        if (autotileNow) {
            updateWallNeighborhood(x, y);
        }

        return true;
    }

    private boolean _destroyBuildingComponent(int x, int y)
    {
        Cell previousCell = _buildingLayer.getCell(x, y);
        if (previousCell == null || previousCell.getTile() == null) return false;
        TileType type = TileType.fromId(previousCell.getTile().getId());
        if (type == null || !type.isWall()) return false;

        GameObject gameObject = _gameObjectByCell.remove(previousCell);
        if (gameObject != null) {
            if (_activeCells.contains(gameObject)) _activeCells.remove(gameObject);
            _gameObjects.removeValue(gameObject, true);
            gameObject.dispose();
        }

        _buildingLayer.setCell(x, y, null);
        _placedObjects.remove(tileKey(x, y));
        updateWallNeighborhood(x, y);

        return true;
    }

    private boolean _createLight(TileType lightType, int x, int y, boolean activeCheck)
    {
        if (!inBounds(x, y) || _buildingLayer.getCell(x, y) != null) return false;

        Cell cell = new Cell();
        Sprite onSprite = (lightType == TileType.WALKWAY_LIGHT) ? _walkwayLightOn : _streetLightOn;
        Sprite offSprite = (lightType == TileType.WALKWAY_LIGHT) ? _walkwayLightOff : _streetLightOff;

        GameLight light = new GameLight();
        light.init(cell, onSprite, offSprite, GameLight.TYPE_LIGHT_POINT, lightType.id, rayHandler);
        if (lightType == TileType.WALKWAY_LIGHT) {
            light.setDistance((32 * 5f) / MessGame.PIXELS_PER_METER);
            light.setColor(new Color(0.28f, 0.90f, 0.86f, 0.65f));
        } else {
            light.setDistance((32 * 9f) / MessGame.PIXELS_PER_METER);
            light.setColor(new Color(0.98f, 0.72f, 0.34f, 0.62f));
        }
        light.setPosition(((x * tileWidth) + (tileWidth / 2f)) / MessGame.PIXELS_PER_METER, ((y * tileHeight) + (tileHeight / 2f)) / MessGame.PIXELS_PER_METER);

        _buildingLayer.setCell(x, y, cell);
        _gameObjectByCell.put(cell, light);
        _gameObjects.add(light);
        _placedObjects.put(tileKey(x, y), lightType);

        if (activeCheck) {
            light.setActive(_currentAmbientLight < 0.35f);
        }

        return true;
    }

    private boolean _destroyLightComponent(int x, int y)
    {
        Cell previousCell = _buildingLayer.getCell(x, y);
        if (previousCell == null || previousCell.getTile() == null) return false;
        TileType type = TileType.fromId(previousCell.getTile().getId());
        if (type == null || !type.isLight()) return false;

        GameLight light = (GameLight) _gameObjectByCell.remove(previousCell);
        if (light != null) {
            _gameObjects.removeValue(light, true);
            light.dispose();
        }

        _buildingLayer.setCell(x, y, null);
        _placedObjects.remove(tileKey(x, y));

        return true;
    }

    private void _setAmbientLight(float amount)
    {
        _currentAmbientLight = amount;

        if (_currentAmbientLight < MIN_LIGHT)
        {
            _currentAmbientLight = MIN_LIGHT;
        }
        else if (_currentAmbientLight > MAX_LIGHT)
        {
            _currentAmbientLight = MAX_LIGHT;
        }

        rayHandler.setAmbientLight(_currentAmbientLight, _currentAmbientLight, _currentAmbientLight, 1f);
    }

    // A* Functions
    @Override
    public int getWidthInTiles() {
        return width;
    }

    @Override
    public int getHeightInTiles() {
        return height;
    }

    @Override
    public void pathFinderVisited(int x, int y) {
    }

    @Override
    public boolean blocked(PathFindingContext context, int tx, int ty)
    {
        TiledMapTileLayer.Cell cell = _buildingLayer.getCell(tx, ty);
        if (cell != null && cell.getTile() != null)
        {
            TileType type = TileType.fromId(cell.getTile().getId());
            if (type != null && type.isWall()) return true;
        }
        return false;
    }

    @Override
    public float getCost(PathFindingContext context, int tx, int ty) {
        return 1;
    }
}
