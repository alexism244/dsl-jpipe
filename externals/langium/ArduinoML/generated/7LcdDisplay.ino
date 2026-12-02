
//Wiring code generated from an ArduinoML model
// Application name: LcdDisplay

#include <LiquidCrystal.h>

long debounce = 200;
enum STATE {off, on};

STATE currentState = off;
LiquidCrystal screen(2, 3, 4, 5, 6, 7, 8); // bus 1

bool buttonBounceGuard = false;
long buttonLastDebounceTime = 0;

            

	void setup(){
		pinMode(11, OUTPUT); // red_led [Actuator]
		pinMode(10, INPUT); // button [Sensor]
		screen.begin(16, 2); // screen [LCD]
	}
	void loop() {
			switch(currentState){

				case off:
					digitalWrite(11,LOW);
					screen.setCursor(0, 0);
					screen.print("Hello, World!   ");
					screen.setCursor(0, 1);
					screen.print("                ");
		 			buttonBounceGuard = millis() - buttonLastDebounceTime > debounce;
					if( (digitalRead(10) == HIGH) && buttonBounceGuard) {
						buttonLastDebounceTime = millis();
						currentState = on;
					}
		
				break;
				case on:
					digitalWrite(11,HIGH);
					screen.setCursor(0, 0);
					screen.print("red light := ON ");
					screen.setCursor(0, 1);
					screen.print("push to turn off");
		 			buttonBounceGuard = millis() - buttonLastDebounceTime > debounce;
					if( (digitalRead(10) == HIGH) && buttonBounceGuard) {
						buttonLastDebounceTime = millis();
						currentState = off;
					}
		
				break;
		}
	}
	
