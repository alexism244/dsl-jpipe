package io.github.mosser.arduinoml.kernel.generator;

import io.github.mosser.arduinoml.kernel.behavioral.*;
import io.github.mosser.arduinoml.kernel.structural.*;
import io.github.mosser.arduinoml.kernel.App;

import java.util.HashMap;
import java.util.Map;

public abstract class Visitor<T> {

	public abstract void visit(App app);

	public abstract void visit(State state);
	public abstract void visit(SignalTransition transition);
	public abstract void visit(TimeTransition transition);
	public abstract void visit(Action action);

	public abstract void visit(Actuator actuator);
	public abstract void visit(Sensor sensor);

	/* ---- Non-abstract hooks with harmless default behaviour -------------
	 * They keep existing visitors source- and binary-compatible: existing
	 * subclasses compile untouched and simply ignore the new nodes. We
	 * recommend overriding them where the behaviour is meaningful. */

	/** Visit an LCD brick. Default does nothing. */
	public void visit(LCD lcd) {
	}

	/** Visit a display action. Default delegates to the actuator action. */
	public void visit(DisplayAction action) {
		visit((Action) action);
	}

	/** Visit a conditional transition. Default does nothing. */
	public void visit(ConditionTransition transition) {
	}


	/***********************
	 ** Helper mechanisms **
	 ************************/

	protected Map<String,Object> context = new HashMap<>();

	protected T result;

	public T getResult() {
		return result;
	}

}
