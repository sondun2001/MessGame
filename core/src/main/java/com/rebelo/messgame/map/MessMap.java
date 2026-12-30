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
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.BoundingBox;
import com.badlogic.gdx.physics.box2d.*;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.ObjectMap;
import com.badlogic.gdx.utils.ObjectSet;
import com.badlogic.gdx.utils.TimeUtils;
import com.badlogic.ashley.core.Entity;
import com.badlogic.gdx.ai.btree.BehaviorTree;
import com.badlogic.gdx.ai.btree.utils.BehaviorTreeParser;
import com.badlogic.gdx.math.MathUtils;
import com.rebelo.messgame.MessGame;
import com.rebelo.messgame.ai.steering.Box2dSteeringEntity;
import com.rebelo.messgame.ecs.components.AgentComponent;
import com.rebelo.messgame.ecs.components.BehaviorTreeComponent;
import com.rebelo.messgame.ecs.components.CameraTargetComponent;
import com.rebelo.messgame.ecs.components.CrosshairComponent;
import com.rebelo.messgame.ecs.components.EnlightenedComponent;
import com.rebelo.messgame.ecs.components.HabitsComponent;
import com.rebelo.messgame.ecs.components.IntentComponent;
import com.rebelo.messgame.ecs.components.KarmaLedgerComponent;
import com.rebelo.messgame.ecs.components.LightComponent;
import com.rebelo.messgame.ecs.components.Mappers;
import com.rebelo.messgame.ecs.components.NeedsComponent;
import com.rebelo.messgame.ecs.components.PhysicsBodyComponent;
import com.rebelo.messgame.ecs.components.PropComponent;
import com.rebelo.messgame.ecs.components.ScheduleComponent;
import com.rebelo.messgame.ecs.components.SpriteRenderComponent;
import com.rebelo.messgame.ecs.components.TransformComponent;
import com.rebelo.messgame.ecs.components.WorkerComponent;
import com.rebelo.messgame.ecs.systems.CameraFollowSystem;
import com.rebelo.messgame.ecs.systems.DayNightSystem;
import com.rebelo.messgame.ecs.systems.InputSystem;
import com.rebelo.messgame.ecs.systems.LightingSystem;
import com.rebelo.messgame.ecs.systems.SpriteRenderSystem;
import com.rebelo.messgame.ecs.systems.TileMapRenderSystem;
import com.rebelo.messgame.sim.SimulationWorld;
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
public class MessMap extends InputAdapter implements TileBasedMap, IGamePadConsumer
{
    public static final int LAYER_GROUND = 0;
    public static final int LAYER_BUILDING = 1;
    public static final int LAYER_TALL = 2;

    private static final String SAVE_FILE_PATH = "saves/world_map.json";
    private static final float EDGE_WALL_THICKNESS_PX = 6f;

    private static final int MAX_LOCAL_SLOTS = 3;

    private SimulationWorld _simWorld;
    private InputSystem _inputSystem;
    private CameraFollowSystem _cameraFollowSystem;
    private TileMapRenderSystem _tileMapRenderSystem;
    private SpriteRenderSystem _spriteRenderSystem;
    private LightingSystem _lightingSystem;
    private Entity _policeEntity;
    private BehaviorTreeParser<Entity> _btParser;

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
    private int _floorCycleIndex = 0;
    private static final TileType[] FLOOR_TYPES = {
        TileType.FLOOR_MONASTERY,
        TileType.FLOOR_ZEN_SAND,
        TileType.FLOOR_POLICE,
        TileType.FLOOR_HOSPITAL,
        TileType.FLOOR_PRISON,
        TileType.FLOOR_KOI_WATER
    };

    // Lights
    private float _currentAmbientLight = 0.24f;

    // Layers
    private TiledMapTileLayer _groundLayer;
    private TiledMapTileLayer _roadEdgeLayer;
    private TiledMapTileLayer _streetLaneLayer;
    private ObjectMap<TileType, TiledMapTileLayer> _transitionLayers = new ObjectMap<TileType, TiledMapTileLayer>();
    private TiledMapTileLayer _buildingLayer;
    private TiledMapTileLayer _objectLayer;

