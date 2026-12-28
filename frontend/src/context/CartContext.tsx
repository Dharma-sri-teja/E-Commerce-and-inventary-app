import { createContext, useCallback, useContext, useEffect, useState, type ReactNode } from 'react';
import { cartApi } from '../api/services';
import type { Cart } from '../types/api';
import { useAuth } from './AuthContext';

interface CartContextValue {
  cart: Cart | null;
  loading: boolean;
  itemCount: number;
  refreshCart: () => Promise<void>;
  addToCart: (productId: string, quantity?: number) => Promise<void>;
  updateQuantity: (productId: string, quantity: number) => Promise<void>;
  removeItem: (productId: string) => Promise<void>;
  clearCart: () => Promise<void>;
}

const CartContext = createContext<CartContextValue | null>(null);

export function CartProvider({ children }: { children: ReactNode }) {
  const { user } = useAuth();
  const [cart, setCart] = useState<Cart | null>(null);
  const [loading, setLoading] = useState(false);

  const refreshCart = useCallback(async () => {
    if (!user) {
      setCart(null);
      return;
    }
    setLoading(true);
    try {
      const data = await cartApi.get();
      setCart(data);
    } finally {
      setLoading(false);
    }
  }, [user]);

  useEffect(() => {
    if (user) {
      refreshCart().catch(() => setCart(null));
    } else {
      setCart(null);
    }
  }, [user, refreshCart]);

  const addToCart = useCallback(async (productId: string, quantity = 1) => {
    const data = await cartApi.addItem(productId, quantity);
    setCart(data);
  }, []);

  const updateQuantity = useCallback(async (productId: string, quantity: number) => {
    const data = await cartApi.updateItem(productId, quantity);
    setCart(data);
  }, []);

  const removeItem = useCallback(async (productId: string) => {
    const data = await cartApi.removeItem(productId);
    setCart(data);
  }, []);

  const clearCart = useCallback(async () => {
    await cartApi.clear();
    await refreshCart();
  }, [refreshCart]);

  return (
    <CartContext.Provider
      value={{
        cart,
        loading,
        itemCount: cart?.totalItems ?? 0,
        refreshCart,
        addToCart,
        updateQuantity,
        removeItem,
        clearCart,
      }}
    >
      {children}
    </CartContext.Provider>
  );
}

export function useCart() {
  const ctx = useContext(CartContext);
  if (!ctx) throw new Error('useCart must be used inside CartProvider');
  return ctx;
}
