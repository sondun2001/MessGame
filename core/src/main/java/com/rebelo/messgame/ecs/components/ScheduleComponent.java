package com.rebelo.messgame.ecs.components;

import com.badlogic.ashley.core.Component;

/**
 * User-configurable 24-hour daily schedule (one high-level Activity per hour).
 * Survival behaviors and mandatory constraints always override scheduled tasks.
 * Headless-safe.
 */
public class ScheduleComponent implements Component {
    public enum Activity {
        IDLE,
        WORK,
        EAT,
        SLEEP,
        MEDITATE,
        STUDY,
        SOCIALIZE,
        LEISURE,
        SHOP
    }

    public final Activity[] hourlyPlan = new Activity[24];

    public ScheduleComponent() {
        for (int i = 0; i < 24; i++) {
            hourlyPlan[i] = Activity.IDLE;
        }
        // Sensible default daily routine
        for (int i = 0; i <= 6; i++) hourlyPlan[i] = Activity.SLEEP;
        hourlyPlan[7] = Activity.EAT;
        for (int i = 8; i <= 11; i++) hourlyPlan[i] = Activity.WORK;
        hourlyPlan[12] = Activity.EAT;
        for (int i = 13; i <= 16; i++) hourlyPlan[i] = Activity.WORK;
        hourlyPlan[17] = Activity.MEDITATE;
        hourlyPlan[18] = Activity.EAT;
        hourlyPlan[19] = Activity.SOCIALIZE;
        hourlyPlan[20] = Activity.LEISURE;
        hourlyPlan[21] = Activity.STUDY;
        hourlyPlan[22] = Activity.MEDITATE;
        hourlyPlan[23] = Activity.SLEEP;
    }

    public Activity getActivityForHour(int hour) {
        int wrapped = ((hour % 24) + 24) % 24;
        return hourlyPlan[wrapped];
    }

    public void setActivityForHour(int hour, Activity activity) {
        int wrapped = ((hour % 24) + 24) % 24;
        hourlyPlan[wrapped] = activity != null ? activity : Activity.IDLE;
    }
}