    // Autotiler
    private TileAutotiler _autotiler;

    // Sparse tracking of modified/placed tiles for fast save & validation
    private ObjectMap<Long, TileType> _placedGround = new ObjectMap<Long, TileType>();
    private ObjectMap<Long, TileType> _placedObjects = new ObjectMap<Long, TileType>();
    private ObjectMap<Long, Integer> _wallMasks = new ObjectMap<Long, Integer>();

    // Placeholder vehicles & role-specific agents
    private Array<MapProp> _props = new Array<MapProp>();

    public TextureAtlas getAtlas() {
        return _atlas;
    }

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

        _atlas = new TextureAtlas("data/MessAssets.pack");
        _autotiler = new TileAutotiler(_atlas);

        _agentPlaceholderSprite = _atlas.createSprite("agent_civilian");
        _streetLightOn = _atlas.createSprite("street_light_on");
        _streetLightOff = _atlas.createSprite("street_light_off");
        _walkwayLightOn = _atlas.createSprite("walkway_light_on");
        _walkwayLightOff = _atlas.createSprite("walkway_light_off");

        _map = new TiledMap();
        layers = _map.getLayers();

        _gameObjects.ordered = false;

        width = 512;
        height = 512;
        tileWidth = 32;
        tileHeight = 32;

        _camera = camera;
        _cameraController = new OrthoCamController(this, camera);
        _worldCoordinates = new Vector3();
        _aStarPathFinder = new AStarPathFinder(this, 32, false);

        _renderer = new OrthogonalTiledMapRenderer(_map);
        _tileMapSpriteBatch = _renderer.getBatch();

        _multiplexer = new InputMultiplexer();
        _multiplexer.addProcessor(this);
        _multiplexer.addProcessor(_cameraController);
        Gdx.input.setInputProcessor(_multiplexer);

        RayHandler.useDiffuseLight(true);
        rayHandler = new RayHandler(this.world);
        rayHandler.setCombinedMatrix(_camera);
        rayHandler.setShadows(true);
        rayHandler.setBlur(true);
        rayHandler.setCulling(true);

        // Headless-safe Ashley ECS simulation world + client-only systems
        _simWorld = new SimulationWorld(this.world, false, width, height, tileWidth, tileHeight);
        _inputSystem = new InputSystem(_camera, 5);
        _cameraFollowSystem = new CameraFollowSystem(_cameraController, 190);
        _tileMapRenderSystem = new TileMapRenderSystem(_renderer, _camera, 195);
        _spriteRenderSystem = new SpriteRenderSystem(_tileMapSpriteBatch, 200);
        _lightingSystem = new LightingSystem(rayHandler, _camera, _simWorld.getDayNightSystem(), 210);

        _simWorld.getEngine().addSystem(_inputSystem);
        _simWorld.getEngine().addSystem(_cameraFollowSystem);
        _simWorld.getEngine().addSystem(_tileMapRenderSystem);
        _simWorld.getEngine().addSystem(_spriteRenderSystem);
        _simWorld.getEngine().addSystem(_lightingSystem);

        ProjectileFactory.getInstance().attachEngine(_simWorld.getEngine(), true);

        _simWorld.getDayNightSystem().setListener(new DayNightSystem.AmbientLightListener() {
            @Override
            public void onAmbientLightChanged(float ambientLight) {
                _currentAmbientLight = ambientLight;
                if (rayHandler != null) {
                    rayHandler.setAmbientLight(ambientLight, ambientLight, ambientLight, 1f);
                }
            }
        });
        _setAmbientLight(_currentAmbientLight);

        _btParser = new BehaviorTreeParser<Entity>(BehaviorTreeParser.DEBUG_NONE);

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

        // Layer 1: Wide road outer shoulder edges
        _roadEdgeLayer = new TiledMapTileLayer(width, height, tileWidth, tileHeight);
        layers.add(_roadEdgeLayer);

