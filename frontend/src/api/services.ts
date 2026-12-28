import { apiClient } from './client';
import type {
  AuthResponse,
  Cart,
  Category,
  CustomerSummary,
  DashboardAnalytics,
  InventoryRecord,
  InventoryTransaction,
  InventoryTransactionType,
  Order,
  OrderStatus,
  PageResponse,
  PaymentMethod,
  Product,
  ProductStatus,
  ShippingAddress,
  User,
  UserRole,
} from '../types/api';

export const authApi = {
  register: async (payload: { fullName: string; email: string; password: string }) => {
    const { data } = await apiClient.post<AuthResponse>('/auth/register', payload);
    return data;
  },
  login: async (payload: { email: string; password: string }) => {
    const { data } = await apiClient.post<AuthResponse>('/auth/login', payload);
    return data;
  },
  me: async () => {
    const { data } = await apiClient.get<User>('/auth/me');
    return data;
  },
};

export interface ProductQueryParams {
  q?: string;
  categoryId?: string;
  category?: string;
  minPrice?: number;
  maxPrice?: number;
  inStockOnly?: boolean;
  sort?: string;
  page?: number;
  size?: number;
}

export const catalogApi = {
  listCategories: async () => {
    const { data } = await apiClient.get<Category[]>('/categories');
    return data;
  },
  listProducts: async (params: ProductQueryParams) => {
    const { data } = await apiClient.get<PageResponse<Product>>('/products', { params });
    return data;
  },
  getProductBySlug: async (slug: string) => {
    const { data } = await apiClient.get<Product>(`/products/slug/${encodeURIComponent(slug)}`);
    return data;
  },
};

export const cartApi = {
  get: async () => {
    const { data } = await apiClient.get<Cart>('/cart');
    return data;
  },
  addItem: async (productId: string, quantity: number) => {
    const { data } = await apiClient.post<Cart>('/cart/items', { productId, quantity });
    return data;
  },
  updateItem: async (productId: string, quantity: number) => {
    const { data } = await apiClient.put<Cart>(`/cart/items/${productId}`, { quantity });
    return data;
  },
  removeItem: async (productId: string) => {
    const { data } = await apiClient.delete<Cart>(`/cart/items/${productId}`);
    return data;
  },
  clear: async () => {
    await apiClient.delete('/cart');
  },
};

export const orderApi = {
  placeOrder: async (
    idempotencyKey: string,
    payload: {
      shippingAddress: ShippingAddress;
      paymentMethod: PaymentMethod;
      cardLast4?: string;
      notes?: string;
    }
  ): Promise<{ order: Order; replayed: boolean }> => {
    const response = await apiClient.post<Order>('/orders', payload, {
      headers: { 'Idempotency-Key': idempotencyKey },
    });
    const replayed = response.headers['idempotency-replayed'] === 'true';
    return { order: response.data, replayed };
  },
  listMyOrders: async (page = 0, size = 10) => {
    const { data } = await apiClient.get<PageResponse<Order>>('/orders', { params: { page, size } });
    return data;
  },
  getOrder: async (orderId: string) => {
    const { data } = await apiClient.get<Order>(`/orders/${orderId}`);
    return data;
  },
  cancelOrder: async (orderId: string, reason?: string) => {
    const { data } = await apiClient.post<Order>(`/orders/${orderId}/cancel`, { reason });
    return data;
  },
};

export const adminApi = {
  getAnalytics: async (days = 14) => {
    const { data } = await apiClient.get<DashboardAnalytics>('/admin/analytics/dashboard', { params: { days } });
    return data;
  },

  // Categories
  listCategories: async () => {
    const { data } = await apiClient.get<Category[]>('/admin/categories');
    return data;
  },
  createCategory: async (payload: { name: string; slug?: string; description?: string; active?: boolean }) => {
    const { data } = await apiClient.post<Category>('/admin/categories', payload);
    return data;
  },
  updateCategory: async (
    id: string,
    payload: { name: string; slug?: string; description?: string; active?: boolean }
  ) => {
    const { data } = await apiClient.put<Category>(`/admin/categories/${id}`, payload);
    return data;
  },

  // Products
  listProducts: async (params: {
    q?: string;
    categoryId?: string;
    status?: ProductStatus;
    page?: number;
    size?: number;
  }) => {
    const { data } = await apiClient.get<PageResponse<Product>>('/admin/products', { params });
    return data;
  },
  createProduct: async (payload: {
    sku: string;
    name: string;
    slug?: string;
    description: string;
    price: number;
    categoryId: string;
    imageUrl?: string;
    status: ProductStatus;
    initialStock: number;
    reorderThreshold: number;
    warehouseLocation?: string;
  }) => {
    const { data } = await apiClient.post<Product>('/admin/products', payload);
    return data;
  },
  updateProduct: async (
    id: string,
    payload: {
      sku: string;
      name: string;
      slug?: string;
      description: string;
      price: number;
      categoryId: string;
      imageUrl?: string;
      status: ProductStatus;
    }
  ) => {
    const { data } = await apiClient.put<Product>(`/admin/products/${id}`, payload);
    return data;
  },
  archiveProduct: async (id: string) => {
    await apiClient.delete(`/admin/products/${id}`);
  },

  // Inventory
  listInventory: async (params: {
    q?: string;
    lowStockOnly?: boolean;
    outOfStockOnly?: boolean;
    page?: number;
    size?: number;
  }) => {
    const { data } = await apiClient.get<PageResponse<InventoryRecord>>('/admin/inventory', { params });
    return data;
  },
  adjustStock: async (
    productId: string,
    payload: { type: InventoryTransactionType; quantity: number; reason: string }
  ) => {
    const { data } = await apiClient.post<InventoryRecord>(`/admin/inventory/${productId}/adjust`, payload);
    return data;
  },
  updateInventorySettings: async (
    productId: string,
    payload: { reorderThreshold: number; warehouseLocation?: string }
  ) => {
    const { data } = await apiClient.patch<InventoryRecord>(`/admin/inventory/${productId}/settings`, payload);
    return data;
  },
  listTransactions: async (params: {
    productId?: string;
    type?: InventoryTransactionType;
    page?: number;
    size?: number;
  }) => {
    const { data } = await apiClient.get<PageResponse<InventoryTransaction>>('/admin/inventory/transactions', {
      params,
    });
    return data;
  },

  // Orders
  listOrders: async (params: { status?: OrderStatus; q?: string; page?: number; size?: number }) => {
    const { data } = await apiClient.get<PageResponse<Order>>('/admin/orders', { params });
    return data;
  },
  updateOrderStatus: async (orderId: string, status: OrderStatus, reason?: string) => {
    const { data } = await apiClient.patch<Order>(`/admin/orders/${orderId}/status`, { status, reason });
    return data;
  },

  // Customers / Users
  listUsers: async (params: { q?: string; role?: UserRole; active?: boolean; page?: number; size?: number }) => {
    const { data } = await apiClient.get<PageResponse<CustomerSummary>>('/admin/users', { params });
    return data;
  },
  updateUserStatus: async (userId: string, active: boolean) => {
    const { data } = await apiClient.patch<CustomerSummary>(`/admin/users/${userId}/status`, { active });
    return data;
  },
  updateUserRole: async (userId: string, role: UserRole) => {
    const { data } = await apiClient.patch<CustomerSummary>(`/admin/users/${userId}/role`, { role });
    return data;
  },
};
