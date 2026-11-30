
//Wiring code generated from an ArduinoML model
// Application name: LcdBrickState

long debounce = 200;
enum STATE {off, on};

STATE currentState = off;

#include <LiquidCrystal.h>
LiquidCrystal screen(10, 11, 12, 13, 14, 15, 16); // bus 2

bool buttonBounceGuard = false;
long buttonLastDebounceTime = 0;

            

	void setup(){
		pinMode(8, INPUT); // button [Sensor]
		pinMode(9, OUTPUT); // red_led [Actuator]
		screen.begin(16, 2); // screen [LCD]
	}
	void loop() {
			switch(currentState){

				case off:
					digitalWrite(9,LOW);
					screen.setCursor(0, 0);
					screen.print(digitalRead(9) == HIGH ? "red light := ON " : "red light := OFF");
					screen.setCursor(0, 1);
					screen.print("                ");
		 			buttonBounceGuard = millis() - buttonLastDebounceTime > debounce;
					if( (digitalRead(8) == HIGH) && buttonBounceGuard) {
						buttonLastDebounceTime = millis();
						currentState = on;
					}
		
				break;
				case on:
					screen.setCursor(0, 0);
					screen.print("push button :=  ");
					screen.setCursor(0, 1);
					screen.print(digitalRead(8) == HIGH ? "ON              " : "OFF             ");
					digitalWrite(9,HIGH);
		 			buttonBounceGuard = millis() - buttonLastDebounceTime > debounce;
					if( (digitalRead(8) == HIGH) && buttonBounceGuard) {
						buttonLastDebounceTime = millis();
						currentState = off;
					}
		
				break;
		}
	}
	