        // Layer 2: Wide road dashed amber centerlines & crosswalks
        _streetLaneLayer = new TiledMapTileLayer(width, height, tileWidth, tileHeight);
        layers.add(_streetLaneLayer);

        // Layers 3..6: Sparse transparent terrain edge transition layers (priority ordered)
        for (TileType overlayType : TileType.OVERLAY_TERRAINS) {
            TiledMapTileLayer tLayer = new TiledMapTileLayer(width, height, tileWidth, tileHeight);
            _transitionLayers.put(overlayType, tLayer);
            layers.add(tLayer);
        }

        // Edge-aligned perimeter walls & dynamic light fixtures
        _buildingLayer = new TiledMapTileLayer(width, height, tileWidth, tileHeight);
        layers.add(_buildingLayer);

        // Tall objects above buildings
        _objectLayer = new TiledMapTileLayer(width, height, tileWidth, tileHeight);
        layers.add(_objectLayer);

        // Load v2 save or procedurally generate the futuristic-dystopian Japanese city!
        if (!loadWorld()) {
            CityGenerator.generate(this);
        }
        validateAutotiling();

        // Spawn agents right at the main wide avenue intersection!
        float spawnX = 30 * tileWidth;
        float spawnY = 22 * tileHeight;
        HumanAgent agent = HumanAgentFactory.getInstance().createAgent(_atlas.createSprite("agent_police"), new Agent(), this, spawnX - 96, spawnY);
        agent.setController(new AIAgentController(agent));
        _agents.add(agent);
        _policeEntity = registerAgentEntity(agent, "police", 0, IntentComponent.Source.AI);
        _policeEntity.add(new WorkerComponent());
        attachBehaviorTree(_policeEntity, "ai/human_combat.tree");

        agent = HumanAgentFactory.getInstance().createAgent(_atlas.createSprite("agent_monk"), new Agent(), this, spawnX + 96, spawnY + 48);
        agent.setController(new GamepadAgentController(agent));
        _agents.add(agent);
        Entity monkEntity = registerAgentEntity(agent, "monk", 1, IntentComponent.Source.GAMEPAD);
        monkEntity.add(new EnlightenedComponent(0.95f));
        KarmaLedgerComponent monkKarma = Mappers.karma.get(monkEntity);
        if (monkKarma != null) {
            monkKarma.log(0f, "meditate", "non_dual_compassion", 10f, 0f);
            monkKarma.enlightenmentProgress = 1f;
        }

        agent = HumanAgentFactory.getInstance().createAgent(_agentPlaceholderSprite, new Agent(), this, spawnX, spawnY);
        agent.setController(new KeyboardAgentController(agent, _camera));
        _agents.add(agent);
        Entity playerEntity = registerAgentEntity(agent, "civilian", 2, IntentComponent.Source.PLAYER);
        playerEntity.add(new CameraTargetComponent());

        setCameraTarget(agent);

