package com.rebelo.messgame.ecs.components;

import com.badlogic.ashley.core.Component;
import com.badlogic.gdx.graphics.g2d.Sprite;

/**
 * Client-only render component. Never added or processed in headless mode.
 */
public class SpriteRenderComponent implements Component {
    public static final int LAYER_PROP = 0;
    public static final int LAYER_PROJECTILE = 1;
    public static final int LAYER_AGENT = 2;

    public Sprite sprite;
    public int layer = LAYER_AGENT;
    public boolean visible = true;

    public SpriteRenderComponent() {}

    public SpriteRenderComponent(Sprite sprite, int layer) {
        this.sprite = sprite;
        this.layer = layer;
    }
}
