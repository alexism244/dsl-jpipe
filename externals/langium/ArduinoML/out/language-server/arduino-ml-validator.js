"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
exports.ArduinoMlValidator = exports.registerValidationChecks = exports.LCD_ROWS = exports.LCD_COLUMNS = exports.LCD_BUS_PINS = void 0;
const ast_1 = require("./generated/ast");
/**
 * Pins used by the LCD on each bus of the Electronic Bricks chassis,
 * in LiquidCrystal(rs, rw, enable, d4, d5, d6, d7) order.
 * BUS2 (D10-D16) is the documented LCD bus; BUS1 (D2-D8) follows the same layout.
 */
exports.LCD_BUS_PINS = {
    1: [2, 3, 4, 5, 6, 7, 8],
    2: [10, 11, 12, 13, 14, 15, 16]
};
exports.LCD_COLUMNS = 16;
exports.LCD_ROWS = 2;
/**
 * Register custom validation checks.
 */
function registerValidationChecks(services) {
    const registry = services.validation.ValidationRegistry;
    const validator = services.validation.ArduinoMlValidator;
    const checks = {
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
exports.registerValidationChecks = registerValidationChecks;
/**
 * Implementation of custom validations.
 */
class ArduinoMlValidator {
    checkAppNameStartsWithCapital(app, accept) {
        if (app.name) {
            const firstChar = app.name.substring(0, 1);
            if (firstChar.toUpperCase() !== firstChar) {
                accept('warning', 'App name should start with a capital.', { node: app, property: 'name' });
            }
        }
    }
    checkUniqueNames(app, accept) {
        const brickNames = new Set();
        for (const brick of app.bricks) {
            if (brickNames.has(brick.name)) {
                accept('error', `Duplicate brick name '${brick.name}'.`, { node: brick, property: 'name' });
            }
            else {
                brickNames.add(brick.name);
            }
        }
        const stateNames = new Set();
        for (const state of app.states) {
            if (stateNames.has(state.name)) {
                accept('error', `Duplicate state name '${state.name}'.`, { node: state, property: 'name' });
            }
            else {
                stateNames.add(state.name);
            }
        }
    }
    checkPins(app, accept) {
        const usedPins = new Map();
        for (const brick of app.bricks) {
            if ((0, ast_1.isLCD)(brick))
                continue;
            const pin = (0, ast_1.isDigitalActuator)(brick) ? brick.outputPin : brick.inputPin;
            const report = (severity, message) => {
                if ((0, ast_1.isDigitalActuator)(brick)) {
                    accept(severity, message, { node: brick, property: 'outputPin' });
                }
                else {
                    accept(severity, message, { node: brick, property: 'inputPin' });
                }
            };
            if (pin < 8 || pin > 12) {
                report('error', `Pin ${pin} is invalid on the Electronic Bricks shield (digital pins must be between 8 and 12).`);
            }
            const existing = usedPins.get(pin);
            if (existing) {
                report('error', `Pin ${pin} is already used by brick '${existing.name}'.`);
            }
            else {
                usedPins.set(pin, brick);
            }
        }
    }
    checkLcdBus(lcd, accept) {
        if (!exports.LCD_BUS_PINS[lcd.bus]) {
            accept('error', `Bus ${lcd.bus} does not exist on the Electronic Bricks chassis (use ${Object.keys(exports.LCD_BUS_PINS).join(' or ')}).`, { node: lcd, property: 'bus' });
        }
    }
    checkDisplayLength(action, accept) {
        const max = exports.LCD_COLUMNS * exports.LCD_ROWS;
        if (action.text.length > max) {
            accept('error', `Text is ${action.text.length} characters long, the LCD screen (${exports.LCD_COLUMNS}x${exports.LCD_ROWS}) can display ${max} at most.`, { node: action, property: 'text' });
        }
    }
    checkStateMachine(app, accept) {
        var _a, _b, _c, _d;
        const initial = app.initial.ref;
        if (initial) {
            const reachable = new Set();
            let current = initial;
            while (current && !reachable.has(current)) {
                reachable.add(current);
                current = (_b = (_a = current.transition) === null || _a === void 0 ? void 0 : _a.next) === null || _b === void 0 ? void 0 : _b.ref;
            }
            for (const state of app.states) {
                if (!reachable.has(state)) {
                    accept('warning', `State '${state.name}' is unreachable from initial state '${initial.name}'.`, { node: state, property: 'name' });
                }
            }
        }
        for (const state of app.states) {
            if (((_d = (_c = state.transition) === null || _c === void 0 ? void 0 : _c.next) === null || _d === void 0 ? void 0 : _d.ref) === state) {
                accept('warning', `State '${state.name}' transitions to itself and can never be left.`, { node: state.transition, property: 'next' });
            }
        }
    }
}
exports.ArduinoMlValidator = ArduinoMlValidator;
//# sourceMappingURL=arduino-ml-validator.js.map