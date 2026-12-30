package com.rebelo.messgame.ai.ecs;

import com.badlogic.ashley.core.Entity;
import com.badlogic.gdx.ai.btree.LeafTask;
import com.badlogic.gdx.ai.btree.Task;
import com.rebelo.messgame.ecs.components.Mappers;
import com.rebelo.messgame.ecs.components.NeedsComponent;

public class IsThirstyEcsCondition extends LeafTask<Entity> {
    @Override
    public Status execute() {
        NeedsComponent needs = Mappers.needs.get(getObject());
        return (needs != null && needs.isThirsty()) ? Status.SUCCEEDED : Status.FAILED;
    }

    @Override
    protected Task<Entity> copyTo(Task<Entity> task) {
        return task;
    }
}
