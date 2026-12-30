package com.rebelo.messgame.ai.ecs;

import com.badlogic.ashley.core.Entity;
import com.badlogic.gdx.ai.btree.LeafTask;
import com.badlogic.gdx.ai.btree.Task;
import com.rebelo.messgame.ecs.components.Mappers;
import com.rebelo.messgame.ecs.components.NeedsComponent;

/**
 * Succeeds while the agent perceives an active threat / provocation.
 */
public class IsProvokedCondition extends LeafTask<Entity> {
    @Override
    public Status execute() {
        NeedsComponent needs = Mappers.needs.get(getObject());
        if (needs != null && needs.isAggressorNearby() && !Mappers.enlightened.has(getObject())) {
            return Status.SUCCEEDED;
        }
        return Status.FAILED;
    }

    @Override
    protected Task<Entity> copyTo(Task<Entity> task) {
        return task;
    }
}
