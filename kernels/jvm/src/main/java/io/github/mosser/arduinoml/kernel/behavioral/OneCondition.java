package io.github.mosser.arduinoml.kernel.behavioral;

import io.github.mosser.arduinoml.kernel.structural.Sensor;
import io.github.mosser.arduinoml.kernel.structural.SIGNAL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Primitive condition: a single sensor is at the given signal.
 * E.g. `button is HIGH`.
 */
public class OneCondition extends Condition {

        private Sensor sensor;
        private SIGNAL value;

        public OneCondition() {
        }

        public OneCondition(Sensor sensor, SIGNAL value) {
                this.sensor = sensor;
                this.value = value;
        }

        public Sensor getSensor() {
                return sensor;
        }

        public void setSensor(Sensor sensor) {
                this.sensor = sensor;
        }

        public SIGNAL getValue() {
                return value;
        }

        public void setValue(SIGNAL value) {
                this.value = value;
        }

        @Override
        public List<Sensor> sensors() {
                List<Sensor> out = new ArrayList<Sensor>();
                if (sensor != null)
                        out.add(sensor);
                return out;
        }
}
