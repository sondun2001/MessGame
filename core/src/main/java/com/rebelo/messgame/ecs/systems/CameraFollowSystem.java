package com.rebelo.messgame.ecs.systems;

import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.utils.ImmutableArray;
import com.rebelo.messgame.ecs.components.AgentComponent;
import com.rebelo.messgame.ecs.components.CameraTargetComponent;
import com.rebelo.messgame.ecs.components.Mappers;
import com.rebelo.messgame.utils.OrthoCamController;

/**
 * Client-only system that keeps OrthoCamController locked to the entity
 * carrying CameraTargetComponent.
 */
public class CameraFollowSystem extends EntitySystem {
    private final OrthoCamController cameraController;
    private ImmutableArray<Entity> targets;

    public CameraFollowSystem(OrthoCamController cameraController, int priority) {
        super(priority);
        this.cameraController = cameraController;
    }

    @Override
    public void addedToEngine(Engine engine) {
        targets = engine.getEntitiesFor(Family.all(CameraTargetComponent.class, AgentComponent.class).get());
    }

    public void updateCamera() {
        if (cameraController == null) return;
        if (targets != null && targets.size() > 0) {
            AgentComponent ac = Mappers.agent.get(targets.get(0));
            if (ac != null && ac.agent != null && cameraController.getTarget() != ac.agent) {
                cameraController.setTarget(ac.agent);
            }
        }
        cameraController.update();
    }

    @Override
    public void update(float deltaTime) {
        // Explicit call invoked before tilemap render for zero-lag camera framing.
    }
}
