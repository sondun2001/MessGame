package com.rebelo.messgame.ecs.systems;

import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.systems.IteratingSystem;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.math.Vector3;
import com.rebelo.messgame.MessGame;
import com.rebelo.messgame.ecs.components.IntentComponent;
import com.rebelo.messgame.ecs.components.Mappers;

/**
 * Client-only system that reads keyboard/mouse input and writes IntentComponent
 * for the local player entity (IntentComponent.Source.PLAYER).
 */
public class InputSystem extends IteratingSystem {
    private final OrthographicCamera camera;
    private final Vector3 mouseWorld = new Vector3();

    public InputSystem(OrthographicCamera camera, int priority) {
        super(Family.all(IntentComponent.class).get(), priority);
        this.camera = camera;
    }

    @Override
    protected void processEntity(Entity entity, float deltaTime) {
        IntentComponent intent = Mappers.intent.get(entity);
        if (intent.source != IntentComponent.Source.PLAYER || camera == null) {
            return;
        }

        float moveX = 0f;
        float moveY = 0f;
        if (Gdx.input.isKeyPressed(Input.Keys.D)) moveX += 1f;
        if (Gdx.input.isKeyPressed(Input.Keys.A)) moveX -= 1f;
        if (Gdx.input.isKeyPressed(Input.Keys.W)) moveY += 1f;
        if (Gdx.input.isKeyPressed(Input.Keys.S)) moveY -= 1f;

        intent.move.set(moveX, moveY);
        if (intent.move.len2() > 1f) {
            intent.move.nor();
        }

        intent.turbo = Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT)
                || Gdx.input.isKeyPressed(Input.Keys.SHIFT_RIGHT);

        camera.unproject(mouseWorld.set(Gdx.input.getX(), Gdx.input.getY(), 0f));
        intent.aimWorld.set(mouseWorld.x / MessGame.PIXELS_PER_METER, mouseWorld.y / MessGame.PIXELS_PER_METER);
        intent.hasAim = true;

        intent.useRightHand = Gdx.input.isButtonPressed(Input.Buttons.LEFT);
    }
}
