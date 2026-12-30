package com.rebelo.messgame.ecs.components;

import com.badlogic.ashley.core.Component;
import com.badlogic.gdx.physics.box2d.Body;

/**
 * Holds a reference to an entity's Box2D physics body.
 * Headless-safe. Destroyed safely outside world.step() via DestroyComponent.
 */
public class PhysicsBodyComponent implements Component {
    public Body body;

    public PhysicsBodyComponent() {}

    public PhysicsBodyComponent(Body body) {
        this.body = body;
    }
}
