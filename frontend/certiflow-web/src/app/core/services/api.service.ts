import { Injectable } from '@angular/core';
import { HttpClient, HttpParams, HttpHeaders } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '@env/environment';

@Injectable({
  providedIn: 'root',
})
export class ApiService {
  private apiUrl = environment.apiUrl;

  constructor(private http: HttpClient) {}

  get<T>(path: string, params?: HttpParams): Observable<T> {
    return this.http.get<T>(`${this.apiUrl}${path}`, {
      params,
      headers: this.getHeaders(),
    });
  }

  post<T>(path: string, body?: any): Observable<T> {
    return this.http.post<T>(`${this.apiUrl}${path}`, body, {
      headers: this.getHeaders(),
    });
  }

  put<T>(path: string, body?: any): Observable<T> {
    return this.http.put<T>(`${this.apiUrl}${path}`, body, {
      headers: this.getHeaders(),
    });
  }

  patch<T>(path: string, body?: any): Observable<T> {
    return this.http.patch<T>(`${this.apiUrl}${path}`, body, {
      headers: this.getHeaders(),
    });
  }

  delete<T>(path: string): Observable<T> {
    return this.http.delete<T>(`${this.apiUrl}${path}`, {
      headers: this.getHeaders(),
    });
  }

  upload<T>(path: string, file: File, additionalFields?: Record<string, string>): Observable<T> {
    const formData = new FormData();
    formData.append('file', file);
    if (additionalFields) {
      Object.entries(additionalFields).forEach(([key, value]) => {
        formData.append(key, value);
      });
    }
    return this.http.post<T>(`${this.apiUrl}${path}`, formData, {
      headers: this.getHeaders(false),
    });
  }

  private getHeaders(includeContentType?: boolean): HttpHeaders {
    let headers = new HttpHeaders();
    if (!includeContentType) {
      headers = headers.set('Content-Type', 'application/json');
    }
    return headers;
  }
}
