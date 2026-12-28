export type UserRole = 'CUSTOMER' | 'ADMIN';
export type ProductStatus = 'ACTIVE' | 'DRAFT' | 'ARCHIVED';
export type OrderStatus =
  | 'PENDING_PAYMENT'
  | 'CONFIRMED'
  | 'PROCESSING'
  | 'SHIPPED'
  | 'DELIVERED'
  | 'CANCELLED';
export type PaymentMethod = 'SIMULATED_CARD' | 'CARD' | 'BANK_TRANSFER' | 'WALLET';
export type PaymentStatus = 'PENDING' | 'AUTHORIZED' | 'CAPTURED' | 'FAILED' | 'REFUNDED' | 'VOIDED';
export type InventoryTransactionType =
  | 'INITIAL_STOCK'
  | 'RESTOCK'
  | 'SALE'
  | 'ORDER_CANCELLED'
  | 'ADJUSTMENT_IN'
  | 'ADJUSTMENT_OUT'
  | 'DAMAGE';

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface ApiErrorResponse {
  timestamp: string;
  status: number;
  errorCode: string;
  message: string;
  path: string;
  requestId?: string;
  fieldErrors?: Record<string, string>;
}

export interface User {
  id: string;
  email: string;
  fullName: string;
  role: UserRole;
  active: boolean;
  createdAt: string;
}

export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  expiresInSeconds: number;
  user: User;
}

export interface Category {
  id: string;
  name: string;
  slug: string;
  description?: string;
  active: boolean;
  productCount: number;
  createdAt: string;
}

export interface Product {
  id: string;
  sku: string;
  name: string;
  slug: string;
  description: string;
  price: number;
  currency: string;
  categoryId: string;
  categoryName: string;
  categorySlug: string;
  imageUrl?: string;
  status: ProductStatus;
  availableQuantity: number;
  reorderThreshold: number;
  inStock: boolean;
  lowStock: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface InventoryRecord {
  id: string;
  productId: string;
  sku: string;
  productName: string;
  categoryName: string;
  unitPrice: number;
  productStatus: ProductStatus;
  availableQuantity: number;
  reservedQuantity: number;
  reorderThreshold: number;
  warehouseLocation?: string;
  lowStock: boolean;
  outOfStock: boolean;
  updatedAt: string;
}

export interface InventoryTransaction {
  id: string;
  inventoryId: string;
  productId: string;
  productSku: string;
  productName: string;
  transactionType: InventoryTransactionType;
  quantityDelta: number;
  quantityBefore: number;
  quantityAfter: number;
  referenceType: string;
  referenceId?: string;
  reason: string;
  performedByEmail: string;
  createdAt: string;
}

export interface CartItem {
  id: string;
  productId: string;
  sku: string;
  productName: string;
  productSlug: string;
  categorySlug: string;
  imageUrl?: string;
  quantity: number;
  unitPrice: number;
  unitPriceSnapshot: number;
  priceChanged: boolean;
  availableQuantity: number;
  stockInsufficient: boolean;
  lineTotal: number;
}

export interface Cart {
  items: CartItem[];
  totalItems: number;
  estimatedSubtotal: number;
  estimatedTax: number;
  estimatedShipping: number;
  estimatedTotal: number;
  freeShippingThreshold: number;
  currency: string;
  hasStockIssues: boolean;
}

export interface ShippingAddress {
  recipient: string;
  line1: string;
  line2?: string;
  city: string;
  state?: string;
  postalCode: string;
  country: string;
}

export interface OrderItem {
  id: string;
  productId: string;
  productSku: string;
  productName: string;
  unitPrice: number;
  quantity: number;
  lineTotal: number;
}

export interface Payment {
  id: string;
  paymentReference: string;
  method: PaymentMethod;
  status: PaymentStatus;
  amount: number;
  currency: string;
  cardLast4?: string;
  processedAt?: string;
  refundedAt?: string;
}

export interface Order {
  id: string;
  orderNumber: string;
  customerId: string;
  customerName: string;
  customerEmail: string;
  status: OrderStatus;
  subtotalAmount: number;
  taxAmount: number;
  shippingAmount: number;
  totalAmount: number;
  currency: string;
  shippingAddress: ShippingAddress;
  notes?: string;
  cancelledReason?: string;
  cancelledAt?: string;
  items: OrderItem[];
  payment?: Payment;
  cancellable: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface CustomerSummary {
  id: string;
  email: string;
  fullName: string;
  role: UserRole;
  active: boolean;
  orderCount: number;
  totalSpent: number;
  createdAt: string;
}

export interface DashboardAnalytics {
  totalRevenue: number;
  totalActiveOrders: number;
  totalCancelledOrders: number;
  averageOrderValue: number;
  totalCustomers: number;
  activeProducts: number;
  lowStockProducts: number;
  outOfStockProducts: number;
  ordersByStatus: { status: OrderStatus; count: number }[];
  revenueTrend: { date: string; revenue: number; orderCount: number }[];
  topProducts: {
    productId: string;
    sku: string;
    productName: string;
    unitsSold: number;
    revenue: number;
  }[];
  lowStockAlerts: {
    productId: string;
    sku: string;
    productName: string;
    categoryName: string;
    availableQuantity: number;
    reorderThreshold: number;
    warehouseLocation?: string;
  }[];
  recentOrders: {
    orderId: string;
    orderNumber: string;
    customerName: string;
    customerEmail: string;
    status: OrderStatus;
    totalAmount: number;
    createdAt: string;
  }[];
}
