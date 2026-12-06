package io.github.mosser.arduinoml.kernel.behavioral;

import io.github.mosser.arduinoml.kernel.generator.Visitor;

/**
 * Transition triggered by a (possibly composed) condition on sensors.
 * E.g. `(button1 is HIGH and button2 is HIGH) => on`.
 */
public class ConditionTransition extends Transition {

        private Condition condition;

        public ConditionTransition() {
        }

        public ConditionTransition(Condition condition) {
                this.condition = condition;
        }

        public Condition getCondition() {
                return condition;
        }

        public void setCondition(Condition condition) {
                this.condition = condition;
        }

        @Override
        public void accept(Visitor visitor) {
                visitor.visit(this);
        }
}
