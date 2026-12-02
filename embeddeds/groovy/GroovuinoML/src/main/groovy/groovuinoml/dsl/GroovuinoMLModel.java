package main.groovy.groovuinoml.dsl;

import java.util.*;

import groovy.lang.Binding;
import io.github.mosser.arduinoml.kernel.App;
import io.github.mosser.arduinoml.kernel.behavioral.*;
import io.github.mosser.arduinoml.kernel.generator.ToWiring;
import io.github.mosser.arduinoml.kernel.generator.Visitor;
import io.github.mosser.arduinoml.kernel.structural.Actuator;
import io.github.mosser.arduinoml.kernel.structural.Brick;
import io.github.mosser.arduinoml.kernel.structural.LCD;
import io.github.mosser.arduinoml.kernel.structural.SIGNAL;
import io.github.mosser.arduinoml.kernel.structural.Sensor;

public class GroovuinoMLModel {
        private List<Brick> bricks;
        private List<State> states;
        private State initialState;

        private Binding binding;

        public GroovuinoMLModel(Binding binding) {
                this.bricks = new ArrayList<Brick>();
                this.states = new ArrayList<State>();
                this.binding = binding;
        }

        public void createSensor(String name, Integer pinNumber) {
                Sensor sensor = new Sensor();
                sensor.setName(name);
                sensor.setPin(pinNumber);
                this.bricks.add(sensor);
                this.binding.setVariable(name, sensor);
//              System.out.println("> sensor " + name + " on pin " + pinNumber);
        }

        public void createActuator(String name, Integer pinNumber) {
                Actuator actuator = new Actuator();
                actuator.setName(name);
                actuator.setPin(pinNumber);
                this.bricks.add(actuator);
                this.binding.setVariable(name, actuator);
        }

        public void createLCD(String name, Integer bus) {
                LCD lcd = new LCD();
                lcd.setName(name);
                lcd.setBus(bus);
                this.bricks.add(lcd);
                this.binding.setVariable(name, lcd);
        }

        public void createState(String name, List<Action> actions) {
                State state = new State();
                state.setName(name);
                state.setActions(actions);
                this.states.add(state);
                this.binding.setVariable(name, state);
        }

        public State findState(String name) {
                for (State state : this.states) {
                        if (state.getName().equals(name))
                                return state;
                }
                throw new IllegalArgumentException("Unknown state: '" + name + "'");
        }

        public Sensor findSensor(String name) {
                for (Brick brick : this.bricks) {
                        if (brick instanceof Sensor && brick.getName().equals(name))
                                return (Sensor) brick;
                }
                throw new IllegalArgumentException("Unknown sensor: '" + name + "'");
        }

        public Actuator findActuator(String name) {
                for (Brick brick : this.bricks) {
                        if (brick instanceof Actuator && brick.getName().equals(name))
                                return (Actuator) brick;
                }
                throw new IllegalArgumentException("Unknown actuator: '" + name + "'");
        }

        public LCD findLCD(String name) {
                for (Brick brick : this.bricks) {
                        if (brick instanceof LCD && brick.getName().equals(name))
                                return (LCD) brick;
                }
                throw new IllegalArgumentException("Unknown LCD: '" + name + "'");
        }

        public void createTransition(State from, State to, Sensor sensor, SIGNAL value) {
                SignalTransition transition = new SignalTransition();
                transition.setNext(to);
                transition.setSensor(sensor);
                transition.setValue(value);
                from.setTransition(transition);
        }

        public void createTransition(State from, State to, int delay) {
                TimeTransition transition = new TimeTransition();
                transition.setNext(to);
                transition.setDelay(delay);
                from.setTransition(transition);
        }

        public void createConditionTransition(State from, State to, Condition condition) {
                ConditionTransition transition = new ConditionTransition();
                transition.setNext(to);
                transition.setCondition(condition);
                from.setTransition(transition);
        }

        public void addDisplayAction(State state, LCD lcd, String text, Brick brick) {
                DisplayAction action = new DisplayAction(lcd, text, brick);
                if (state.getActions() == null)
                        state.setActions(new ArrayList<Action>());
                state.getActions().add(action);
        }

        public void setInitialState(State state) {
                this.initialState = state;
        }

        public Binding getBinding() {
                return this.binding;
        }

        public List<Brick> getBricks() {
                return this.bricks;
        }

        public List<State> getStates() {
                return this.states;
        }

        public State getInitialState() {
                return this.initialState;
        }

        @SuppressWarnings("rawtypes")
        public Object generateCode(String appName) {
                App app = new App();
                app.setName(appName);
                app.setBricks(this.bricks);
                app.setStates(this.states);
                app.setInitial(this.initialState);
                Visitor codeGenerator = new ToWiring();
                app.accept(codeGenerator);

                return codeGenerator.getResult();
        }
}
