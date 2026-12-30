package com.rebelo.messgame.ecs.systems;

import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.utils.ImmutableArray;
import com.badlogic.gdx.physics.box2d.World;
import com.badlogic.gdx.utils.Array;
import com.rebelo.messgame.ecs.components.DestroyComponent;
import com.rebelo.messgame.ecs.components.Mappers;
import com.rebelo.messgame.ecs.components.PhysicsBodyComponent;

/**
 * Safely destroys entities marked with DestroyComponent outside of Box2D world.step().
 */
public class DestroySystem extends EntitySystem {
    private final World physicsWorld;
    private ImmutableArray<Entity> marked;
    private final Array<Entity> buffer = new Array<Entity>();

    public DestroySystem(World physicsWorld, int priority) {
        super(priority);
        this.physicsWorld = physicsWorld;
    }

    @Override
    public void addedToEngine(Engine engine) {
        marked = engine.getEntitiesFor(Family.all(DestroyComponent.class).get());
    }

    @Override
    public void update(float deltaTime) {
        if (marked == null || marked.size() == 0) return;

        buffer.clear();
        for (int i = 0; i < marked.size(); i++) {
            buffer.add(marked.get(i));
        }

        Engine engine = getEngine();
        for (int i = 0; i < buffer.size; i++) {
            Entity entity = buffer.get(i);
            PhysicsBodyComponent phys = Mappers.physicsBody.get(entity);
            if (phys != null && phys.body != null) {
                if (!physicsWorld.isLocked()) {
                    physicsWorld.destroyBody(phys.body);
                }
                phys.body = null;
            }
            engine.removeEntity(entity);
        }
        buffer.clear();
    }
}
