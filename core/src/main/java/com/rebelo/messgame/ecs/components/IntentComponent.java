package com.rebelo.messgame.ecs.components;

import com.badlogic.ashley.core.Component;
import com.badlogic.gdx.math.Vector2;

/**
 * Decoupled agent intent (movement, aim, hand actions).
 * Written by InputSystem (player), Gamepad, AI/BehaviorTree, or Network.
 * Headless-safe.
 */
public class IntentComponent implements Component {
    public enum Source {
        PLAYER,
        GAMEPAD,
        AI,
        NETWORK
    }

    public Source source = Source.AI;
    public final Vector2 move = new Vector2();
    public final Vector2 aimWorld = new Vector2();
    public boolean hasAim = false;
    public boolean turbo = false;
    public boolean useRightHand = false;
    public boolean useLeftHand = false;

    public void clearActions() {
        move.setZero();
        hasAim = false;
        turbo = false;
        useRightHand = false;
        useLeftHand = false;
    }
}
