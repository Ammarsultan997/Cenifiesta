import { Component } from '@angular/core';
import { UserAuthService } from './user-auth.service';

@Component({
  selector: 'app-root',
  templateUrl: './app.component.html',
  styleUrls: ['./app.component.css']
})
export class AppComponent {
  title = 'CineFiesta';
  currentYear = new Date().getFullYear();

  constructor(public userAuthService: UserAuthService) {}

  isLoggedIn(): boolean {
    return this.userAuthService.isLoggedIn();
  }
}
