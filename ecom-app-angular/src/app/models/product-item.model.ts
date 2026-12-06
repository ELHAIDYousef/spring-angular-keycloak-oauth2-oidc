import { Product } from './product.model';

export interface ProductItem {
  id: number;
  productId: string;
  price: number;
  quantity: number;
  product: Product | null;
}
