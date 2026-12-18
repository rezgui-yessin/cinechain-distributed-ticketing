import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, tap, BehaviorSubject, throwError } from 'rxjs';
import { AuthResponse, LoginRequest, RegisterRequest } from '../models/user.model';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly API_URL = '/api/auth';
  private currentUserSubject = new BehaviorSubject<AuthResponse | null>(null);
  currentUser$ = this.currentUserSubject.asObservable();

  constructor(private http: HttpClient, private router: Router) {
    const stored = localStorage.getItem('cinechain_user');
    if (stored) {
      try {
        this.currentUserSubject.next(JSON.parse(stored));
      } catch (e) {
        localStorage.removeItem('cinechain_user');
      }
    }
  }

  login(request: LoginRequest): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.API_URL}/login`, request).pipe(
      tap(response => {
        localStorage.setItem('cinechain_token', response.accessToken);
        localStorage.setItem('cinechain_user', JSON.stringify(response));
        this.currentUserSubject.next(response);
      })
    );
  }

  register(request: RegisterRequest): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.API_URL}/register`, request).pipe(
      tap(response => {
        localStorage.setItem('cinechain_token', response.accessToken);
        localStorage.setItem('cinechain_user', JSON.stringify(response));
        this.currentUserSubject.next(response);
      })
    );
  }

  refreshToken(): Observable<AuthResponse> {
    const refresh = this.getCurrentUser()?.refreshToken;
    if (!refresh) {
      return throwError(() => new Error('No refresh token available'));
    }
    return this.http.post<AuthResponse>(`${this.API_URL}/refresh`, { refreshToken: refresh }).pipe(
      tap(response => {
        localStorage.setItem('cinechain_token', response.accessToken);
        localStorage.setItem('cinechain_user', JSON.stringify(response));
        this.currentUserSubject.next(response);
      })
    );
  }

  logout(): void {
    localStorage.removeItem('cinechain_token');
    localStorage.removeItem('cinechain_user');
    this.currentUserSubject.next(null);
    this.router.navigate(['/login']);
  }

  getToken(): string | null {
    return localStorage.getItem('cinechain_token');
  }

  getCurrentUser(): AuthResponse | null {
    return this.currentUserSubject.value;
  }

  isAuthenticated(): boolean {
    return !!this.getToken();
  }

  isAdmin(): boolean {
    return this.getCurrentUser()?.role === 'ADMIN';
  }

  isCustomer(): boolean {
    return this.getCurrentUser()?.role === 'CUSTOMER';
  }

  getProfile(): Observable<any> {
    return this.http.get<any>('/api/customer/profile');
  }

  updateProfile(data: { firstName: string; lastName: string; phone?: string; preferredCinema?: string }): Observable<any> {
    return this.http.put<any>('/api/customer/profile', data).pipe(
      tap(updated => {
        const current = this.getCurrentUser();
        if (current) {
          const merged = {
            ...current,
            firstName: updated.firstName ?? data.firstName,
            lastName: updated.lastName ?? data.lastName
          };
          localStorage.setItem('cinechain_user', JSON.stringify(merged));
          this.currentUserSubject.next(merged);
        }
      })
    );
  }

  getPreferences(): Observable<{ preferencesJson: string }> {
    return this.http.get<{ preferencesJson: string }>('/api/customer/profile/preferences');
  }

  savePreferences(preferencesJson: string): Observable<{ message: string }> {
    return this.http.put<{ message: string }>('/api/customer/profile/preferences', { preferencesJson });
  }

  changePassword(data: { currentPassword: string; newPassword: string }): Observable<{ message: string }> {
    return this.http.put<{ message: string }>('/api/customer/profile/password', data);
  }

  forgotPassword(email: string): Observable<{ message: string }> {
    return this.http.post<{ message: string }>(`${this.API_URL}/forgot-password`, { email });
  }

  redirectAfterLogin(role: string): void {
    if (role === 'ADMIN') {
      this.router.navigate(['/admin/dashboard']);
    } else {
      this.router.navigate(['/customer/dashboard']);
    }
  }
}
