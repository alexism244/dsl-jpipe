package main.groovy.groovuinoml.dsl

import io.github.mosser.arduinoml.kernel.behavioral.BinaryCondition
import io.github.mosser.arduinoml.kernel.behavioral.Condition
import io.github.mosser.arduinoml.kernel.behavioral.ConditionTransition
import io.github.mosser.arduinoml.kernel.behavioral.DisplayAction
import io.github.mosser.arduinoml.kernel.behavioral.NotCondition
import io.github.mosser.arduinoml.kernel.behavioral.OneCondition
import io.github.mosser.arduinoml.kernel.behavioral.State
import io.github.mosser.arduinoml.kernel.behavioral.TimeUnit
import io.github.mosser.arduinoml.kernel.structural.Actuator
import io.github.mosser.arduinoml.kernel.structural.Brick
import io.github.mosser.arduinoml.kernel.structural.LCD
import io.github.mosser.arduinoml.kernel.structural.Sensor
import io.github.mosser.arduinoml.kernel.structural.SIGNAL

/**
 * Script base class for GroovuinoML scripts.
 *
 * The basescript exposes the DSL helpers used by scripts written with
 * `.groovy` and run through GroovuinoMLDSL.
 *
 * Supported language constructs (see README.md):
 *   sensor "name" pin n            — declare a sensor on a pin
 *   actuator "name" pin n          — declare an actuator on a pin
 *   lcd "name" bus n               — declare an LCD screen (bus 1 or 2)
 *   state "name" means ...         — declare a state and its on-entry actions
 *   initial <state>                — set the initial state
 *   from <state> to <state> when <condition>|<sensor> becomes <signal>
 *   from <state> to <state> after <delay>
 *   export "name"                  — print the Wiring code of the application
 */
abstract class GroovuinoMLBasescript extends Script {

        /** Convenience wrapper around a condition tree; carries a small API. */
        class ConditionBuilder {
                final Condition condition

                ConditionBuilder(Condition condition) {
                        this.condition = condition
                }

                /** Logical AND with another condition. */
                ConditionBuilder and(Object other) {
                        if (other instanceof ConditionBuilder) {
                                return new ConditionBuilder(new BinaryCondition(this.condition, BinaryCondition.Op.AND, other.condition))
                        }
                        if (other instanceof Condition) {
                                return new ConditionBuilder(new BinaryCondition(this.condition, BinaryCondition.Op.AND, other))
                        }
                        throw new IllegalArgumentException("can't AND with this: " + other)
                }

                /** Logical OR with another condition. */
                ConditionBuilder or(Object other) {
                        if (other instanceof ConditionBuilder) {
                                return new ConditionBuilder(new BinaryCondition(this.condition, BinaryCondition.Op.OR, other.condition))
                        }
                        if (other instanceof Condition) {
                                return new ConditionBuilder(new BinaryCondition(this.condition, BinaryCondition.Op.OR, other))
                        }
                        throw new IllegalArgumentException("can't OR with this: " + other)
                }

                /** Logical NOT of this condition. */
                ConditionBuilder not() {
                        return new ConditionBuilder(new NotCondition(this.condition))
                }

                /** The kernel-side condition. */
                Condition toKernelCondition() {
                        return this.condition
                }

                String toString() {
                        return "ConditionBuilder(" + condition + ")"
                }
        }

        /** Resolve a String variable or an object in the current binding. */
        def model() {
                ((GroovuinoMLBinding) this.getBinding()).getGroovuinoMLModel()
        }

        def resolveBrick(Object brick) {
                if (brick instanceof String) {
                        def value = ((GroovuinoMLBinding) this.getBinding()).getVariable(brick)
                        if (value instanceof Brick)
                                return (Brick) value
                        throw new IllegalArgumentException("'" + brick + "' is not a brick")
                }
                if (brick instanceof Brick)
                        return brick
                throw new IllegalArgumentException("'" + brick + "' is not a brick")
        }

        def resolveSensor(Object ref) {
                def brick = resolveBrick(ref)
                if (!(brick instanceof Sensor))
                        throw new IllegalArgumentException("'" + ref + "' is not a sensor")
                return (Sensor) brick
        }

        def resolveLCD(Object ref) {
                def brick = resolveBrick(ref)
                if (!(brick instanceof LCD))
                        throw new IllegalArgumentException("'" + ref + "' is not an LCD")
                return (LCD) brick
        }

