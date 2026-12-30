package com.rebelo.messgame.ecs.systems;

import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer;

/**
 * Client-only system wrapping TiledMap rendering.
 */
public class TileMapRenderSystem extends EntitySystem {
    private final OrthogonalTiledMapRenderer renderer;
    private final OrthographicCamera camera;

    public TileMapRenderSystem(OrthogonalTiledMapRenderer renderer, OrthographicCamera camera, int priority) {
        super(priority);
        this.renderer = renderer;
        this.camera = camera;
    }

    public void render() {
        if (renderer == null || camera == null) return;
        renderer.setView(camera);
        renderer.render();
    }

    @Override
    public void update(float deltaTime) {
        // Explicit render called by MessMap before SpriteRenderSystem.
    }
}
