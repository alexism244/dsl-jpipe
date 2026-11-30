
//Wiring code generated from an ArduinoML model
// Application name: LcdDisplay

long debounce = 200;
enum STATE {off, on};

STATE currentState = off;

#include <LiquidCrystal.h>
LiquidCrystal screen(10, 11, 12, 13, 14, 15, 16); // bus 2

bool buttonBounceGuard = false;
long buttonLastDebounceTime = 0;

            

	void setup(){
		pinMode(9, OUTPUT); // red_led [Actuator]
		pinMode(8, INPUT); // button [Sensor]
		screen.begin(16, 2); // screen [LCD]
	}
	void loop() {
			switch(currentState){

				case off:
					digitalWrite(9,LOW);
					screen.setCursor(0, 0);
					screen.print("Hello, World!   ");
					screen.setCursor(0, 1);
					screen.print("                ");
		 			buttonBounceGuard = millis() - buttonLastDebounceTime > debounce;
					if( (digitalRead(8) == HIGH) && buttonBounceGuard) {
						buttonLastDebounceTime = millis();
						currentState = on;
					}
		
				break;
				case on:
					digitalWrite(9,HIGH);
					screen.setCursor(0, 0);
					screen.print("red light := ON ");
					screen.setCursor(0, 1);
					screen.print("push to turn off");
		 			buttonBounceGuard = millis() - buttonLastDebounceTime > debounce;
					if( (digitalRead(8) == HIGH) && buttonBounceGuard) {
						buttonLastDebounceTime = millis();
						currentState = off;
					}
		
				break;
		}
	}
	