        def resolveSignal(Object signal) {
                if (signal instanceof String) {
                        def value = ((GroovuinoMLBinding) this.getBinding()).getVariable(signal)
                        if (value instanceof SIGNAL)
                                return (SIGNAL) value
                        throw new IllegalArgumentException("'" + signal + "' is not a signal")
                }
                if (signal instanceof SIGNAL)
                        return (SIGNAL) signal
                throw new IllegalArgumentException("'" + signal + "' is not a signal")
        }

        /* -------------------------------------------------------------------
         * Bricks
         * ----------------------------------------------------------------- */

        // sensor "name" pin n
        def sensor(String name) {
                [pin: { n -> model().createSensor(name, n) },
                 onPin: { n -> model().createSensor(name, n) }]
        }

        // actuator "name" pin n
        def actuator(String name) {
                [pin: { n -> model().createActuator(name, n) }]
        }

        // lcd "name" bus n
        def lcd(String name) {
                [bus: { n -> model().createLCD(name, n) }]
        }

        /* -------------------------------------------------------------------
         * States
         * ----------------------------------------------------------------- */

        // state "name" means actuator becomes signal [and actuator becomes signal]*n
        // state "name" means screen shows "text" [and screen shows "text" with brick]
        def state(String name) {
                List<io.github.mosser.arduinoml.kernel.behavioral.Action> actions = new ArrayList<io.github.mosser.arduinoml.kernel.behavioral.Action>()
                model().createState(name, actions)
                // recursive closure to allow multiple keys (and/showing, more actions)
                def closure
                closure = { target ->
                        if (isDisplayTarget(target)) {
                                def showsClosure = { String text, Object brickRef = null ->
                                        Brick br = brickRef == null ? null : resolveBrick(brickRef)
                                        model().addDisplayAction(model().findState(name), resolveLCD(target), text, br)
                                        [and: closure]
                                }
                                [shows: showsClosure, and: closure]
                        } else {
                                [becomes: { signal ->
                                        io.github.mosser.arduinoml.kernel.behavioral.Action action = new io.github.mosser.arduinoml.kernel.behavioral.Action()
                                        action.setActuator((Actuator) resolveBrick(target))
                                        action.setValue(resolveSignal(signal))
                                        actions.add(action)
                                        [and: closure, shows: null]
                                }]
                        }
                }
                [means: closure]
        }

        def isDisplayTarget(Object target) {
                if (target instanceof LCD)
                        return true
                if (target instanceof String) {
                        try {
                                model().findLCD(target)
                                return true
                        } catch (IllegalArgumentException ignored) {
                                return false
                        }
                }
                return false
        }

        // initial state
        def initial(state) {
                model().setInitialState(state instanceof String ? (State) ((GroovuinoMLBinding) this.getBinding()).getVariable(state) : (State) state)
        }

        /* -------------------------------------------------------------------
         * Transitions
         * ----------------------------------------------------------------- */

        // from state1 to state2 when sensor becomes signal
        def from(state1) {
                [to: { state2 ->
                        [when: { conditionArg ->
                                if (conditionArg instanceof ConditionBuilder) {
                                        // new-style condition: commit now
                                        commitTransition(state1, state2, conditionArg.toKernelCondition())
                                        return conditionArg
                                }
                                // legacy nested-map path (backward compatibility)
                                [becomes: { signal ->
                                        commitSignalTransition(state1, state2, conditionArg, signal)
                                }]
                        },
                        after: { delay ->
                                model().createTransition(
                                        stateToObject(state1),
                                        stateToObject(state2),
                                        delay)
                        }]
                }]
        }

        // condition helpers (script-side; used to build condition trees)
        def becomes(Object sensor, Object signal) {
                return new ConditionBuilder(new OneCondition(resolveSensor(sensor), resolveSignal(signal)))
        }

        // export name
        def export(String name) {
                ModelValidator.validate(model(), name)
                println(model().generateCode(name).toString())
        }

        /* -------------------------------------------------------------------
         * Internal helpers
         * ----------------------------------------------------------------- */

        def stateToObject(Object state) {
                return state instanceof String ? (State) ((GroovuinoMLBinding) this.getBinding()).getVariable(state) : (State) state
        }

        def commitTransition(Object state1, Object state2, Condition condition) {
                model().createConditionTransition(stateToObject(state1), stateToObject(state2), condition)
        }

        def commitSignalTransition(Object state1, Object state2, Object sensor, Object signal) {
                model().createTransition(stateToObject(state1), stateToObject(state2), resolveSensor(sensor), resolveSignal(signal))
        }

        // disable run method while running
        int count = 0
        abstract void scriptBody()
        def run() {
                if (count == 0) {
                        count++
                        scriptBody()
                } else {
                        println "Run method is disabled"
                }
        }
}
