"use strict";
var __importDefault = (this && this.__importDefault) || function (mod) {
    return (mod && mod.__esModule) ? mod : { "default": mod };
};
Object.defineProperty(exports, "__esModule", { value: true });
exports.generateInoFile = void 0;
const fs_1 = __importDefault(require("fs"));
const langium_1 = require("langium");
const path_1 = __importDefault(require("path"));
const ast_1 = require("../language-server/generated/ast");
const arduino_ml_validator_1 = require("../language-server/arduino-ml-validator");
const cli_util_1 = require("./cli-util");
function generateInoFile(app, filePath, destination) {
    const data = (0, cli_util_1.extractDestinationAndName)(filePath, destination);
    const generatedFilePath = `${path_1.default.join(data.destination, data.name)}.ino`;
    const fileNode = new langium_1.CompositeGeneratorNode();
    compile(app, fileNode);
    if (!fs_1.default.existsSync(data.destination)) {
        fs_1.default.mkdirSync(data.destination, { recursive: true });
    }
    fs_1.default.writeFileSync(generatedFilePath, (0, langium_1.toString)(fileNode));
    return generatedFilePath;
}
exports.generateInoFile = generateInoFile;
function compile(app, fileNode) {
    var _a;
    fileNode.append(`
//Wiring code generated from an ArduinoML model
// Application name: ` + app.name + `

long debounce = 200;
enum STATE {` + app.states.map(s => s.name).join(', ') + `};

STATE currentState = ` + ((_a = app.initial.ref) === null || _a === void 0 ? void 0 : _a.name) + `;`, langium_1.NL);
    const lcds = app.bricks.filter(ast_1.isLCD);
    if (lcds.length > 0) {
        fileNode.append(`
#include <LiquidCrystal.h>`, langium_1.NL);
        for (const lcd of lcds) {
            fileNode.append(`LiquidCrystal ` + lcd.name + `(` + arduino_ml_validator_1.LCD_BUS_PINS[lcd.bus].join(', ') + `); // bus ` + lcd.bus, langium_1.NL);
        }
    }
    for (const brick of app.bricks) {
        if ("inputPin" in brick) {
            fileNode.append(`
bool ` + brick.name + `BounceGuard = false;
long ` + brick.name + `LastDebounceTime = 0;

            `, langium_1.NL);
        }
    }
    fileNode.append(`
	void setup(){`);
    for (const brick of app.bricks) {
        if ("inputPin" in brick) {
            compileSensor(brick, fileNode);
        }
        else if ((0, ast_1.isLCD)(brick)) {
            compileLcd(brick, fileNode);
        }
        else {
            compileActuator(brick, fileNode);
        }
    }
    fileNode.append(`
	}
	void loop() {
			switch(currentState){`, langium_1.NL);
    for (const state of app.states) {
        compileState(state, fileNode);
    }
    fileNode.append(`
		}
	}
	`, langium_1.NL);
}
function compileActuator(actuator, fileNode) {
    fileNode.append(`
		pinMode(` + actuator.outputPin + `, OUTPUT); // ` + actuator.name + ` [Actuator]`);
}
function compileLcd(lcd, fileNode) {
    fileNode.append(`
		` + lcd.name + `.begin(` + arduino_ml_validator_1.LCD_COLUMNS + `, ` + arduino_ml_validator_1.LCD_ROWS + `); // ` + lcd.name + ` [LCD]`);
}
function compileSensor(sensor, fileNode) {
    fileNode.append(`
		pinMode(` + sensor.inputPin + `, INPUT); // ` + sensor.name + ` [Sensor]`);
}
function compileState(state, fileNode) {
    fileNode.append(`
				case ` + state.name + `:`);
    for (const action of state.actions) {
        compileAction(action, fileNode);
    }
    if (state.transition !== null) {
        compileTransition(state.transition, fileNode);
    }
    fileNode.append(`
				break;`);
}
function compileAction(action, fileNode) {
    var _a, _b, _c, _d;
    if ((0, ast_1.isActuatorAction)(action)) {
        fileNode.append(`
					digitalWrite(` + ((_a = action.actuator.ref) === null || _a === void 0 ? void 0 : _a.outputPin) + `,` + action.value.value + `);`);
        return;
    }
    // The state of a sensor/actuator is shown as ON/OFF after the text: both full screens are
    // built here and the sketch picks one with digitalRead (an output pin reads back what was written).
    const brick = (_b = action.brick) === null || _b === void 0 ? void 0 : _b.ref;
    const pin = (0, ast_1.isSensor)(brick) ? brick.inputPin : (0, ast_1.isDigitalActuator)(brick) ? brick.outputPin : undefined;
    // never split ON/OFF across the two rows: if it would straddle them, start it on the second row
    const straddles = action.text.length < arduino_ml_validator_1.LCD_COLUMNS && action.text.length + arduino_ml_validator_1.BRICK_STATE_WIDTH > arduino_ml_validator_1.LCD_COLUMNS;
    const prefix = straddles ? action.text.padEnd(arduino_ml_validator_1.LCD_COLUMNS) : action.text;
    const screenSize = arduino_ml_validator_1.LCD_COLUMNS * arduino_ml_validator_1.LCD_ROWS;
    const screenOn = (pin === undefined ? action.text : prefix + 'ON').padEnd(screenSize);
    const screenOff = (pin === undefined ? action.text : prefix + 'OFF').padEnd(screenSize);
    // lcd.print does not wrap to the second row: write each row explicitly,
    // padded with spaces so the previous text is erased without an lcd.clear() flicker on every loop
    for (let row = 0; row < arduino_ml_validator_1.LCD_ROWS; row++) {
        const lineOn = JSON.stringify(screenOn.slice(row * arduino_ml_validator_1.LCD_COLUMNS, (row + 1) * arduino_ml_validator_1.LCD_COLUMNS));
        const lineOff = JSON.stringify(screenOff.slice(row * arduino_ml_validator_1.LCD_COLUMNS, (row + 1) * arduino_ml_validator_1.LCD_COLUMNS));
        const line = lineOn === lineOff ? lineOn : `digitalRead(` + pin + `) == HIGH ? ` + lineOn + ` : ` + lineOff;
        fileNode.append(`
					` + ((_c = action.lcd.ref) === null || _c === void 0 ? void 0 : _c.name) + `.setCursor(0, ` + row + `);
					` + ((_d = action.lcd.ref) === null || _d === void 0 ? void 0 : _d.name) + `.print(` + line + `);`);
    }
}
function collectSensors(condition, sensors) {
    if ((0, ast_1.isOneCondition)(condition)) {
        if (condition.sensor.ref)
            sensors.add(condition.sensor.ref);
    }
    else if ((0, ast_1.isNotCondition)(condition)) {
        collectSensors(condition.condition, sensors);
    }
    else {
        collectSensors(condition.left, sensors);
        collectSensors(condition.right, sensors);
    }
}
function compileCondition(condition) {
    var _a;
    if ((0, ast_1.isOneCondition)(condition)) {
        return `digitalRead(` + ((_a = condition.sensor.ref) === null || _a === void 0 ? void 0 : _a.inputPin) + `) == ` + condition.value.value;
    }
    if ((0, ast_1.isNotCondition)(condition)) {
        return `!(` + compileCondition(condition.condition) + `)`;
    }
    const op = condition.operator === 'and' ? '&&' : '||';
    return `(` + compileCondition(condition.left) + ` ` + op + ` ` + compileCondition(condition.right) + `)`;
}
function compileTransition(transition, fileNode) {
    var _a;
    const sensors = new Set();
    collectSensors(transition.condition, sensors);
    for (const sensor of sensors) {
        fileNode.append(`
		 			` + sensor.name + `BounceGuard = millis() - ` + sensor.name + `LastDebounceTime > debounce;`);
    }
    const bounceGuards = Array.from(sensors).map(s => s.name + `BounceGuard`).join(' && ');
    fileNode.append(`
					if( (` + compileCondition(transition.condition) + `) && ` + bounceGuards + `) {`);
    for (const sensor of sensors) {
        fileNode.append(`
						` + sensor.name + `LastDebounceTime = millis();`);
    }
    fileNode.append(`
						currentState = ` + ((_a = transition.next.ref) === null || _a === void 0 ? void 0 : _a.name) + `;
					}
		`);
}
//# sourceMappingURL=generator.js.map