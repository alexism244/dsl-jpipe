
//Wiring code generated from an ArduinoML model
// Application name: LcdBrickState

#include <LiquidCrystal.h>

long debounce = 200;
enum STATE {off, on};

STATE currentState = off;
LiquidCrystal screen(2, 3, 4, 5, 6, 7, 8); // bus 1

bool buttonBounceGuard = false;
long buttonLastDebounceTime = 0;

            

	void setup(){
		pinMode(10, INPUT); // button [Sensor]
		pinMode(11, OUTPUT); // red_led [Actuator]
		screen.begin(16, 2); // screen [LCD]
	}
	void loop() {
			switch(currentState){

				case off:
					digitalWrite(11,LOW);
					screen.setCursor(0, 0);
					screen.print(digitalRead(11) == HIGH ? "red light := ON " : "red light := OFF");
					screen.setCursor(0, 1);
					screen.print("                ");
		 			buttonBounceGuard = millis() - buttonLastDebounceTime > debounce;
					if( (digitalRead(10) == HIGH) && buttonBounceGuard) {
						buttonLastDebounceTime = millis();
						currentState = on;
					}
		
				break;
				case on:
					screen.setCursor(0, 0);
					screen.print("push button :=  ");
					screen.setCursor(0, 1);
					screen.print(digitalRead(10) == HIGH ? "ON              " : "OFF             ");
					digitalWrite(11,HIGH);
		 			buttonBounceGuard = millis() - buttonLastDebounceTime > debounce;
					if( (digitalRead(10) == HIGH) && buttonBounceGuard) {
						buttonLastDebounceTime = millis();
						currentState = off;
					}
		
				break;
		}
	}
	
