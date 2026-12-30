package com.rebelo.messgame.entities;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.Sprite;

/**
 * Lightweight top-down placeholder entity for parked vehicles and role-specific
 * stationary NPC agents until full 3D modeled/animated versions are introduced.
 */
public class MapProp {
    public final String kind;
    public final Sprite sprite;
    public float x;
    public float y;
    public float rotationDeg;

    public MapProp(String kind, Sprite sprite, float centerX, float centerY, float rotationDeg) {
        this.kind = kind;
        this.sprite = sprite;
        this.x = centerX;
        this.y = centerY;
        this.rotationDeg = rotationDeg;
        if (this.sprite != null) {
            this.sprite.setOriginCenter();
        }
    }

    public void draw(Batch batch) {
        if (sprite == null) return;
        float w = sprite.getRegionWidth();
        float h = sprite.getRegionHeight();
        sprite.setBounds(x - w * 0.5f, y - h * 0.5f, w, h);
        sprite.setRotation(rotationDeg);
        sprite.draw(batch);
    }
}
