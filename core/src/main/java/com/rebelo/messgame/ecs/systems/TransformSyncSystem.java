package com.rebelo.messgame.ecs.systems;

import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.systems.IteratingSystem;
import com.badlogic.gdx.math.Vector2;
import com.rebelo.messgame.ecs.components.Mappers;
import com.rebelo.messgame.ecs.components.PhysicsBodyComponent;
import com.rebelo.messgame.ecs.components.TransformComponent;

/**
 * Headless-safe system that syncs Box2D Body position & angle into TransformComponent.
 * Keeps downstream simulation and client render systems decoupled from Box2D.
 */
public class TransformSyncSystem extends IteratingSystem {
    public TransformSyncSystem(int priority) {
        super(Family.all(TransformComponent.class, PhysicsBodyComponent.class).get(), priority);
    }

    @Override
    protected void processEntity(Entity entity, float deltaTime) {
        PhysicsBodyComponent phys = Mappers.physicsBody.get(entity);
        if (phys.body == null) return;

        TransformComponent transform = Mappers.transform.get(entity);
        Vector2 pos = phys.body.getPosition();
        transform.position.set(pos.x, pos.y);
        transform.rotationRad = phys.body.getAngle();
    }
}
