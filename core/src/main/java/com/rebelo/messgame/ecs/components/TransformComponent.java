package com.rebelo.messgame.ecs.components;

import com.badlogic.ashley.core.Component;
import com.badlogic.gdx.math.Vector2;

/**
 * Pure simulation transform in Box2D world-space (meters, radians).
 * Headless-safe: no rendering dependencies.
 */
public class TransformComponent implements Component {
    public final Vector2 position = new Vector2();
    public float rotationRad = 0f;
    public float boundingRadius = 0.25f;

    public TransformComponent() {}

    public TransformComponent(float x, float y, float rotationRad, float boundingRadius) {
        this.position.set(x, y);
        this.rotationRad = rotationRad;
        this.boundingRadius = boundingRadius;
    }
}
