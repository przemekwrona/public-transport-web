import { NgModule } from '@angular/core';
import { CommonModule } from '@angular/common';
import {LandingComponent} from "./landing.component";
import {FontAwesomeModule} from "@fortawesome/angular-fontawesome";
import {RolloutCalculatorComponent} from "./rollout-calculator/rollout-calculator.component";



@NgModule({
  imports: [
    CommonModule,
    FontAwesomeModule,
    RolloutCalculatorComponent
  ],
  declarations: [
    LandingComponent
  ],
  exports: [
    LandingComponent
  ]
})
export class LandingModule { }
