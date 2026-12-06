import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Order } from '../../models/order.model';
import { OrderService } from '../../services/order.service';

@Component({
  selector: 'app-order-details',
  imports: [DecimalPipe, RouterLink],
  templateUrl: './order-details.html',
  styleUrl: './order-details.css'
})
export class OrderDetails implements OnInit {
  private readonly orderService = inject(OrderService);
  private readonly route = inject(ActivatedRoute);

  protected readonly order = signal<Order | null>(null);
  protected readonly error = signal('');
  protected readonly total = computed(() =>
    (this.order()?.productItems ?? []).reduce((sum, item) => sum + item.price * item.quantity, 0)
  );

  ngOnInit(): void {
    const id = this.route.snapshot.params['id'];
    this.orderService.getOrder(id).subscribe({
      next: (order) => this.order.set(order),
      error: (err) => this.error.set('Cannot load the order (HTTP ' + err.status + ')')
    });
  }
}
