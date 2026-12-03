import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { AuthService } from './auth.service';
import { environment } from '../../../environments/environment';

@Injectable({ providedIn: 'root' })
export class NotificationService {
  private http = inject(HttpClient);
  private auth = inject(AuthService);
  private url = `${environment.apiUrl}/notifications`;
  private options() { return { headers: { Authorization: `Bearer ${this.auth.getToken() || ''}` } }; }
  list(): Observable<any[]> { return this.http.get<any[]>(this.url, this.options()); }
  markRead(id: number): Observable<any> { return this.http.put(`${this.url}/${id}/read`, {}, this.options()); }
  markAllRead(): Observable<any> { return this.http.put(`${this.url}/read-all`, {}, this.options()); }
}
