import { Component, OnInit } from '@angular/core';
import { UserService } from '../user.service';

@Component({
  selector: 'app-admin',
  templateUrl: './admin.component.html',
  styleUrls: ['./admin.component.css']
})
export class AdminComponent implements OnInit {
  msg: string | undefined;

  constructor(private userService: UserService) {}

  ngOnInit(): void {
    this.forAdmin();
  }

  forAdmin() {
    this.userService.forAdmin().subscribe(
      (response) => {
        console.log(response);
        this.msg = response;
      },
      (error) => console.log(error)
    );
  }
}