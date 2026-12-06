package io.github.mosser.arduinoml.kernel.generator;

import io.github.mosser.arduinoml.kernel.App;
import io.github.mosser.arduinoml.kernel.behavioral.*;
import io.github.mosser.arduinoml.kernel.structural.*;

import java.util.List;

/**
 * Quick and dirty visitor to support the generation of Wiring code
 */
public class ToWiring extends Visitor<StringBuffer> {
        enum PASS {ONE, TWO}

        public ToWiring() {
                this.result = new StringBuffer();
        }

        private void w(String s) {
                result.append(String.format("%s", s));
        }

        @Override
        public void visit(App app) {
                // first pass: global variables
                context.put("pass", PASS.ONE);
                w("// Wiring code generated from an ArduinoML model\n");
                w(String.format("// Application name: %s\n", app.getName()) + "\n");

                boolean hasLcd = false;
                for (Brick brick : app.getBricks()) {
                        if (brick instanceof LCD) { hasLcd = true; break; }
                }
                if (hasLcd) {
                        w("#include <LiquidCrystal.h>\n\n");
                }

                w("long debounce = 200;\n");
                w("\nenum STATE {");
                String sep = "";
                for (State state : app.getStates()) {
                        w(sep);
                        state.accept(this);
                        sep = ", ";
                }
                w("};\n");
                if (app.getInitial() != null) {
                        w("STATE currentState = " + app.getInitial().getName() + ";\n");
                }
                for (Brick brick : app.getBricks()) {
                        if (brick instanceof LCD)
                                brick.accept(this);
                }
                for (Brick brick : app.getBricks()) {
                        if (!(brick instanceof LCD))
                                brick.accept(this);
                }

                // second pass: setup and loop
                context.put("pass", PASS.TWO);
                w("\nvoid setup(){\n");
                for (Brick brick : app.getBricks()) {
                        brick.accept(this);
                }
                w("}\n");

                w("\nvoid loop() {\n\tswitch(currentState){\n");
                for (State state : app.getStates()) {
                        state.accept(this);
                }
                w("\t}\n}");
        }

        @Override
        public void visit(Actuator actuator) {
                if (context.get("pass") == PASS.ONE) {
                        // actuators don't declare global variables
                        return;
                }
                if (context.get("pass") == PASS.TWO) {
                        w(String.format("  pinMode(%d, OUTPUT); // %s [Actuator]\n", actuator.getPin(), actuator.getName()));
                        return;
                }
        }

        @Override
        public void visit(Sensor sensor) {
                if (context.get("pass") == PASS.ONE) {
                        w(String.format("\nboolean %sBounceGuard = false;\n", sensor.getName()));
                        w(String.format("long %sLastDebounceTime = 0;\n", sensor.getName()));
                        return;
                }
                if (context.get("pass") == PASS.TWO) {
                        w(String.format("  pinMode(%d, INPUT);  // %s [Sensor]\n", sensor.getPin(), sensor.getName()));
                        return;
                }
        }

        @Override
        public void visit(LCD lcd) {
                if (context.get("pass") == PASS.ONE) {
                        w("\nLiquidCrystal " + lcd.getName() + "(" + pins(lcd.getBus()) + "); // bus " + lcd.getBus() + "\n");
                        return;
                }
                if (context.get("pass") == PASS.TWO) {
                        w(String.format("  %s.begin(%d, %d); // %s [LCD]\n", lcd.getName(), LCD.LCD_COLUMNS, LCD.LCD_ROWS, lcd.getName()));
                        return;
                }
        }

        private static String pins(int bus) {
                int[] busPins = LCD.busPins(bus);
                String sep = "";
                StringBuilder sb = new StringBuilder();
                for (int p : busPins) {
                        sb.append(sep).append(p);
                        sep = ", ";
                }
                return sb.toString();
        }

        @Override
        public void visit(State state) {
                if (context.get("pass") == PASS.ONE) {
                        w(state.getName());
                        return;
                }
                if (context.get("pass") == PASS.TWO) {
                        w("\t\tcase " + state.getName() + ":\n");
                        for (Action action : state.getActions()) {
                                action.accept(this);
                        }

                        if (state.getTransition() != null) {
                                state.getTransition().accept(this);
                                w("\t\tbreak;\n");
                        }
                        return;
                }
        }

        @Override
        public void visit(SignalTransition transition) {
                if (context.get("pass") == PASS.ONE) {
                        return;
                }
                if (context.get("pass") == PASS.TWO) {
                        String sensorName = transition.getSensor().getName();
                        w(String.format("\t\t\t%sBounceGuard = millis() - %sLastDebounceTime > debounce;\n",
                                sensorName, sensorName));
                        w(String.format("\t\t\tif( (digitalRead(%d) == %s) && %sBounceGuard) {\n",
                                transition.getSensor().getPin(), transition.getValue(), sensorName));
                        w(String.format("\t\t\t\t%sLastDebounceTime = millis();\n", sensorName));
                        w("\t\t\t\tcurrentState = " + transition.getNext().getName() + ";\n");
                        w("\t\t\t}\n");
                        return;
                }
        }

