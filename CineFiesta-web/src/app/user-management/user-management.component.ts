import { Component, OnInit } from '@angular/core';
import { TicketService } from '../ticket.service';
import { MatSnackBar } from '@angular/material/snack-bar';
import { UserAuthService } from '../user-auth.service';

interface AdminUser {
  userName: string;
  fullName: string;
  role: { roleName: string }[];
  enabled: boolean;
}

@Component({
  selector: 'app-user-management',
  templateUrl: './user-management.component.html',
  styleUrls: ['./user-management.component.css']
})
export class UserManagementComponent implements OnInit {
  users: AdminUser[] = [];
  loading = true;
  actionInProgress: { [key: string]: string } = {};

  /** Substring match on username, full name, and role names (case-insensitive). */
  searchText = '';
  /** All subscribers, or restrict by role. */
  roleFilter: 'all' | 'admin' | 'user' | 'managerFull' | 'managerLimited' = 'all';
  /** Filter by account enabled flag. */
  enabledFilter: 'all' | 'enabled' | 'disabled' = 'all';

  constructor(
    private ticketService: TicketService,
    private snackBar: MatSnackBar,
    private userAuthService: UserAuthService
  ) {}

  ngOnInit(): void {
    this.loadUsers();
  }

  get filteredUsers(): AdminUser[] {
    const q = (this.searchText || '').trim().toLowerCase();
    return this.users.filter(u => {
      if (this.roleFilter === 'admin' && !this.hasRoleName(u, 'Admin')) {
        return false;
      }
      if (this.roleFilter === 'user' && !this.hasRoleName(u, 'User')) {
        return false;
      }
      if (this.roleFilter === 'managerFull' && !this.hasRoleName(u, 'ManagerFull')) {
        return false;
      }
      if (this.roleFilter === 'managerLimited' && !this.hasRoleName(u, 'ManagerLimited')) {
        return false;
      }
      if (this.enabledFilter === 'enabled' && !u.enabled) {
        return false;
      }
      if (this.enabledFilter === 'disabled' && u.enabled) {
        return false;
      }
      if (!q) {
        return true;
      }
      const rolesStr = this.getRolesDisplay(u.role);
      const haystack = [u.userName || '', u.fullName || '', rolesStr].join(' ').toLowerCase();
      return haystack.includes(q);
    });
  }

  clearFilters(): void {
    this.searchText = '';
    this.roleFilter = 'all';
    this.enabledFilter = 'all';
  }

  loadUsers(): void {
    this.loading = true;
    this.ticketService.getAllUsers().subscribe(
      (data) => {
        this.users = data || [];
        this.loading = false;
      },
      () => {
        this.loading = false;
        this.snackBar.open('Failed to load users', 'Close', { duration: 3000 });
      }
    );
  }

  getRolesDisplay(role: { roleName: string }[]): string {
    if (!role || role.length === 0) return '-';
    return role.map(r => r.roleName).join(', ');
  }

  isAdmin(user: AdminUser): boolean {
    return this.hasRoleName(user, 'Admin');
  }

  hasRoleName(user: AdminUser, roleName: string): boolean {
    return user.role?.some(r => r.roleName === roleName) ?? false;
  }

  get isCallerMainAdmin(): boolean {
    return this.userAuthService.getRoles().some(r => r.roleName === 'Admin');
  }

  /** Full manager or main admin — can assign User / ManagerFull / ManagerLimited. */
  get canAssignStaffRoles(): boolean {
    return this.userAuthService.getRoles().some(
      r => r.roleName === 'Admin' || r.roleName === 'ManagerFull'
    );
  }

  toggleEnabled(user: AdminUser): void {
    const key = user.userName + '_enabled';
    this.actionInProgress[key] = 'enabled';
    const newEnabled = !user.enabled;
    this.ticketService.setUserEnabled(user.userName, newEnabled).subscribe(
      () => {
        user.enabled = newEnabled;
        delete this.actionInProgress[key];
        this.snackBar.open(`User ${newEnabled ? 'enabled' : 'disabled'}`, 'Close', { duration: 2000 });
      },
      () => {
        delete this.actionInProgress[key];
        this.snackBar.open('Action failed', 'Close', { duration: 3000 });
      }
    );
  }

  setRole(user: AdminUser, roleName: 'Admin' | 'User' | 'ManagerFull' | 'ManagerLimited'): void {
    const key = user.userName + '_role';
    this.actionInProgress[key] = roleName;
    this.ticketService.setUserRole(user.userName, roleName).subscribe(
      (updated) => {
        user.role = (updated as AdminUser).role || [{ roleName }];
        delete this.actionInProgress[key];
        this.snackBar.open(`Role set to ${roleName}`, 'Close', { duration: 2000 });
      },
      () => {
        delete this.actionInProgress[key];
        this.snackBar.open('Action failed', 'Close', { duration: 3000 });
      }
    );
  }

  isBusy(userName: string, action: string): boolean {
    return this.actionInProgress[userName + '_' + action] !== undefined;
  }
}
