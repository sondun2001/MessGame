package com.rebelo.messgame.ecs.systems;

import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.systems.IteratingSystem;
import com.rebelo.messgame.ecs.components.AgentComponent;
import com.rebelo.messgame.ecs.components.Mappers;

/**
 * Headless-safe system that drives autonomous and player-controlled agents via Ashley.
 */
public class AgentControlSystem extends IteratingSystem {
    public AgentControlSystem(int priority) {
        super(Family.all(AgentComponent.class).get(), priority);
    }

    @Override
    protected void processEntity(Entity entity, float deltaTime) {
        AgentComponent ac = Mappers.agent.get(entity);
        if (ac.agent != null) {
            ac.agent.update(deltaTime);
        }
    }
}
