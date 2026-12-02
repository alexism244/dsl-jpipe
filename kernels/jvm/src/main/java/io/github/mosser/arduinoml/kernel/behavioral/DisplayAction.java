package io.github.mosser.arduinoml.kernel.behavioral;

import io.github.mosser.arduinoml.kernel.structural.Actuator;
import io.github.mosser.arduinoml.kernel.structural.Brick;
import io.github.mosser.arduinoml.kernel.structural.LCD;

/**
 * Display action: prints a text on an LCD screen.
 *
 * When the optional brick is set, its state (ON/OFF) is displayed at the right
 * of the text: the screen shows `text` + "ON" when the brick is high and
 * `text` + "OFF" otherwise. Only sensors and actuators are supported as bricks.
 */
public class DisplayAction extends Action {

        private LCD lcd;
        private String text;
        private Brick brick;

        public DisplayAction() {
                super();
        }

        public DisplayAction(LCD lcd, String text, Brick brick) {
                super();
                this.lcd = lcd;
                this.text = text;
                this.brick = brick;
        }

        public LCD getLcd() {
                return lcd;
        }

        public void setLcd(LCD lcd) {
                this.lcd = lcd;
        }

        public String getText() {
                return text;
        }

        public void setText(String text) {
                this.text = text;
        }

        public Brick getBrick() {
                return brick;
        }

        /** Name of the brick displayed. May be {@code null}. */
        public Brick getDisplayedBrick() {
                return brick;
        }

        public void setBrick(Brick brick) {
                this.brick = brick;
        }

        @Override
        public void accept(io.github.mosser.arduinoml.kernel.generator.Visitor visitor) {
                visitor.visit(this);
        }

        /** The pin of the displayed brick, or {@code -1} when the brick cannot be displayed. */
        public int displayedPin() {
                if (brick instanceof Actuator)
                        return brick.getPin();
                if (brick instanceof io.github.mosser.arduinoml.kernel.structural.Sensor)
                        return brick.getPin();
                return -1;
        }
}
