package io.github.mosser.arduinoml.kernel.behavioral;

import io.github.mosser.arduinoml.kernel.structural.Sensor;
import java.util.List;

/**
 * Negation of another condition. E.g. `not (button1 is HIGH)`.
 */
public class NotCondition extends Condition {

        private Condition condition;

        public NotCondition() {
        }

        public NotCondition(Condition condition) {
                this.condition = condition;
        }

        public Condition getCondition() {
                return condition;
        }

        public void setCondition(Condition condition) {
                this.condition = condition;
        }

        @Override
        public List<Sensor> sensors() {
                return condition == null ? java.util.Collections.<Sensor>emptyList() : condition.sensors();
        }
}
