package com.rebelo.messgame.controllers;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.rebelo.messgame.MessGame;
import com.rebelo.messgame.ai.steering.Box2dSteeringEntity;
import com.rebelo.messgame.ai.steering.Box2dSteeringUtils;
import com.rebelo.messgame.entities.HumanAgent;
import com.rebelo.messgame.utils.GamePadSteering;

public class KeyboardAgentController implements IAgentController {

    private static final float ROTATE_EPSILON = 0.01f;
    private static final float STEERING_EPSILON = 0.1f;
    private static final float INPUT_FORCE = 1f;

    private final HumanAgent _humanAgent;
    private final OrthographicCamera _camera;
    private final GamePadSteering<Vector2> _steering;

    private final Vector3 _mouseWorldPos = new Vector3();
    private final Vector2 _aimDirection = new Vector2();
    private final Vector2 _moveDirection = new Vector2();
    private final Vector2 _rotationTarget = new Vector2();

    public KeyboardAgentController(HumanAgent humanAgent, OrthographicCamera camera) {
        _humanAgent = humanAgent;
        _camera = camera;
        _steering = new GamePadSteering<Vector2>(_humanAgent, STEERING_EPSILON);
    }

    @Override
    public void setOwner(Box2dSteeringEntity agent) {
        agent.setSteeringBehavior(_steering);
    }

    @Override
    public void update(float delta) {
        if (_humanAgent == null || _camera == null) {
            return;
        }

        // WASD movement
        float moveX = 0f;
        float moveY = 0f;
        if (Gdx.input.isKeyPressed(Input.Keys.D)) {
            moveX += 1f;
        }
        if (Gdx.input.isKeyPressed(Input.Keys.A)) {
            moveX -= 1f;
        }
        if (Gdx.input.isKeyPressed(Input.Keys.W)) {
            moveY += 1f;
        }
        if (Gdx.input.isKeyPressed(Input.Keys.S)) {
            moveY -= 1f;
        }

        _moveDirection.set(moveX, moveY);
        if (_moveDirection.len2() > 1f) {
            _moveDirection.nor();
        }

        boolean turbo = Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT)
                || Gdx.input.isKeyPressed(Input.Keys.SHIFT_RIGHT);
        _humanAgent.turboEnabled(turbo);
        _steering.setVelocity(_moveDirection.x * INPUT_FORCE, _moveDirection.y * INPUT_FORCE);

        // Aim towards mouse pointer
        _camera.unproject(_mouseWorldPos.set(Gdx.input.getX(), Gdx.input.getY(), 0f));
        float mouseMetersX = _mouseWorldPos.x / MessGame.PIXELS_PER_METER;
        float mouseMetersY = _mouseWorldPos.y / MessGame.PIXELS_PER_METER;

        Vector2 pos = _humanAgent.getPosition();
        _aimDirection.set(mouseMetersX - pos.x, mouseMetersY - pos.y);
        if (!_aimDirection.isZero(ROTATE_EPSILON)) {
            _aimDirection.nor();
            _rotationTarget.set(pos.x + _aimDirection.x, pos.y + _aimDirection.y);
            _humanAgent.getBody().setTransform(pos.x, pos.y, Box2dSteeringUtils.vectorToAngle(_aimDirection));
        } else {
            _rotationTarget.setZero();
        }
        _humanAgent.showTarget(_rotationTarget);

        // Left click uses equipped item (snowballs by default in RIGHT hand)
        if (Gdx.input.isButtonPressed(Input.Buttons.LEFT)) {
            _humanAgent.useHand(HumanAgent.Hand.RIGHT, 1f, delta);
        } else {
            _humanAgent.stopUsingHand(HumanAgent.Hand.RIGHT);
        }
    }

    @Override
    public void destroy() {
    }
}
