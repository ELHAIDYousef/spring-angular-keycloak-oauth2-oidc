import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Order } from '../models/order.model';

@Injectable({ providedIn: 'root' })
export class OrderService {
  private readonly http = inject(HttpClient);

  getOrders(): Observable<Order[]> {
    return this.http.get<Order[]>(`${environment.orderUrl}/api/orders`);
  }

  getOrder(id: string): Observable<Order> {
    return this.http.get<Order>(`${environment.orderUrl}/api/orders/${id}`);
  }
}
