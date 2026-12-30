package com.rebelo.messgame.ecs.systems;

import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.gdx.physics.box2d.World;
import com.rebelo.messgame.services.ProjectileFactory;

/**
 * Headless-safe fixed-timestep Box2D physics simulation system.
 */
public class PhysicsStepSystem extends EntitySystem {
    public static final float PHYSICS_STEP = 1f / 60f;
    public static final int VELOCITY_ITERATIONS = 6;
    public static final int POSITION_ITERATIONS = 3;
    private static final float MAX_FRAME_TIME = 0.25f;

    private final World physicsWorld;
    private float accumulator = 0f;

    public PhysicsStepSystem(World physicsWorld, int priority) {
        super(priority);
        this.physicsWorld = physicsWorld;
    }

    @Override
    public void update(float deltaTime) {
        float clamped = Math.min(Math.max(deltaTime, 0f), MAX_FRAME_TIME);
        accumulator += clamped;

        while (accumulator >= PHYSICS_STEP) {
            ProjectileFactory.getInstance().update(PHYSICS_STEP);
            physicsWorld.step(PHYSICS_STEP, VELOCITY_ITERATIONS, POSITION_ITERATIONS);
            accumulator -= PHYSICS_STEP;
        }
    }

    public float getAccumulator() {
        return accumulator;
    }
}
