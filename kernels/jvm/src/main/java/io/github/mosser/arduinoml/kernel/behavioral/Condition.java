package io.github.mosser.arduinoml.kernel.behavioral;

import io.github.mosser.arduinoml.kernel.structural.Sensor;
import java.util.List;

/**
 * Boolean condition over the state of sensors, used by a condition transition.
 *
 * The condition is a tree:
 *   - {@link OneCondition}: a single sensor is at a given signal
 *   - {@link NotCondition}: negates another condition
 *   - {@link BinaryCondition}: composition of two conditions
 */
public abstract class Condition {

        protected Condition() {
        }

        /** All sensors occurring in the condition, in first-occurrence order (no duplicates). */
        public abstract List<Sensor> sensors();
}
