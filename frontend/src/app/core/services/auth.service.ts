import { Injectable, computed, signal } from '@angular/core';
import { Role } from '../models/role.model';

const TOKEN_KEY = 'auth_token';
const ROLES_KEY = 'auth_roles';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly token = signal<string | null>(localStorage.getItem(TOKEN_KEY));
  private readonly roles = signal<Role[]>(this.readRoles());

  readonly isLoggedIn = computed(() => !!this.token());
  readonly userRoles = this.roles.asReadonly();

  getToken(): string | null {
    return this.token();
  }

  setSession(token: string, roles: Role[]): void {
    localStorage.setItem(TOKEN_KEY, token);
    localStorage.setItem(ROLES_KEY, JSON.stringify(roles));
    this.token.set(token);
    this.roles.set(roles);
  }

  logout(): void {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(ROLES_KEY);
    this.token.set(null);
    this.roles.set([]);
  }

  hasAnyRole(allowed: readonly Role[]): boolean {
    return allowed.some((role) => this.roles().includes(role));
  }

  private readRoles(): Role[] {
    try {
      const stored = JSON.parse(localStorage.getItem(ROLES_KEY) ?? '[]');

      return Array.isArray(stored) ? stored : [];
    } catch {
      return [];
    }
  }
}