        EventBus.getInstance().register(this);
    }

    private Entity registerAgentEntity(HumanAgent agent, String role, int slotIndex, IntentComponent.Source intentSource) {
        Entity entity = _simWorld.createEntity();
        Body body = agent.getBody();
        entity.add(new TransformComponent(body.getPosition().x, body.getPosition().y, body.getAngle(), agent.getBoundingRadius()));
        entity.add(new PhysicsBodyComponent(body));
        entity.add(new AgentComponent(role, slotIndex, agent));

        IntentComponent intent = new IntentComponent();
        intent.source = intentSource;
        entity.add(intent);

        entity.add(new NeedsComponent());
        entity.add(new KarmaLedgerComponent());
        entity.add(new HabitsComponent());
        entity.add(new ScheduleComponent());

        entity.add(new SpriteRenderComponent((Sprite) agent.getRegion(), SpriteRenderComponent.LAYER_AGENT));
        Sprite crosshair = _atlas.createSprite("crosshair");
        if (crosshair != null) {
            entity.add(new CrosshairComponent(crosshair));
        }
        return entity;
    }

    private void attachBehaviorTree(Entity entity, String treePath) {
        try {
            FileHandle fh = Gdx.files.internal(treePath);
            if (!fh.exists()) {
                Gdx.app.error("MessMap", "Behavior tree not found: " + treePath);
                return;
            }
            BehaviorTree<Entity> tree = _btParser.parse(fh, entity);
            entity.add(new BehaviorTreeComponent(tree));
            Gdx.app.log("MessMap", "Attached BehaviorTree " + treePath + " to entity.");
        } catch (Exception e) {
            Gdx.app.error("MessMap", "Failed to load BehaviorTree " + treePath, e);
        }
    }

    public String getNpcStateLabel() {
        if (_policeEntity == null) return "N/A";
        BehaviorTreeComponent btc = Mappers.behaviorTree.get(_policeEntity);
        return (btc != null) ? btc.activeState : "NONE";
    }

    public SimulationWorld getSimulationWorld() {
        return _simWorld;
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

    public void addProp(String regionName, float tileX, float tileY, float rotationDeg) {
        Sprite s = _atlas.createSprite(regionName);
        if (s == null) return;
        float px = tileX * tileWidth;
        float py = tileY * tileHeight;
        _props.add(new MapProp(regionName, s, px, py, rotationDeg));

        if (_simWorld != null) {
            Entity propEntity = _simWorld.createEntity();
            propEntity.add(new TransformComponent(
                px / MessGame.PIXELS_PER_METER,
                py / MessGame.PIXELS_PER_METER,
                rotationDeg * MathUtils.degreesToRadians,
                0.25f));
            propEntity.add(new PropComponent(regionName));
            propEntity.add(new SpriteRenderComponent(s, SpriteRenderComponent.LAYER_PROP));
        }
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

        if (_spriteRenderSystem != null) {
            _spriteRenderSystem.dispose();
            _spriteRenderSystem = null;
        }

        if (_simWorld != null) {
            _simWorld.dispose();
            _simWorld = null;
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
            data.version = WorldSaveData.CURRENT_VERSION;
            for (ObjectMap.Entry<Long, TileType> entry : _placedGround.entries()) {
                int x = (int) (entry.key >> 32);
                int y = (int) (entry.key & 0xffffffffL);
                data.tiles.add(new WorldSaveData.SavedTile(x, y, entry.value.name(), 0));
            }
            for (ObjectMap.Entry<Long, TileType> entry : _placedObjects.entries()) {
                int x = (int) (entry.key >> 32);
                int y = (int) (entry.key & 0xffffffffL);
                int mask = _wallMasks.get(entry.key, 0);
                data.tiles.add(new WorldSaveData.SavedTile(x, y, entry.value.name(), mask));
            }

            FileHandle file = Gdx.files.local(SAVE_FILE_PATH);
            file.parent().mkdirs();
            Json json = new Json();
            json.setUsePrototypes(false);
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
            if (data == null || data.version < WorldSaveData.CURRENT_VERSION || data.tiles == null || data.tiles.size == 0) {
                Gdx.app.log("MessMap", "Ignoring older save format; generating new wide-road city.");
                return false;
            }

            int loaded = 0;
            for (WorldSaveData.SavedTile saved : data.tiles) {
                TileType type = TileType.fromName(saved.type);
                if (type == null || !inBounds(saved.x, saved.y)) continue;

                if (type.isGround()) {
                    setGroundTileRaw(saved.x, saved.y, type);
                    loaded++;
                } else if (type.isWall()) {
                    int mask = (saved.mask != 0) ? saved.mask : (TileAutotiler.MASK_N | TileAutotiler.MASK_E | TileAutotiler.MASK_S | TileAutotiler.MASK_W);
                    setEdgeWallInternal(saved.x, saved.y, type, mask);
                    loaded++;
                } else if (type.isLight()) {
                    if (placeLightInternal(type, saved.x, saved.y, false)) loaded++;
                }
            }
            // Also populate the city placeholder vehicles/agents for ambience
            spawnAmbientCityProps();
            Gdx.app.log("MessMap", "Loaded " + loaded + " tiles from " + file.path());
            return loaded > 0;
        } catch (Exception e) {
            Gdx.app.error("MessMap", "Failed to load world tiles", e);
            return false;
        }
    }

    private void spawnAmbientCityProps() {
        if (_props.size > 0) return;
        addProp("veh_police", 15, 20.5f, 90f);
        addProp("veh_motorcycle", 21, 20.5f, 90f);
        addProp("veh_sedan", 12, 22.5f, 270f);
        addProp("veh_ambulance", 42, 20.5f, 90f);
        addProp("veh_sedan", 38, 22.5f, 270f);
        addProp("veh_truck", 51.5f, 31f, 0f);
        addProp("agent_monk", 15, 36, 180f);
        addProp("agent_monk", 41, 36, 180f);
        addProp("agent_police", 16, 13, 0f);
        addProp("agent_medic", 43, 13, 0f);
        addProp("agent_guard", 58, 32, 270f);
        addProp("agent_inmate", 61, 41, 180f);
    }

    void drawObjects(float deltaTime) {
        _tileMapSpriteBatch.begin();

        // Render layered ECS sprites: props -> projectiles -> Enlightenment auras -> agents -> crosshairs
        _spriteRenderSystem.renderLayer(SpriteRenderComponent.LAYER_PROP);
        _spriteRenderSystem.renderLayer(SpriteRenderComponent.LAYER_PROJECTILE);
        _spriteRenderSystem.renderEnlightenedAuras(deltaTime);
        _spriteRenderSystem.renderLayer(SpriteRenderComponent.LAYER_AGENT);
        _spriteRenderSystem.renderCrosshairs();

        _tileMapSpriteBatch.end();
    }

    public void renderMap() {
        _cameraFollowSystem.updateCamera();
        _tileMapRenderSystem.render();
    }

    public void updateAndRender(OrthographicCamera camera, Matrix4 cameraMatrix)
    {
        float deltaTime = Gdx.graphics.getDeltaTime();

        // Run Ashley simulation & input systems
        _simWorld.update(deltaTime);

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
        }

        drawObjects(deltaTime);

        _lightingSystem.render(cameraMatrix);
    }

    public void resize(int width, int height) {
        if (rayHandler != null && width > 0 && height > 0) {
            rayHandler.useCustomViewport(0, 0, width, height);
        }
    }

    // -----------------------------------------------------------------------
    // Input Handling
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

        // Placing a floor tile automatically frames its outer edges with walls!
        if (_selectedBuildType.isFloor()) {
            placeFloorWithAutoWalls(tileX, tileY, _selectedBuildType);
            return true;
        }

        if (_selectedBuildType.isGround()) {
            setGroundTile(tileX, tileY, _selectedBuildType);
            return true;
        }

        TiledMapTileLayer.Cell cell = _buildingLayer.getCell(tileX, tileY);
        if (cell != null && cell.getTile() != null)
        {
            TileType existing = TileType.fromId(cell.getTile().getId());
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
            // Determine edge side clicked inside the tile (or wrap all edges if near center)
            float localX = _worldCoordinates.x - tileX * tileWidth;
            float localY = _worldCoordinates.y - tileY * tileHeight;
            int mask = pickEdgeMaskFromClick(localX, localY);
            setEdgeWallInternal(tileX, tileY, _selectedBuildType, mask);
            return true;
        }
        else if (_selectedBuildType.isLight())
        {
            return placeLightInternal(_selectedBuildType, tileX, tileY, true);
        }

        return false;
    }

    private int pickEdgeMaskFromClick(float lx, float ly) {
        int mask = 0;
        if (ly >= tileHeight - 10) mask |= TileAutotiler.MASK_N;
        if (ly <= 10) mask |= TileAutotiler.MASK_S;
        if (lx >= tileWidth - 10) mask |= TileAutotiler.MASK_E;
        if (lx <= 10) mask |= TileAutotiler.MASK_W;
        if (mask == 0) {
            mask = TileAutotiler.MASK_N | TileAutotiler.MASK_E | TileAutotiler.MASK_S | TileAutotiler.MASK_W;
        }
        return mask;
    }

    @Override
    public boolean keyUp(int keycode)
    {
        switch (keycode) {
            case Input.Keys.NUM_1: _selectedBuildType = TileType.WALL_WOOD; return true;
            case Input.Keys.NUM_2: _selectedBuildType = TileType.WALL_CONCRETE; return true;
            case Input.Keys.NUM_3: _selectedBuildType = TileType.WALL_PRISON; return true;
            case Input.Keys.NUM_4: _selectedBuildType = TileType.WALL_SHOJI; return true;
            case Input.Keys.NUM_5: _selectedBuildType = TileType.STREET_LIGHT; return true;
            case Input.Keys.NUM_6: _selectedBuildType = TileType.WALKWAY_LIGHT; return true;
            case Input.Keys.NUM_7: _selectedBuildType = TileType.WALKWAY; return true;
            case Input.Keys.NUM_8: _selectedBuildType = TileType.SIDEWALK; return true;
            case Input.Keys.NUM_9: _selectedBuildType = TileType.STREET; return true;
            case Input.Keys.F:
                _selectedBuildType = FLOOR_TYPES[_floorCycleIndex % FLOOR_TYPES.length];
                _floorCycleIndex++;
                return true;
            case Input.Keys.G:
                regenerateCity();
                return true;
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

    private void regenerateCity() {
        // Clear existing placed objects/walls/props
        for (GameObject obj : _gameObjects) obj.dispose();
        _gameObjects.clear();
        _gameObjectByCell.clear();
        _activeCells.clear();
        _placedGround.clear();
        _placedObjects.clear();
        _wallMasks.clear();
        _props.clear();

        for (int x = 0; x < 90; x++) {
            for (int y = 0; y < 70; y++) {
                Cell cell = _groundLayer.getCell(x, y);
                if (cell != null) cell.setTile(_autotiler.getGroundBaseTile(TileType.GRASS, x, y));
                _roadEdgeLayer.setCell(x, y, null);
                _streetLaneLayer.setCell(x, y, null);
                _buildingLayer.setCell(x, y, null);
                for (TileType ov : TileType.OVERLAY_TERRAINS) {
                    _transitionLayers.get(ov).setCell(x, y, null);
                }
            }
        }
        CityGenerator.generate(this);
        validateAutotiling();
    }

    public TiledMap getMap() { return _map; }
    public int getPixelWidth() { return width * tileWidth; }
    public int getPixelHeight() { return height * tileHeight; }

    // -----------------------------------------------------------------------
    // Ground, Auto-Walling Floors, Wide Roads & Autotiling
    // -----------------------------------------------------------------------
    public void placeFloorWithAutoWalls(int x, int y, TileType floorType) {
        setGroundTile(x, y, floorType);
        TileType wallType = defaultWallForFloor(floorType);
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                int nx = x + dx;
                int ny = y + dy;
                if (!inBounds(nx, ny)) continue;
                TileType t = TileType.fromId(TileAutotiler.getCellId(_groundLayer, nx, ny));
                if (t == null || !t.isFloor()) continue;
                int edgeMask = 0;
                if (!isFloorAt(nx, ny + 1)) edgeMask |= TileAutotiler.MASK_N;
                if (!isFloorAt(nx, ny - 1)) edgeMask |= TileAutotiler.MASK_S;
                if (!isFloorAt(nx + 1, ny)) edgeMask |= TileAutotiler.MASK_E;
                if (!isFloorAt(nx - 1, ny)) edgeMask |= TileAutotiler.MASK_W;
                if (edgeMask == 0) {
                    _destroyBuildingComponent(nx, ny);
                } else {
                    setEdgeWallInternal(nx, ny, wallType, edgeMask);
                }
            }
        }
    }

    private boolean isFloorAt(int x, int y) {
        TileType t = TileType.fromId(TileAutotiler.getCellId(_groundLayer, x, y));
        return t != null && t.isFloor();
    }

    private TileType defaultWallForFloor(TileType floorType) {
        switch (floorType) {
            case FLOOR_ZEN_SAND:
            case FLOOR_MONASTERY:
                return TileType.WALL_SHOJI;
            case FLOOR_PRISON:
                return TileType.WALL_PRISON;
            default:
                return TileType.WALL_CONCRETE;
        }
    }

    public void setGroundTile(int x, int y, TileType type) {
        if (!inBounds(x, y) || !type.isGround()) return;
        setGroundTileRaw(x, y, type);
        // Update wider neighborhood for 4-tile-wide road span calculations
        for (int dy = -2; dy <= 2; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                updateGroundCellVisuals(x + dx, y + dy);
            }
        }
    }

    public void setGroundTileRaw(int x, int y, TileType type) {
        if (!inBounds(x, y) || !type.isGround()) return;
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

    private void updateGroundCellVisuals(int x, int y) {
        if (!inBounds(x, y)) return;

        int selfId = TileAutotiler.getCellId(_groundLayer, x, y);
        TileType selfType = TileType.fromId(selfId);
        if (selfType == null || !selfType.isGround()) return;

        // Wide 2-lane road markings (outer curb shoulders, center amber divider, crosswalks)
        if (selfType == TileType.STREET) {
            _autotiler.applyWideRoadMarkings(_groundLayer, _streetLaneLayer, _roadEdgeLayer, x, y);
        } else {
            _streetLaneLayer.setCell(x, y, null);
            _roadEdgeLayer.setCell(x, y, null);
        }

        // Transparent layered edge transitions for higher-priority neighbor terrains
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

    public void validateAutotiling() {
        ObjectSet<Long> dirtyGround = new ObjectSet<Long>();
        for (ObjectMap.Entry<Long, TileType> entry : _placedGround.entries()) {
            int x = (int) (entry.key >> 32);
            int y = (int) (entry.key & 0xffffffffL);
            for (int dy = -2; dy <= 2; dy++) {
                for (int dx = -2; dx <= 2; dx++) {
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
            Cell cell = _buildingLayer.getCell(x, y);
            int mask = _wallMasks.get(entry.key, 0);
            if (cell != null && mask != 0) {
                _autotiler.applyWallEdgeMask(cell, entry.value, mask);
                wallsUpdated++;
            }
        }

        Gdx.app.log("MessMap", "Validated autotiling: " + dirtyGround.size + " ground cells, " + wallsUpdated + " edge-wall cells.");
    }

    // -----------------------------------------------------------------------
    // Edge-Aligned Wall & Light Creation / Destruction
    // -----------------------------------------------------------------------
    public void setEdgeWallInternal(int x, int y, TileType wallType, int edgeMask) {
        if (!inBounds(x, y) || (edgeMask & 0xF) == 0) return;

        // Replace any previous wall/body on this cell cleanly
        _destroyBuildingComponent(x, y);

        Cell cell = new Cell();
        if (!_autotiler.applyWallEdgeMask(cell, wallType, edgeMask)) return;
        _buildingLayer.setCell(x, y, cell);

        // Build thin Box2D fixtures matching the exact outer edges of the tile!
        int xPos = x * tileWidth;
        int yPos = y * tileHeight;
        BodyDef bd = new BodyDef();
        bd.type = BodyDef.BodyType.StaticBody;
        bd.position.set((xPos + tileWidth * 0.5f) / MessGame.PIXELS_PER_METER, (yPos + tileHeight * 0.5f) / MessGame.PIXELS_PER_METER);
        Body body = world.createBody(bd);

        float hw = (tileWidth * 0.5f) / MessGame.PIXELS_PER_METER;
        float hh = (tileHeight * 0.5f) / MessGame.PIXELS_PER_METER;
        float ht = (EDGE_WALL_THICKNESS_PX * 0.5f) / MessGame.PIXELS_PER_METER;

        if ((edgeMask & TileAutotiler.MASK_N) != 0) addBoxFixture(body, hw, ht, 0f, hh - ht);
        if ((edgeMask & TileAutotiler.MASK_S) != 0) addBoxFixture(body, hw, ht, 0f, -hh + ht);
        if ((edgeMask & TileAutotiler.MASK_E) != 0) addBoxFixture(body, ht, hh, hw - ht, 0f);
        if ((edgeMask & TileAutotiler.MASK_W) != 0) addBoxFixture(body, ht, hh, -hw + ht, 0f);

        BoundingBox box = new BoundingBox(new Vector3(xPos, yPos, 0), new Vector3(xPos + tileWidth, yPos + tileHeight, 0));
        BuildingComponent bc = new BuildingComponent();
        bc.init(body, cell, box);

        long key = tileKey(x, y);
        _gameObjectByCell.put(cell, bc);
        _gameObjects.add(bc);
        _placedObjects.put(key, wallType);
        _wallMasks.put(key, edgeMask & 0xF);
    }

    private void addBoxFixture(Body body, float hx, float hy, float cx, float cy) {
        PolygonShape shape = new PolygonShape();
        shape.setAsBox(hx, hy, new com.badlogic.gdx.math.Vector2(cx, cy), 0f);
        body.createFixture(shape, 0f);
        shape.dispose();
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
        long key = tileKey(x, y);
        _placedObjects.remove(key);
        _wallMasks.remove(key);
        return true;
    }

    public boolean placeLightInternal(TileType lightType, int x, int y, boolean activeCheck)
    {
        if (!inBounds(x, y) || _buildingLayer.getCell(x, y) != null) return false;

        Cell cell = new Cell();
        Sprite onSprite = (lightType == TileType.WALKWAY_LIGHT) ? _walkwayLightOn : _streetLightOn;
        Sprite offSprite = (lightType == TileType.WALKWAY_LIGHT) ? _walkwayLightOff : _streetLightOff;

        GameLight light = new GameLight();
        light.init(cell, onSprite, offSprite, GameLight.TYPE_LIGHT_POINT, lightType.id, rayHandler);
        if (lightType == TileType.WALKWAY_LIGHT) {
            light.setDistance((32 * 5.5f) / MessGame.PIXELS_PER_METER);
            light.setColor(new Color(0.28f, 0.90f, 0.86f, 0.65f));
        } else {
            light.setDistance((32 * 10f) / MessGame.PIXELS_PER_METER);
            light.setColor(new Color(0.98f, 0.72f, 0.34f, 0.60f));
        }
        light.setPosition(((x * tileWidth) + (tileWidth / 2f)) / MessGame.PIXELS_PER_METER, ((y * tileHeight) + (tileHeight / 2f)) / MessGame.PIXELS_PER_METER);

        _buildingLayer.setCell(x, y, cell);
        _gameObjectByCell.put(cell, light);
        _gameObjects.add(light);
        _placedObjects.put(tileKey(x, y), lightType);

        if (_simWorld != null) {
            Entity lightEntity = _simWorld.createEntity();
            lightEntity.add(new LightComponent(light));
        }

        if (activeCheck) {
            light.setActive(_currentAmbientLight < 0.36f);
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
        if (_simWorld != null) {
            _simWorld.getDayNightSystem().setAmbientLight(amount);
        } else {
            _currentAmbientLight = amount;
            if (rayHandler != null) {
                rayHandler.setAmbientLight(_currentAmbientLight, _currentAmbientLight, _currentAmbientLight, 1f);
            }
        }
    }

    @Override
    public int getWidthInTiles() { return width; }
    @Override
    public int getHeightInTiles() { return height; }
    @Override
    public void pathFinderVisited(int x, int y) {}

    @Override
    public boolean blocked(PathFindingContext context, int tx, int ty) {
        TiledMapTileLayer.Cell cell = _buildingLayer.getCell(tx, ty);
        if (cell != null && cell.getTile() != null) {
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
