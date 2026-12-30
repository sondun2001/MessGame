package com.rebelo.messgame.sim;

import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.Entity;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.physics.box2d.World;
import com.rebelo.messgame.ecs.components.DestroyComponent;
import com.rebelo.messgame.ecs.systems.AgentControlSystem;
import com.rebelo.messgame.ecs.systems.BehaviorTreeSystem;
import com.rebelo.messgame.ecs.systems.DayNightSystem;
import com.rebelo.messgame.ecs.systems.DestroySystem;
import com.rebelo.messgame.ecs.systems.PhysicsStepSystem;
import com.rebelo.messgame.ecs.systems.ThreatDetectionSystem;
import com.rebelo.messgame.ecs.systems.TransformSyncSystem;

/**
 * Headless-safe simulation world owning the Ashley ECS Engine and Box2D World.
 * Contains zero rendering, audio, TiledMap, Sprite, or RayHandler dependencies.
 */
public class SimulationWorld {
    public static final int DEFAULT_WIDTH_TILES = 512;
    public static final int DEFAULT_HEIGHT_TILES = 512;
    public static final int DEFAULT_TILE_WIDTH_PX = 32;
    public static final int DEFAULT_TILE_HEIGHT_PX = 32;

    private final World physicsWorld;
    private final boolean ownsPhysicsWorld;
    private final Engine engine;

    private final PhysicsStepSystem physicsStepSystem;
    private final TransformSyncSystem transformSyncSystem;
    private final ThreatDetectionSystem threatDetectionSystem;
    private final BehaviorTreeSystem behaviorTreeSystem;
    private final AgentControlSystem agentControlSystem;
    private final DayNightSystem dayNightSystem;
    private final DestroySystem destroySystem;

    public final int widthTiles;
    public final int heightTiles;
    public final int tileWidthPx;
    public final int tileHeightPx;

    public SimulationWorld() {
        this(new World(new Vector2(0f, 0f), true), true);
    }

    public SimulationWorld(World physicsWorld, boolean ownsPhysicsWorld) {
        this(physicsWorld, ownsPhysicsWorld, DEFAULT_WIDTH_TILES, DEFAULT_HEIGHT_TILES, DEFAULT_TILE_WIDTH_PX, DEFAULT_TILE_HEIGHT_PX);
    }

    public SimulationWorld(World physicsWorld, boolean ownsPhysicsWorld,
                           int widthTiles, int heightTiles, int tileWidthPx, int tileHeightPx) {
        this.physicsWorld = physicsWorld;
        this.ownsPhysicsWorld = ownsPhysicsWorld;
        this.widthTiles = widthTiles;
        this.heightTiles = heightTiles;
        this.tileWidthPx = tileWidthPx;
        this.tileHeightPx = tileHeightPx;

        this.engine = new Engine();
        this.physicsStepSystem = new PhysicsStepSystem(physicsWorld, 10);
        this.transformSyncSystem = new TransformSyncSystem(20);
        this.threatDetectionSystem = new ThreatDetectionSystem(24);
        this.behaviorTreeSystem = new BehaviorTreeSystem(26);
        this.agentControlSystem = new AgentControlSystem(30);
        this.dayNightSystem = new DayNightSystem(40);
        this.destroySystem = new DestroySystem(physicsWorld, 100);

        engine.addSystem(physicsStepSystem);
        engine.addSystem(transformSyncSystem);
        engine.addSystem(threatDetectionSystem);
        engine.addSystem(behaviorTreeSystem);
        engine.addSystem(agentControlSystem);
        engine.addSystem(dayNightSystem);
        engine.addSystem(destroySystem);
    }

    public void update(float deltaTime) {
        engine.update(deltaTime);
    }

    public Engine getEngine() {
        return engine;
    }

    public World getPhysicsWorld() {
        return physicsWorld;
    }

    public DayNightSystem getDayNightSystem() {
        return dayNightSystem;
    }

    public PhysicsStepSystem getPhysicsStepSystem() {
        return physicsStepSystem;
    }

    public Entity createEntity() {
        Entity entity = engine.createEntity();
        engine.addEntity(entity);
        return entity;
    }

    /**
     * Marks an entity for safe deferred removal outside of Box2D world.step().
     */
    public void destroyEntity(Entity entity) {
        if (entity != null && entity.getComponent(DestroyComponent.class) == null) {
            entity.add(new DestroyComponent());
        }
    }

    public void dispose() {
        engine.removeAllEntities();
        if (ownsPhysicsWorld && physicsWorld != null) {
            physicsWorld.dispose();
        }
    }
}
