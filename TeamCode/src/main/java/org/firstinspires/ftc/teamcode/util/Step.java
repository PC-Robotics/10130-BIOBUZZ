package org.firstinspires.ftc.teamcode.util;

import org.firstinspires.ftc.teamcode.Tuned;

import java.util.ArrayList;
import java.util.List;

/** One step of an Auto that you recorded with CJ Auto Maker: a place, and what to do there. */
public class Step {

    public enum Action {
        THROUGH,    // drive through here without stopping
        PICK_UP,    // drive here slowly with the intake on
        SHOOT       // stop here and shoot
    }

    public final Spot spot;
    public final Action action;

    public Step(Spot spot, Action action) {
        this.spot = spot;
        this.action = action;
    }

    /** The recorded Auto. */
    public static List<Step> loadRoute() {
        List<Step> route = new ArrayList<>();
        for (double[] row : Tuned.ROUTE) {
            Spot spot = new Spot(row[0], row[1], row[2]);
            route.add(new Step(spot, Action.values()[(int) row[3]]));
        }
        return route;
    }

    /** Puts it in Tuned as rows of {x, y, heading, action}. */
    public static void saveRoute(List<Step> route) {
        double[][] rows = new double[route.size()][];
        for (int i = 0; i < rows.length; i++) {
            Spot spot = route.get(i).spot;
            Action action = route.get(i).action;
            rows[i] = new double[]{spot.x, spot.y, spot.heading, action.ordinal()};
        }
        Tuned.ROUTE = rows;
        SavedTuning.save();
    }
}
