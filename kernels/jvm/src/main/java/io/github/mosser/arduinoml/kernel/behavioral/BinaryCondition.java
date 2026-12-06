package io.github.mosser.arduinoml.kernel.behavioral;

import io.github.mosser.arduinoml.kernel.structural.Sensor;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Binary composition of two conditions. E.g. `(a is HIGH) and (b is LOW)`.
 */
public class BinaryCondition extends Condition {

        /** Logical operator used in the condition. */
        public enum Op {
                AND, OR
        }

        private Condition left;
        private Op op;
        private Condition right;

        public BinaryCondition() {
        }

        public BinaryCondition(Condition left, Op op, Condition right) {
                this.left = left;
                this.op = op;
                this.right = right;
        }

        public Condition getLeft() {
                return left;
        }

        public void setLeft(Condition left) {
                this.left = left;
        }

        public Op getOp() {
                return op;
        }

        public void setOp(Op op) {
                this.op = op;
        }

        public Condition getRight() {
                return right;
        }

        public void setRight(Condition right) {
                this.right = right;
        }

        @Override
        public List<Sensor> sensors() {
                List<Sensor> out = new ArrayList<Sensor>();
                for (Sensor sensor : collect(left)) {
                        if (!out.contains(sensor))
                                out.add(sensor);
                }
                for (Sensor sensor : collect(right)) {
                        if (!out.contains(sensor))
                                out.add(sensor);
                }
                return out;
        }

        private static List<Sensor> collect(Condition condition) {
                if (condition == null)
                        return Collections.<Sensor>emptyList();
                return condition.sensors();
        }
}
