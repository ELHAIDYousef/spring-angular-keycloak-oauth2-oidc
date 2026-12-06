import { Component, inject, OnInit, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Order } from '../../models/order.model';
import { OrderService } from '../../services/order.service';

@Component({
  selector: 'app-orders',
  imports: [],
  templateUrl: './orders.html',
  styleUrl: './orders.css'
})
export class Orders implements OnInit {
  private readonly orderService = inject(OrderService);
  private readonly router = inject(Router);

  protected readonly orders = signal<Order[]>([]);
  protected readonly error = signal('');

  ngOnInit(): void {
    this.orderService.getOrders().subscribe({
      next: (orders) => this.orders.set(orders),
      error: (err) => this.error.set('Cannot load orders (HTTP ' + err.status + ')')
    });
  }

  getOrderDetails(order: Order): void {
    this.router.navigateByUrl('/order-details/' + order.id);
  }
}
