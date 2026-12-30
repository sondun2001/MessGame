package com.rebelo.messgame.ecs.systems;

import box2dLight.RayHandler;
import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.utils.ImmutableArray;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.math.Matrix4;
import com.rebelo.messgame.MessGame;
import com.rebelo.messgame.ecs.components.LightComponent;
import com.rebelo.messgame.ecs.components.Mappers;

/**
 * Client-only system managing RayHandler rendering and dynamic LightComponent toggling
 * based on DayNightSystem's ambient light level.
 */
public class LightingSystem extends EntitySystem {
    private static final float LIGHT_ON_THRESHOLD = 0.36f;

    private final RayHandler rayHandler;
    private final OrthographicCamera camera;
    private final DayNightSystem dayNightSystem;
    private ImmutableArray<Entity> lights;

    public LightingSystem(RayHandler rayHandler, OrthographicCamera camera, DayNightSystem dayNightSystem, int priority) {
        super(priority);
        this.rayHandler = rayHandler;
        this.camera = camera;
        this.dayNightSystem = dayNightSystem;
    }

    @Override
    public void addedToEngine(Engine engine) {
        lights = engine.getEntitiesFor(Family.all(LightComponent.class).get());
    }

    public void updateLightsForAmbient() {
        if (lights == null || dayNightSystem == null) return;
        boolean lightsOn = dayNightSystem.getAmbientLight() < LIGHT_ON_THRESHOLD;
        for (int i = 0; i < lights.size(); i++) {
            LightComponent lc = Mappers.light.get(lights.get(i));
            if (lc.light != null) {
                lc.light.setActive(lightsOn);
            }
        }
    }

    public void render(Matrix4 lightMatrix) {
        if (rayHandler == null || camera == null) return;
        updateLightsForAmbient();
        float camWidthMeters = (camera.viewportWidth * camera.zoom) / MessGame.PIXELS_PER_METER;
        float camHeightMeters = (camera.viewportHeight * camera.zoom) / MessGame.PIXELS_PER_METER;
        float camXMeters = camera.position.x / MessGame.PIXELS_PER_METER;
        float camYMeters = camera.position.y / MessGame.PIXELS_PER_METER;
        rayHandler.setCombinedMatrix(lightMatrix, camXMeters, camYMeters, camWidthMeters, camHeightMeters);
        rayHandler.updateAndRender();
    }

    @Override
    public void update(float deltaTime) {
        // Explicit rendering is invoked by MessMap with the meter-space light matrix.
    }
}
