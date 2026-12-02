package main.groovy.groovuinoml.dsl

import io.github.mosser.arduinoml.kernel.behavioral.BinaryCondition
import io.github.mosser.arduinoml.kernel.behavioral.Condition
import io.github.mosser.arduinoml.kernel.behavioral.DisplayAction
import io.github.mosser.arduinoml.kernel.behavioral.NotCondition
import io.github.mosser.arduinoml.kernel.behavioral.OneCondition
import io.github.mosser.arduinoml.kernel.behavioral.SignalTransition
import io.github.mosser.arduinoml.kernel.behavioral.State
import io.github.mosser.arduinoml.kernel.behavioral.TimeTransition
import io.github.mosser.arduinoml.kernel.behavioral.Transition
import io.github.mosser.arduinoml.kernel.structural.Actuator
import io.github.mosser.arduinoml.kernel.structural.Brick
import io.github.mosser.arduinoml.kernel.structural.LCD
import io.github.mosser.arduinoml.kernel.structural.Sensor

/**
 * Reports structural validation messages for a model, mirroring the checks
 * performed by the Langium ArduinoML validator (`arduino-ml-validator.ts`).
 *
 * Messages go to STDERR (like Maven warnings) so the generated code keeps
 * being printed on STDOUT. Nothing is generated before checking.
 */
class ModelValidator {

        static void validate(GroovuinoMLModel model, String appName) {
                Diagnostics diagnostics = new Diagnostics()

                checkAppName(appName, diagnostics)
                checkUniqueNames(model, diagnostics)
                checkDisplayActions(model, diagnostics)
                checkStateMachine(model, diagnostics)
                checkPins(model, diagnostics)

                int errors = 0
                for (Diagnostic d : diagnostics.all()) {
                        if (d.severity == Diagnostic.ERROR)
                                errors++
                        System.err.println("${d.severity} ${d.message}")
                }
                if (errors > 0)
                        throw new IllegalStateException(
                                "${errors} error(s) detected: generation aborted; please fix these problems")
        }

        /* ----------------------------------------------------------------
         * Checks
         * -------------------------------------------------------------- */

        private static void checkAppName(String appName, Diagnostics diagnostics) {
                if (appName != null && !appName.isEmpty()) {
                        def first = appName.substring(0, 1)
                        if (first.toUpperCase(java.util.Locale.US) != first) {
                                diagnostics.warn("App name should start with a capital.")
                        }
                }
        }

        private static void checkUniqueNames(GroovuinoMLModel model, Diagnostics diagnostics) {
                def brickSeen = [:]
                for (Brick brick : model.getBricks()) {
                        if (brickSeen[brick.name]) {
                                diagnostics.error("Duplicate brick name '${brick.name}'.")
                        } else {
                                brickSeen[brick.name] = true
                        }
                }
                def stateSeen = [:]
                for (State state : model.getStates()) {
                        if (stateSeen[state.name]) {
                                diagnostics.error("Duplicate state name '${state.name}'.")
                        } else {
                                stateSeen[state.name] = true
                        }
                }
        }

        private static void checkDisplayActions(GroovuinoMLModel model, Diagnostics diagnostics) {
                for (State state : model.getStates()) {
                        for (action in state.getActions()) {
                                if (action instanceof DisplayAction) {
                                        DisplayAction display = (DisplayAction) action
                                        if (display.getBrick() instanceof LCD) {
                                                diagnostics.error(
                                                        "'${display.getBrick().getName()}' is an LCD screen: only the state of a sensor or an actuator can be displayed.")
                                                continue
                                        }
                                        int max = LCD.LCD_COLUMNS * LCD.LCD_ROWS
                                        int len = (display.getText() == null ? 0 : display.getText().length()) +
                                                (display.getBrick() != null ? LCD.BRICK_STATE_WIDTH : 0)
                                        if (len > max) {
                                                def detail = display.getBrick() != null ? " (text + ${LCD.BRICK_STATE_WIDTH} for ON/OFF)" : ""
                                                diagnostics.error("Message is ${len} characters long${detail}, the LCD screen (${LCD.LCD_COLUMNS}x${LCD.LCD_ROWS}) can display ${max} at most.")
                                        }
                                }
                        }
                }
        }

