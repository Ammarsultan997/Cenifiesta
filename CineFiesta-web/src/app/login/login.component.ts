import { Component, OnInit } from '@angular/core';
import { NgForm } from '@angular/forms';
import { Router } from '@angular/router';
import { UserAuthService } from '../user-auth.service';
import { UserService } from '../user.service';

@Component({
  selector: 'app-login',
  templateUrl: './login.component.html',
  styleUrls: ['./login.component.css']
})
export class LoginComponent implements OnInit {
  msg: string | undefined;

  constructor(
    private userService: UserService,
    private userAuthService: UserAuthService,
    private router: Router
  ) {}

  ngOnInit(): void {}

  login(loginForm: NgForm) {
    this.userService.login(loginForm.value).subscribe(
      (response: any) => {
        this.userAuthService.setRoles(response.user.role);
        this.userAuthService.setToken(response.jwtToken);
        const role = response.user.role[0].roleName;
        if (role === 'Admin' || role === 'ManagerFull' || role === 'ManagerLimited') {
          this.router.navigate(['/admin']);
        } else if (role === 'User') {
          this.router.navigate(['/user']);
        } else {
          this.msg = "Entered Credentials are incorrect";
        }
      },
      (error) => {
        this.msg = error?.error?.message || "Entered Credentials are incorrect, Please try again!!";
        console.log(error);
      }
    );
  }

  registerUser() {
    this.router.navigate(['/userReg']);
  }
}