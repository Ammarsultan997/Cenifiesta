import { Injectable } from '@angular/core';

@Injectable({
  providedIn: 'root'
})
export class UserAuthService {
  constructor() {}

  public setRoles(roles: any[]) {
    localStorage.setItem("roles", JSON.stringify(roles));
  }

  public getRoles(): any[] {
    return JSON.parse(localStorage.getItem("roles") || '[]');
  }

  public setToken(jwtToken: string) {
    localStorage.setItem("jwtToken", jwtToken);
  }

  public getToken(): string | null {
    return localStorage.getItem("jwtToken");
  }

  public clear() {
    localStorage.clear();
  }

  public isLoggedIn(): boolean {
    return !!this.getRoles().length && !!this.getToken();
  }

  public isAdmin(): boolean {
    const roles = this.getRoles();
    return roles.some(role => role.roleName === 'Admin');
  }

  /** Main admin or any manager tier (back-office staff). */
  public isStaff(): boolean {
    const roles = this.getRoles();
    return roles.some(role =>
      role.roleName === 'Admin' || role.roleName === 'ManagerFull' || role.roleName === 'ManagerLimited');
  }

  public isManagerFull(): boolean {
    return this.getRoles().some(role => role.roleName === 'ManagerFull');
  }

  public isManagerLimited(): boolean {
    return this.getRoles().some(role => role.roleName === 'ManagerLimited');
  }

  public isUser(): boolean {
    const roles = this.getRoles();
    return roles.some(role => role.roleName === 'User');
  }
}