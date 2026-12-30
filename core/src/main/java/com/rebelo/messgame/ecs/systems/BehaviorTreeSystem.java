package com.rebelo.messgame.ecs.systems;

import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.systems.IteratingSystem;
import com.rebelo.messgame.ecs.components.BehaviorTreeComponent;
import com.rebelo.messgame.ecs.components.Mappers;

/**
 * Headless-safe system that steps gdx-ai BehaviorTrees attached to ECS entities.
 */
public class BehaviorTreeSystem extends IteratingSystem {
    public BehaviorTreeSystem(int priority) {
        super(Family.all(BehaviorTreeComponent.class).get(), priority);
    }

    @Override
    protected void processEntity(Entity entity, float deltaTime) {
        BehaviorTreeComponent btc = Mappers.behaviorTree.get(entity);
        if (btc.tree != null) {
            btc.tree.step();
        }
    }
}
