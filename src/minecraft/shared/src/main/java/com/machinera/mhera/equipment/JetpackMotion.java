package com.machinera.mhera.equipment;

import net.minecraft.world.phys.Vec3;

/** Flight in blocks per tick. Only the jet mode controls the horizontal components. */
final class JetpackMotion {
    static final double LIMIT = 36.0 / 20;
    private static final double THRUST = LIMIT / 60;
    private static final double BRAKE = LIMIT / 30;

    private JetpackMotion() {}

    static Vec3 vertical(Vec3 velocity, double y) {
        return new Vec3(velocity.x, y, velocity.z);
    }

    static Vec3 jet(Vec3 velocity, Vec3 look, boolean powered, boolean reverse, boolean launching) {
        double speed = velocity.length();
        if (reverse) return speed <= BRAKE ? Vec3.ZERO : velocity.scale((speed - BRAKE) / speed);
        if (powered) {
            // Thrust follows the pilot. Gently bend the existing momentum rather than
            // snapping a 36 block/s trajectory to a new camera direction in one tick.
            Vec3 steered = velocity.scale(.92).add(look.scale(.08 * speed + THRUST));
            if (launching) steered = vertical(steered, Math.max(.34, steered.y));
            return limit(steered);
        }

        // A shallow glide trades height for airspeed. Pitching up converts speed back
        // to lift. No thrust is available in a stall or while gliding uphill.
        double horizontal = velocity.horizontalDistance();
        double facing = look.horizontalDistance();
        double y = velocity.y - .08 + .06 * facing * facing;
        double x = velocity.x, z = velocity.z;
        if (facing > 1e-6) {
            double dx = look.x / facing, dz = look.z / facing;
            if (y < 0) {
                double dive = -y * .1 * facing * facing;
                y += dive;
                x += dx * dive;
                z += dz * dive;
            }
            if (look.y > 0 && horizontal > 1e-6) {
                double lift = horizontal * look.y * .04;
                y += lift * 3.2;
                x -= velocity.x / horizontal * lift;
                z -= velocity.z / horizontal * lift;
            }
            x += (dx * horizontal - x) * .1;
            z += (dz * horizontal - z) * .1;
        }
        return limit(new Vec3(x * .99, y * .98, z * .99));
    }

    private static Vec3 limit(Vec3 v) {
        return v.lengthSqr() > LIMIT * LIMIT ? v.normalize().scale(LIMIT) : v;
    }

    static float impact(double speed) {
        return (float) Math.max(0, (speed - .5) * 10);
    }
}
