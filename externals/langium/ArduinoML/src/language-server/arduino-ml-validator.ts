import { ValidationAcceptor, ValidationChecks } from 'langium';
import { App, ArduinoMlAstType, Brick, DisplayAction, isDigitalActuator, isLCD, LCD, State } from './generated/ast';
import type { ArduinoMlServices } from './arduino-ml-module';

/**
 * Pins used by the LCD on each bus of the Electronic Bricks chassis,
 * in LiquidCrystal(rs, rw, enable, d4, d5, d6, d7) order.
 * BUS2 (D10-D16) is the documented LCD bus; BUS1 (D2-D8) follows the same layout.
 */
export const LCD_BUS_PINS: Record<number, number[]> = {
    1: [2, 3, 4, 5, 6, 7, 8],
    2: [10, 11, 12, 13, 14, 15, 16]
};

export const LCD_COLUMNS = 16;
export const LCD_ROWS = 2;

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
        ],
        LCD: validator.checkLcdBus,
        DisplayAction: validator.checkDisplayLength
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
            if (isLCD(brick)) continue;
            const pin = isDigitalActuator(brick) ? brick.outputPin : brick.inputPin;
            const report = (severity: 'error' | 'warning', message: string) => {
                if (isDigitalActuator(brick)) {
                    accept(severity, message, { node: brick, property: 'outputPin' });
                } else {
                    accept(severity, message, { node: brick, property: 'inputPin' });
                }
            };

            if (pin < 8 || pin > 12) {
                report('error', `Pin ${pin} is invalid on the Electronic Bricks shield (digital pins must be between 8 and 12).`);
            }

            const existing = usedPins.get(pin);
            if (existing) {
                report('error', `Pin ${pin} is already used by brick '${existing.name}'.`);
            } else {
                usedPins.set(pin, brick);
            }
        }
    }

    checkLcdBus(lcd: LCD, accept: ValidationAcceptor): void {
        if (!LCD_BUS_PINS[lcd.bus]) {
            accept('error', `Bus ${lcd.bus} does not exist on the Electronic Bricks chassis (use ${Object.keys(LCD_BUS_PINS).join(' or ')}).`, { node: lcd, property: 'bus' });
        }
    }

    checkDisplayLength(action: DisplayAction, accept: ValidationAcceptor): void {
        const max = LCD_COLUMNS * LCD_ROWS;
        if (action.text.length > max) {
            accept('error', `Text is ${action.text.length} characters long, the LCD screen (${LCD_COLUMNS}x${LCD_ROWS}) can display ${max} at most.`, { node: action, property: 'text' });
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