        private static void checkStateMachine(GroovuinoMLModel model, Diagnostics diagnostics) {
                State initial = model.getInitialState()
                if (initial != null) {
                        def reachable = new LinkedHashSet<State>()
                        State current = initial
                        while (current != null && !reachable.contains(current)) {
                                reachable.add(current)
                                Transition t = current.getTransition()
                                current = t == null ? null : t.getNext()
                        }
                        for (State state : model.getStates()) {
                                if (!reachable.contains(state)) {
                                        diagnostics.warn("State '${state.name}' is unreachable from initial state '${initial.name}'.")
                                }
                        }
                }
                for (State state : model.getStates()) {
                        Transition transition = state.getTransition()
                        if (transition != null && transition.getNext() == state) {
                                diagnostics.warn("State '${state.name}' transitions to itself and can never be left.")
                        }
                }
        }

        private static void checkPins(GroovuinoMLModel model, Diagnostics diagnostics) {
                Map<Integer, Brick> usedPins = new HashMap<>()
                Map<Integer, LCD> usedBuses = new HashMap<>()

                for (Brick brick : model.getBricks()) {
                        if (brick instanceof LCD) {
                                LCD lcd = (LCD) brick
                                if (!lcd.isValidBus()) {
                                        diagnostics.error("Bus ${lcd.getBus()} does not exist on the Electronic Bricks chassis (use 1 or 2).")
                                }
                                LCD existing = usedBuses.get(lcd.getBus())
                                if (existing != null) {
                                        diagnostics.error("Bus ${lcd.getBus()} is already used by LCD '${existing.getName()}'.")
                                } else {
                                        usedBuses.put(lcd.getBus(), lcd)
                                        for (int pin : LCD.blockedPins(lcd.getBus())) {
                                                if (!usedPins.containsKey(pin))
                                                        usedPins.put(pin, lcd)
                                        }
                                }
                        }
                }

                for (Brick brick : model.getBricks()) {
                        if (brick instanceof LCD)
                                continue
                        int pin = brick.getPin()
                        String brickKind = brick instanceof Actuator ? "Actuator" : "Sensor"
                        if (pin < 8 || pin > 12) {
                                diagnostics.error("Pin ${pin} is invalid on the Electronic Bricks shield (digital pins must be between 8 and 12) [${brickKind} '${brick.name}'].")
                        }
                        def existing = usedPins.get(pin)
                        if (existing != null) {
                                if (existing instanceof LCD) {
                                        diagnostics.error("Pin ${pin} is reserved by LCD '${existing.name}' on bus ${((LCD) existing).getBus()}.")
                                } else {
                                        diagnostics.error("Pin ${pin} is already used by brick '${existing.name}'.")
                                }
                        } else {
                                usedPins.put(pin, brick)
                        }
                }
        }

        /* ----------------------------------------------------------------
         * Diagnostics plumbing
         * -------------------------------------------------------------- */

        static class Diagnostic {
                static final String WARN = "warning"
                static final String ERROR = "error"
                final String severity
                final String message

                Diagnostic(String severity, String message) {
                        this.severity = severity
                        this.message = message
                }
        }

        static class Diagnostics {
                private final List<Diagnostic> messages = new ArrayList<>()

                void warn(String message) { messages.add(new Diagnostic(Diagnostic.WARN, message)) }
                void error(String message) { messages.add(new Diagnostic(Diagnostic.ERROR, message)) }

                List<Diagnostic> all() { return messages }

                int errors() { return messages.count { it.severity == Diagnostic.ERROR } }
        }
}