        @Override
        public void visit(ConditionTransition transition) {
                if (context.get("pass") == PASS.ONE) {
                        return;
                }
                if (context.get("pass") == PASS.TWO) {
                        List<Sensor> sensors = transition.getCondition() == null
                                ? java.util.Collections.<Sensor>emptyList()
                                : transition.getCondition().sensors();
                        for (Sensor sensor : sensors) {
                                w(String.format("\t\t\t%sBounceGuard = millis() - %sLastDebounceTime > debounce;\n",
                                        sensor.getName(), sensor.getName()));
                        }
                        String sep = "";
                        StringBuilder guards = new StringBuilder();
                        for (Sensor sensor : sensors) {
                                guards.append(sep).append(sensor.getName()).append("BounceGuard");
                                sep = " && ";
                        }
                        w(String.format("\t\t\tif( (%s) && %s) {\n",
                                compileCondition(transition.getCondition()), guards));
                        for (Sensor sensor : sensors) {
                                w(String.format("\t\t\t\t%sLastDebounceTime = millis();\n", sensor.getName()));
                        }
                        w("\t\t\t\tcurrentState = " + transition.getNext().getName() + ";\n");
                        w("\t\t\t}\n");
                        return;
                }
        }

        @Override
        public void visit(TimeTransition transition) {
                if (context.get("pass") == PASS.ONE) {
                        return;
                }
                if (context.get("pass") == PASS.TWO) {
                        int delayInMS = transition.getDelay();
                        w(String.format("\t\t\tdelay(%d);\n", delayInMS));
                        w("\t\t\t\tcurrentState = " + transition.getNext().getName() + ";\n");
                        return;
                }
        }

        @Override
        public void visit(Action action) {
                if (context.get("pass") == PASS.ONE) {
                        return;
                }
                if (context.get("pass") == PASS.TWO) {
                        w(String.format("\t\t\tdigitalWrite(%d,%s);\n", action.getActuator().getPin(), action.getValue()));
                        return;
                }
        }

        @Override
        public void visit(DisplayAction action) {
                if (context.get("pass") == PASS.ONE) {
                        return;
                }
                if (context.get("pass") == PASS.TWO) {
                        LCD lcd = action.getLcd();
                        if (lcd == null)
                                return;
                        String text = action.getText() == null ? "" : action.getText();
                        int pin = action.displayedPin();
                        // never split ON/OFF across the two rows: if an ON/OFF
                        // appended to the text would straddle the boundary,
                        // start it on the second row.
                        boolean straddles = text.length() < LCD.LCD_COLUMNS
                                && text.length() + LCD.BRICK_STATE_WIDTH > LCD.LCD_COLUMNS;
                        String prefix = straddles ? pad(text, LCD.LCD_COLUMNS) : text;
                        int screenSize = LCD.LCD_COLUMNS * LCD.LCD_ROWS;
                        String screenOn = pad(pin == -1 ? text : prefix + "ON", screenSize);
                        String screenOff = pad(pin == -1 ? text : prefix + "OFF", screenSize);
                        for (int row = 0; row < LCD.LCD_ROWS; row++) {
                                String lineOn = slice(screenOn, row * LCD.LCD_COLUMNS, (row + 1) * LCD.LCD_COLUMNS);
                                String lineOff = slice(screenOff, row * LCD.LCD_COLUMNS, (row + 1) * LCD.LCD_COLUMNS);
                                String line;
                                if (lineOn.equals(lineOff)) {
                                        line = jsonString(lineOn);
                                } else {
                                        line = "digitalRead(" + pin + ") == HIGH ? " + jsonString(lineOn)
                                                + " : " + jsonString(lineOff);
                                }
                                w(String.format("\t\t\t%s.setCursor(0, %d);\n", lcd.getName(), row));
                                w(String.format("\t\t\t%s.print(%s);\n", lcd.getName(), line));
                        }
                        return;
                }
        }

        // ---- helpers -----------------------------------------------

        private static String pad(String s, int length) {
                if (s.length() >= length)
                        return s;
                StringBuilder sb = new StringBuilder(s);
                while (sb.length() < length)
                        sb.append(' ');
                return sb.toString();
        }

        private static String slice(String s, int from, int to) {
                if (from >= s.length())
                        return "";
                int end = Math.min(to, s.length());
                return s.substring(from, end);
        }

        private static String jsonString(String s) {
                StringBuilder sb = new StringBuilder("\"");
                for (int i = 0; i < s.length(); i++) {
                        char c = s.charAt(i);
                        switch (c) {
                                case '"': sb.append("\\\""); break;
                                case '\\': sb.append("\\\\"); break;
                                case '\n': sb.append("\\n"); break;
                                case '\r': sb.append("\\r"); break;
                                case '\t': sb.append("\\t"); break;
                                case '\b': sb.append("\\b"); break;
                                case '\f': sb.append("\\f"); break;
                                case '\u0085': sb.append("\\u0085"); break;
                                default:
                                        if (c < 0x20)
                                                sb.append(String.format("\\u%04x", (int) c));
                                        else
                                                sb.append(c);
                        }
                }
                sb.append("\"");
                return sb.toString();
        }

        private String compileCondition(Condition condition) {
                if (condition == null)
                        return "true";
                if (condition instanceof OneCondition) {
                        OneCondition oc = (OneCondition) condition;
                        Sensor sensor = oc.getSensor();
                        return String.format("digitalRead(%d)== %s", sensor.getPin(), oc.getValue());
                }
                if (condition instanceof NotCondition) {
                        return "!(" + compileCondition(((NotCondition) condition).getCondition()) + ")";
                }
                if (condition instanceof BinaryCondition) {
                        BinaryCondition bc = (BinaryCondition) condition;
                        String op = bc.getOp() == BinaryCondition.Op.AND ? "&&" : "||";
                        return "(" + compileCondition(bc.getLeft()) + " " + op + " " + compileCondition(bc.getRight()) + ")";
                }
                return "true";
        }
}
