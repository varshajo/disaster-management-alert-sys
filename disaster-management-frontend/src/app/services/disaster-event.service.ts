import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { map } from 'rxjs/operators';
import { DisasterEventDTO, DisasterSummaryDTO } from '../models/disaster-event.model';

export type { DisasterEventDTO, DisasterSummaryDTO } from '../models/disaster-event.model';

@Injectable({
  providedIn: 'root'
})
export class DisasterEventService {
  private apiUrl = 'http://localhost:8080/api';

  constructor(private http: HttpClient) {}

  getPendingAlerts(): Observable<DisasterEventDTO[]> {
    console.log('=== DEBUG: getPendingAlerts called ===');
    const url = `${this.apiUrl}/admin/disasters/pending`;
    console.log('=== DEBUG: URL:', url);
    console.log('=== DEBUG: Token in localStorage:', localStorage.getItem('token') ? 'EXISTS' : 'MISSING');
    
    return this.http.get<DisasterEventDTO[]>(url).pipe(
      map(response => {
        console.log('=== DEBUG: Response from backend:', response);
        return response;
      })
    );
  }

  approveAlert(id: number): Observable<any> {
    return this.http.put(`${this.apiUrl}/admin/disasters/${id}/approve`, {});
  }

  rejectAlert(id: number): Observable<any> {
    return this.http.put(`${this.apiUrl}/admin/disasters/${id}/reject`, {});
  }

  deleteAlert(id: number): Observable<any> {
    return this.http.delete(`${this.apiUrl}/admin/disasters/${id}`);
  }

  getDisasterSummary(): Observable<DisasterSummaryDTO> {
    return this.http.get<DisasterSummaryDTO>(`${this.apiUrl}/disasters/summary`);
  }

  getVerifiedAlerts(filters?: any): Observable<DisasterEventDTO[]> {
    // Use the actual public API endpoint
    let url = `${this.apiUrl}/disasters`;
    
    // Add query parameters for filtering if provided
    if (filters) {
      const params = new URLSearchParams();
      if (filters.disasterType) params.append('disasterType', filters.disasterType);
      if (filters.severity) params.append('severity', filters.severity);
      if (filters.locationName) params.append('locationName', filters.locationName);
      if (filters.startDate) params.append('startDate', filters.startDate);
      if (filters.endDate) params.append('endDate', filters.endDate);
      
      if (params.toString()) {
        url += '?' + params.toString();
      }
    }
    
    console.log('=== DEBUG: getVerifiedAlerts URL:', url);
    
    return this.http.get<DisasterEventDTO[]>(url).pipe(
      map(response => {
        console.log('=== DEBUG: Response from public API:', response);
        return response;
      })
    );
  }
}
