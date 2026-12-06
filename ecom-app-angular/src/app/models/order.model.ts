import { ProductItem } from './product-item.model';

export interface Order {
  id: string;
  date: string;
  state: 'PENDING' | 'CONFIRMED' | 'CANCELED' | 'EXECUTED';
  productItems: ProductItem[];
}
