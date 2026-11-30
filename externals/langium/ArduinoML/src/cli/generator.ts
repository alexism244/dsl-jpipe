import fs from 'fs';
import { CompositeGeneratorNode, NL, toString } from 'langium';
import path from 'path';
import { Action, App, Condition, AbstractCondition, DigitalActuator, isActuatorAction, isLCD, isNotCondition, isOneCondition, LCD, Sensor, State, Transition } from '../language-server/generated/ast';
import { LCD_BUS_PINS, LCD_COLUMNS, LCD_ROWS } from '../language-server/arduino-ml-validator';
import { extractDestinationAndName } from './cli-util';

export function generateInoFile(app: App, filePath: string, destination: string | undefined): string {
    const data = extractDestinationAndName(filePath, destination);
    const generatedFilePath = `${path.join(data.destination, data.name)}.ino`;

    const fileNode = new CompositeGeneratorNode();
    compile(app,fileNode)
    
    
    if (!fs.existsSync(data.destination)) {
        fs.mkdirSync(data.destination, { recursive: true });
    }
    fs.writeFileSync(generatedFilePath, toString(fileNode));
    return generatedFilePath;
}


function compile(app:App, fileNode:CompositeGeneratorNode){
    fileNode.append(
	`
//Wiring code generated from an ArduinoML model
// Application name: `+app.name+`

long debounce = 200;
enum STATE {`+app.states.map(s => s.name).join(', ')+`};

STATE currentState = `+app.initial.ref?.name+`;`
    ,NL);

    const lcds = app.bricks.filter(isLCD);
    if (lcds.length > 0) {
        fileNode.append(`
#include <LiquidCrystal.h>`, NL);
        for (const lcd of lcds) {
            fileNode.append(`LiquidCrystal `+lcd.name+`(`+LCD_BUS_PINS[lcd.bus].join(', ')+`); // bus `+lcd.bus, NL);
        }
    }

    for(const brick of app.bricks){
        if ("inputPin" in brick){
            fileNode.append(`
bool `+brick.name+`BounceGuard = false;
long `+brick.name+`LastDebounceTime = 0;

            `,NL);
        }
    }
    fileNode.append(`
	void setup(){`);
    for(const brick of app.bricks){
        if ("inputPin" in brick){
       		compileSensor(brick,fileNode);
		}else if (isLCD(brick)){
            compileLcd(brick,fileNode);
		}else{
            compileActuator(brick,fileNode);
        }
	}


    fileNode.append(`
	}
	void loop() {
			switch(currentState){`,NL)
			for(const state of app.states){
				compileState(state, fileNode)
            }
	fileNode.append(`
		}
	}
	`,NL);




    }

	function compileActuator(actuator: DigitalActuator, fileNode: CompositeGeneratorNode) {
        fileNode.append(`
		pinMode(`+actuator.outputPin+`, OUTPUT); // `+actuator.name+` [Actuator]`)
    }

	function compileLcd(lcd: LCD, fileNode: CompositeGeneratorNode) {
        fileNode.append(`
		`+lcd.name+`.begin(`+LCD_COLUMNS+`, `+LCD_ROWS+`); // `+lcd.name+` [LCD]`)
    }

	function compileSensor(sensor:Sensor, fileNode: CompositeGeneratorNode) {
    	fileNode.append(`
		pinMode(`+sensor.inputPin+`, INPUT); // `+sensor.name+` [Sensor]`)
	}

    function compileState(state: State, fileNode: CompositeGeneratorNode) {
        fileNode.append(`
				case `+state.name+`:`)
		for(const action of state.actions){
			compileAction(action, fileNode)
		}
		if (state.transition !== null){
			compileTransition(state.transition, fileNode)
		}
		fileNode.append(`
				break;`)
    }
	

	function compileAction(action: Action, fileNode:CompositeGeneratorNode) {
		if (isActuatorAction(action)) {
			fileNode.append(`
					digitalWrite(`+action.actuator.ref?.outputPin+`,`+action.value.value+`);`)
			return;
		}
		// lcd.print does not wrap to the second row: write each row explicitly,
		// padded with spaces so the previous text is erased without an lcd.clear() flicker on every loop
		const text = action.text.padEnd(LCD_COLUMNS * LCD_ROWS);
		for (let row = 0; row < LCD_ROWS; row++) {
			const line = text.slice(row * LCD_COLUMNS, (row + 1) * LCD_COLUMNS);
			fileNode.append(`
					`+action.lcd.ref?.name+`.setCursor(0, `+row+`);
					`+action.lcd.ref?.name+`.print(`+JSON.stringify(line)+`);`)
		}
	}

	function collectSensors(condition: Condition, sensors: Set<Sensor>): void {
		const collectFirst = (first: AbstractCondition) => {
			if (isOneCondition(first)) {
				if (first.sensor.ref) sensors.add(first.sensor.ref);
			} else if (isNotCondition(first)) {
				collectFirst(first.condition);
			} else {
				collectSensors(first, sensors);
			}
		};
		collectFirst(condition.first);
		if (condition.others) {
			collectSensors(condition.others, sensors);
		}
	}

	function compileCondition(condition: Condition): string {
		const compileFirst = (first: AbstractCondition): string => {
			if (isOneCondition(first)) {
				return `digitalRead(`+first.sensor.ref?.inputPin+`) == `+first.value.value;
			}
			if (isNotCondition(first)) {
				return `!(`+compileFirst(first.condition)+`)`;
			}
			return `(`+compileCondition(first)+`)`;
		};
		const firstExpr = compileFirst(condition.first);
		if (condition.operator && condition.others) {
			const op = condition.operator === 'and' ? '&&' : '||';
			return `(`+firstExpr+` `+op+` `+compileCondition(condition.others)+`)`;
		}
		return firstExpr;
	}

	function compileTransition(transition: Transition, fileNode:CompositeGeneratorNode) {
		const sensors = new Set<Sensor>();
		collectSensors(transition.condition, sensors);
		for (const sensor of sensors) {
			fileNode.append(`
		 			`+sensor.name+`BounceGuard = millis() - `+sensor.name+`LastDebounceTime > debounce;`)
		}
		const bounceGuards = Array.from(sensors).map(s => s.name+`BounceGuard`).join(' && ');
		fileNode.append(`
					if( (`+compileCondition(transition.condition)+`) && `+bounceGuards+`) {`)
		for (const sensor of sensors) {
			fileNode.append(`
						`+sensor.name+`LastDebounceTime = millis();`)
		}
		fileNode.append(`
						currentState = `+transition.next.ref?.name+`;
					}
		`)
	}

