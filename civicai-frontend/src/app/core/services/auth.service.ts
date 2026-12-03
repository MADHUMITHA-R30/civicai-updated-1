import { Injectable, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap } from 'rxjs';
import { AuthResponse, User } from '../models/all.models';
import { environment } from '../../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  private apiUrl = `${environment.apiUrl}/auth`;
  
  currentUser = signal<AuthResponse | null>(null);

  constructor(private http: HttpClient) {
    const saved = localStorage.getItem('civicai_user');
    if (saved) {
      try {
        const user = JSON.parse(saved) as AuthResponse;
        if (this.isTokenExpired(user.token)) {
          localStorage.removeItem('civicai_user');
        } else {
          this.currentUser.set(user);
        }
      } catch (e) {
        localStorage.removeItem('civicai_user');
      }
    }
  }

  private storeSession(user: AuthResponse): AuthResponse {
    localStorage.setItem('civicai_user', JSON.stringify(user));
    this.currentUser.set(user);
    return user;
  }

  login(identifier: string, password: string): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.apiUrl}/login`, { identifier, password }).pipe(
      tap(user => this.storeSession(user))
    );
  }

  citizenLogin(name: string, mobile: string): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.apiUrl}/citizen/login`, { name, mobile }).pipe(
      tap(user => this.storeSession(user))
    );
  }

  changeAdminPassword(currentPassword: string, newPassword: string): Observable<any> {
    return this.http.post<any>(`${this.apiUrl}/change-password`, { currentPassword, newPassword }, {
      headers: { Authorization: `Bearer ${this.getToken() || ''}` }
    });
  }

  register(data: any): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.apiUrl}/citizen/register`, data).pipe(
      tap(user => this.storeSession(user))
    );
  }

  logout() {
    localStorage.removeItem('civicai_user');
    this.currentUser.set(null);
  }

  private isTokenExpired(token: string): boolean {
    try {
      const payloadPart = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
      const payload = JSON.parse(atob(payloadPart));
      return !payload.exp || payload.exp * 1000 <= Date.now();
    } catch {
      return true;
    }
  }

  isLoggedIn(): boolean {
    const user = this.currentUser();
    if (!user) return false;
    if (this.isTokenExpired(user.token)) {
      this.logout();
      return false;
    }
    return true;
  }

  getRole(): string | null {
    return this.currentUser()?.role || null;
  }

  getDepartmentId(): number | undefined {
    return this.currentUser()?.departmentId;
  }

  getToken(): string | null {
    if (!this.isLoggedIn()) return null;
    return this.currentUser()?.token || null;
  }
}
