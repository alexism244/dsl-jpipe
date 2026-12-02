package io.github.mosser.arduinoml.kernel.structural;

import io.github.mosser.arduinoml.kernel.generator.Visitor;

/**
 * Generic LCD brick on an Electronic Bricks chassis (16x2 characters).
 *
 * The LCD bus is a hardware connector on the chassis: bus 1 is wired to pins
 * 2-8 (blocked: 8 and 9) and bus 2 is wired to pins 10-16 (blocked: 10-12).
 */
public class LCD extends Brick {

        /** Width of the LCD screen, in characters. */
        public static final int LCD_COLUMNS = 16;
        /** Height of the LCD screen, in rows. */
        public static final int LCD_ROWS = 2;
        /** Width of an ON/OFF state appended to a displayed brick. */
        public static final int BRICK_STATE_WIDTH = 3;

        private static final int[] BUS_1_PINS = { 2, 3, 4, 5, 6, 7, 8 };
        private static final int[] BUS_2_PINS = { 10, 11, 12, 13, 14, 15, 16 };
        private static final int[] BUS_1_BLOCKED = { 8, 9 };
        private static final int[] BUS_2_BLOCKED = { 10, 11, 12 };

        private int bus;

        public LCD() {
                super();
        }

        public int getBus() {
                return bus;
        }

        public void setBus(int bus) {
                this.bus = bus;
        }

        /** Number of bus index, e.g. 1 or 2. */
        public boolean isValidBus() {
                return bus == 1 || bus == 2;
        }

        /** Pins used by the given bus, or an empty array if the bus is invalid. */
        public static int[] busPins(int bus) {
                if (bus == 1)
                        return BUS_1_PINS;
                if (bus == 2)
                        return BUS_2_PINS;
                return new int[0];
        }

        /** Digital pins reserved by the given bus (not available for other bricks). */
        public static int[] blockedPins(int bus) {
                if (bus == 1)
                        return BUS_1_BLOCKED;
                if (bus == 2)
                        return BUS_2_BLOCKED;
                return new int[0];
        }

        @Override
        public void accept(Visitor visitor) {
                visitor.visit(this);
        }
}
