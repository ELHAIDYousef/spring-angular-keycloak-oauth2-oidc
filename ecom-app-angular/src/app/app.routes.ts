import { Routes } from '@angular/router';
import { Home } from './ui/home/home';
import { Products } from './ui/products/products';
import { Orders } from './ui/orders/orders';
import { OrderDetails } from './ui/order-details/order-details';

export const routes: Routes = [
  { path: '', component: Home },
  { path: 'products', component: Products },
  { path: 'orders', component: Orders },
  { path: 'order-details/:id', component: OrderDetails }
];
