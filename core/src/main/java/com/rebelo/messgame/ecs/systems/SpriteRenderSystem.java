package com.rebelo.messgame.ecs.systems;

import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.utils.ImmutableArray;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.Sprite;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.rebelo.messgame.MessGame;
import com.rebelo.messgame.ecs.components.AgentComponent;
import com.rebelo.messgame.ecs.components.CrosshairComponent;
import com.rebelo.messgame.ecs.components.EnlightenedComponent;
import com.rebelo.messgame.ecs.components.Mappers;
import com.rebelo.messgame.ecs.components.SpriteRenderComponent;
import com.rebelo.messgame.ecs.components.TransformComponent;

/**
 * Client-only Ashley render system for layered sprites (props, projectiles, agents),
 * subtle Enlightenment auras, and agent crosshairs. Never registered in headless servers.
 */
public class SpriteRenderSystem extends EntitySystem {
    private final Batch batch;
    private ImmutableArray<Entity> renderables;
    private ImmutableArray<Entity> crosshairs;
    private ImmutableArray<Entity> enlightenedAgents;

    private Texture auraTexture;
    private final Color prevColor = new Color();

    public SpriteRenderSystem(Batch batch, int priority) {
        super(priority);
        this.batch = batch;
        this.auraTexture = createSoftAuraTexture(96);
    }

    private Texture createSoftAuraTexture(int size) {
        Pixmap pm = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        float center = (size - 1) * 0.5f;
        float radius = size * 0.5f;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                float dx = (x - center) / radius;
                float dy = (y - center) / radius;
                float dist = (float) Math.sqrt(dx * dx + dy * dy);
                if (dist <= 1f) {
                    float alpha = (1f - dist) * (1f - dist) * 0.65f;
                    // Soft warm gold-white center fading to serene cyan-gold rim
                    float r = MathUtils.lerp(1.0f, 0.55f, dist);
                    float g = MathUtils.lerp(0.95f, 0.92f, dist);
                    float b = MathUtils.lerp(0.72f, 0.98f, dist);
                    pm.setColor(r, g, b, alpha);
                    pm.drawPixel(x, y);
                }
            }
        }
        Texture tex = new Texture(pm);
        tex.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        pm.dispose();
        return tex;
    }

    @Override
    public void addedToEngine(Engine engine) {
        renderables = engine.getEntitiesFor(Family.all(TransformComponent.class, SpriteRenderComponent.class).get());
        crosshairs = engine.getEntitiesFor(Family.all(AgentComponent.class, CrosshairComponent.class).get());
        enlightenedAgents = engine.getEntitiesFor(Family.all(TransformComponent.class, EnlightenedComponent.class).get());
    }

    /**
     * Draws a serene, gently pulsing aura around Enlightened agents.
     * Must be called inside batch.begin()/end() before rendering LAYER_AGENT.
     */
    public void renderEnlightenedAuras(float deltaTime) {
        if (enlightenedAgents == null || auraTexture == null) return;
        prevColor.set(batch.getColor());
        for (int i = 0; i < enlightenedAgents.size(); i++) {
            Entity entity = enlightenedAgents.get(i);
            TransformComponent tc = Mappers.transform.get(entity);
            EnlightenedComponent ec = Mappers.enlightened.get(entity);
            ec.pulsePhase += deltaTime * 2.0f;
            float pulse = 0.90f + 0.12f * MathUtils.sin(ec.pulsePhase);
            float alpha = MathUtils.clamp(ec.auraStrength * (0.65f + 0.2f * MathUtils.sin(ec.pulsePhase)), 0.15f, 0.9f);
            float size = 86f * pulse;

            batch.setColor(1f, 0.98f, 0.88f, alpha);
            batch.draw(auraTexture,
                tc.position.x * MessGame.PIXELS_PER_METER - size * 0.5f,
                tc.position.y * MessGame.PIXELS_PER_METER - size * 0.5f,
                size, size);
        }
        batch.setColor(prevColor);
    }

    /**
     * Draws all ECS sprites in layer order. Must be called inside batch.begin()/end().
     */
    public void renderLayer(int layer) {
        if (renderables == null) return;
        for (int i = 0; i < renderables.size(); i++) {
            Entity entity = renderables.get(i);
            SpriteRenderComponent rc = Mappers.spriteRender.get(entity);
            if (!rc.visible || rc.sprite == null || rc.layer != layer) continue;

            TransformComponent tc = Mappers.transform.get(entity);
            Sprite sprite = rc.sprite;
            float ox = sprite.getRegionWidth() * 0.5f;
            float oy = sprite.getRegionHeight() * 0.5f;
            sprite.setOriginCenter();
            sprite.setPosition(tc.position.x * MessGame.PIXELS_PER_METER - ox, tc.position.y * MessGame.PIXELS_PER_METER - oy);
            sprite.setRotation(tc.rotationRad * MathUtils.radiansToDegrees);
            sprite.draw(batch);
        }
    }

    /**
     * Draws aim crosshairs for agents that currently have a target location.
     * Must be called inside batch.begin()/end().
     */
    public void renderCrosshairs() {
        if (crosshairs == null) return;
        for (int i = 0; i < crosshairs.size(); i++) {
            Entity entity = crosshairs.get(i);
            AgentComponent ac = Mappers.agent.get(entity);
            CrosshairComponent cc = Mappers.crosshair.get(entity);
            if (ac.agent == null || cc.sprite == null) continue;

            Vector2 target = ac.agent.getTargetLocation();
            if (target == null || target.isZero()) continue;

            Sprite sprite = cc.sprite;
            float ox = sprite.getRegionWidth() * 0.5f;
            float oy = sprite.getRegionHeight() * 0.5f;
            float rotationDeg = ac.agent.getBody().getAngle() * MathUtils.radiansToDegrees;
            sprite.setPosition(target.x * MessGame.PIXELS_PER_METER - ox, target.y * MessGame.PIXELS_PER_METER - oy);
            sprite.setRotation(rotationDeg);
            sprite.draw(batch);
        }
    }

    @Override
    public void update(float deltaTime) {
        // Explicit rendering is invoked by MessMap inside its SpriteBatch pass.
    }

    public void dispose() {
        if (auraTexture != null) {
            auraTexture.dispose();
            auraTexture = null;
        }
    }
}
