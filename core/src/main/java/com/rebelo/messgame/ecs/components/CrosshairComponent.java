package com.rebelo.messgame.ecs.components;

import com.badlogic.ashley.core.Component;
import com.badlogic.gdx.graphics.g2d.Sprite;

/**
 * Client-only aim crosshair sprite drawn for agents that expose a target location.
 */
public class CrosshairComponent implements Component {
    public Sprite sprite;

    public CrosshairComponent() {}

    public CrosshairComponent(Sprite sprite) {
        this.sprite = sprite;
    }
}
