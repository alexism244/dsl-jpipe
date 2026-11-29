import { ValidationAcceptor, ValidationChecks } from 'langium';
import { App, ArduinoMlAstType, Brick, isActuator, State } from './generated/ast';
import type { ArduinoMlServices } from './arduino-ml-module';

/**
 * Register custom validation checks.
 */
export function registerValidationChecks(services: ArduinoMlServices) {
    const registry = services.validation.ValidationRegistry;
    const validator = services.validation.ArduinoMlValidator;
    const checks: ValidationChecks<ArduinoMlAstType> = {
        App: [
            validator.checkAppNameStartsWithCapital,
            validator.checkUniqueNames,
            validator.checkPins,
            validator.checkStateMachine
        ]
    };
    registry.register(checks, validator);
}

/**
 * Implementation of custom validations.
 */
export class ArduinoMlValidator {

    checkAppNameStartsWithCapital(app: App, accept: ValidationAcceptor): void {
        if (app.name) {
            const firstChar = app.name.substring(0, 1);
            if (firstChar.toUpperCase() !== firstChar) {
                accept('warning', 'App name should start with a capital.', { node: app, property: 'name' });
            }
        }
    }

    checkUniqueNames(app: App, accept: ValidationAcceptor): void {
        const brickNames = new Set<string>();
        for (const brick of app.bricks) {
            if (brickNames.has(brick.name)) {
                accept('error', `Duplicate brick name '${brick.name}'.`, { node: brick, property: 'name' });
            } else {
                brickNames.add(brick.name);
            }
        }

        const stateNames = new Set<string>();
        for (const state of app.states) {
            if (stateNames.has(state.name)) {
                accept('error', `Duplicate state name '${state.name}'.`, { node: state, property: 'name' });
            } else {
                stateNames.add(state.name);
            }
        }
    }

    checkPins(app: App, accept: ValidationAcceptor): void {
        const usedPins = new Map<number, Brick>();
        for (const brick of app.bricks) {
            const pin = isActuator(brick) ? brick.outputPin : brick.inputPin;
            const report = (severity: 'error' | 'warning', message: string) => {
                if (isActuator(brick)) {
                    accept(severity, message, { node: brick, property: 'outputPin' });
                } else {
                    accept(severity, message, { node: brick, property: 'inputPin' });
                }
            };

            if (pin < 0 || pin > 13) {
                report('error', `Pin ${pin} is invalid on Arduino Uno (digital pins must be between 0 and 13).`);
            } else if (pin === 0 || pin === 1) {
                report('warning', `Pin ${pin} is reserved for Serial (RX/TX) on Arduino Uno and should be avoided.`);
            }

            const existing = usedPins.get(pin);
            if (existing) {
                report('error', `Pin ${pin} is already used by brick '${existing.name}'.`);
            } else {
                usedPins.set(pin, brick);
            }
        }
    }

    checkStateMachine(app: App, accept: ValidationAcceptor): void {
        const initial = app.initial.ref;
        if (initial) {
            const reachable = new Set<State>();
            let current: State | undefined = initial;
            while (current && !reachable.has(current)) {
                reachable.add(current);
                current = current.transition?.next?.ref;
            }

            for (const state of app.states) {
                if (!reachable.has(state)) {
                    accept('warning', `State '${state.name}' is unreachable from initial state '${initial.name}'.`, { node: state, property: 'name' });
                }
            }
        }

        for (const state of app.states) {
            if (state.transition?.next?.ref === state) {
                accept('warning', `State '${state.name}' transitions to itself and can never be left.`, { node: state.transition, property: 'next' });
            }
        }
    }

}
