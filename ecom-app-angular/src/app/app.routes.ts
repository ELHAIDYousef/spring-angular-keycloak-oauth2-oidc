import { Routes } from '@angular/router';
import { canActivateAuthRole } from './guards/authorization.guard';
import { Home } from './ui/home/home';
import { Products } from './ui/products/products';
import { Orders } from './ui/orders/orders';
import { OrderDetails } from './ui/order-details/order-details';
import { NotAuthorized } from './ui/not-authorized/not-authorized';

export const routes: Routes = [
  { path: '', component: Home },
  { path: 'products', component: Products, canActivate: [canActivateAuthRole], data: { role: 'ADMIN' } },
  { path: 'orders', component: Orders, canActivate: [canActivateAuthRole], data: { role: 'USER' } },
  { path: 'order-details/:id', component: OrderDetails, canActivate: [canActivateAuthRole], data: { role: 'USER' } },
  { path: 'not-authorized', component: NotAuthorized }
];
