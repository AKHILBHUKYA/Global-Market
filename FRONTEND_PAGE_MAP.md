# Modern Enterprise Frontend Architecture & Page Map Specification

## 1. Executive Summary & UI Architecture Overview

The Global Commerce & Marketing Platform frontend is designed as a high-performance, responsive, micro-frontend ready architecture built on **React 18**, **TypeScript 5.x**, **Vite 5.x**, and **Tailwind CSS**. It serves three distinct user portals:
1. **Customer Storefront Portal**: Self-service B2C/B2B headless shopping web app (optimized for sub-second Core Web Vitals, SSR/SSG hybrid capabilities via Vite/SSR).
2. **Merchant & Tenant Admin Portal**: Comprehensive management console for catalog, inventory, order processing, party management, and multi-tenant administration.
3. **Marketing & CRM Automation Portal**: Specialized visual builder for campaign orchestration, customer segment generation, email/SMS template creation, and real-time analytics.

### State Management & Data Fetching Matrix

| Layer | Library / Pattern | Primary Responsibilities |
| :--- | :--- | :--- |
| **Global Client State** | **Zustand 4.x** | Tenant context, user authentication tokens, active store configuration, shopping cart state, UI theme & modal dialog states. |
| **Server State & Cache** | **TanStack Query v5** (React Query) | Server data fetching, auto-refetching, query deduplication, optimistic updates, background caching, dynamic pagination. |
| **Form State & Validation** | **React Hook Form 7.x + Zod** | Form inputs, complex nested order/product schema validation, high-performance zero-re-render form controls. |
| **Component Styling** | **Tailwind CSS 3.x + Shadcn UI / Radix Primitives** | Unstyled accessible primitives, atomic utility classes, design system tokens, dark/light theme switching. |

---

## 2. Directory Layout & Application Structure

```
frontend/
├── public/
│   ├── favicon.ico
│   └── assets/
├── src/
│   ├── api/                          # OpenAPI / gRPC Generated API Clients
│   │   ├── authClient.ts
│   │   ├── catalogClient.ts
│   │   ├── orderClient.ts
│   │   └── marketingClient.ts
│   ├── assets/                       # Static SVGs, images, fonts
│   ├── components/                   # Shared Atomic Design Components
│   │   ├── ui/                       # Radix / Shadcn primitives (Button, Modal, Input, Table)
│   │   ├── common/                   # Global Navbar, Footer, TenantSelector, LoadingSpinner
│   │   └── layout/                   # MainLayout, AdminLayout, AuthLayout
│   ├── features/                     # Feature-Driven Bounded Context Modules
│   │   ├── auth/                     # Login, MFA, Password Reset, SSO
│   │   ├── catalog/                  # Product Grid, Faceted Filters, Product Detail (PDP)
│   │   ├── cart/                     # MiniCart, Cart Drawer, Inventory Reservation
│   │   ├── checkout/                 # Shipping, Payment Gateway Integration, Order Summary
│   │   ├── admin-orders/             # Order Table, Status Transition Modal, Fulfillment
│   │   └── marketing-builder/        # Drag-and-Drop Workflow Canvas, Segment Filters
│   ├── hooks/                        # Custom React Hooks & React Query Hooks
│   │   ├── useAuth.ts
│   │   ├── useTenant.ts
│   │   ├── useCatalogQuery.ts
│   │   └── useOrderMutation.ts
│   ├── routes/                       # React Router v6 Config & Route Guards
│   │   ├── AppRoutes.tsx
│   │   ├── ProtectedRoute.tsx
│   │   └── TenantGuard.tsx
│   ├── store/                        # Zustand Global State Stores
│   │   ├── useAuthStore.ts
│   │   ├── useTenantStore.ts
│   │   └── useCartStore.ts
│   ├── types/                        # TypeScript Interfaces & API Schemas
│   │   ├── entityTypes.ts
│   │   ├── apiTypes.ts
│   │   └── tenantTypes.ts
│   ├── utils/                        # Currency formatters, Date tools, JWT parsers
│   ├── App.tsx
│   └── main.tsx
├── package.json
├── tsconfig.json
├── vite.config.ts
└── tailwind.config.js
```

---

## 3. Complete Page Map & Component Hierarchy

### 3.1. Customer Storefront Route Tree (`/storefront`)

```
/ (Home Page)
├── HeroBanner Carousel
├── Featured Categories Grid
├── Dynamic Personalization Rail (AI Recommended Products)
└── Footer (SEO Links, Currency / Language Picker)

/catalog (Product Catalog & Search)
├── SearchHeader (Fuzzy Search Input + Auto-complete)
├── FacetedFilterSidebar
│   ├── CategoryTreeFilter
│   ├── PriceRangeSlider
│   ├── BrandCheckboxGroup
│   └── InStockOnlyToggle
└── ProductGrid
    ├── ProductCard (Image, SKU, Rating, ATP Stock Badge, Add-To-Cart)
    └── PaginationBar / Infinite Scroll Trigger

/product/:sku (Product Detail Page - PDP)
├── ProductImageGallery (Zoom, Variant Selector Thumbnail)
├── ProductMetadata (Name, SKU, Price, Tax Disclaimer)
├── VariantSelector (Color, Size, Material Attribute Buttons)
├── InventoryAvailabilityBadge (Real-time ATP pre-reservation status)
├── AddToCartForm (Quantity Stepper, Buy Now Button)
└── ProductTabs (Description, Specifications Table, Customer Reviews)

/cart (Shopping Cart Drawer & View)
├── CartItemList
│   └── CartItemRow (SKU, Unit Price, Qty Adjustment, Remove Button)
├── InventoryReservationCountdown (15-min Redlock Hold Timer)
├── PromoCodeInput
└── OrderSummaryCard (Subtotal, Shipping Est, Estimated Tax, Total)

/checkout (Single Page Checkout Flow)
├── Step 1: Customer Identity / Guest Checkout
├── Step 2: Shipping Address & Carrier Method Selection
├── Step 3: Payment Gateway Component (Stripe / Credit Card / PayPal)
└── Step 4: Final Order Review & Place Order Button

/account/* (Customer Portal)
├── /account/orders (Order History List with Real-time Status Tracking)
├── /account/orders/:orderId (Order Detail, Shipment Tracking, Invoice Download)
└── /account/addresses (Address Book Management)
```

### 3.2. Merchant & Tenant Admin Portal Tree (`/admin`)

```
/admin/dashboard
├── KeyMetricCards (Gross Revenue, Active Orders, Low Stock Alerts, Conversion Rate)
├── RealtimeSalesChart (Recharts / Chart.js Time Series)
└── RecentOrdersTable (Quick Action: Mark Shipped, Refund)

/admin/catalog
├── ProductManagementTable (Sortable Columns, Bulk Status Actions, Flyway Sync Status)
├── ProductEditorModal (Multi-language Name, Price, SKU, Inventory Allocation)
└── CategoryTreeManager (Drag-and-Drop Category Hierarchy)

/admin/orders
├── OrderMasterGrid (Filter by Tenant, Status, Sales Channel, Date Range)
├── OrderDetailDrawer (Customer PII, Payment Processing Audit, Line Items)
└── FulfillmentDispatcherModal (Assign Warehouse Facility, Generate Shipping Label)

/admin/tenants (Super Admin Only)
├── TenantList (Tenant ID, Domain, Tier 1/2/3 Isolation Level, Provisioning Status)
└── ProvisionTenantModal (Trigger Flyway Schema Migration & Subdomain Setup)
```

### 3.3. Marketing & CRM Automation Portal Tree (`/marketing`)

```
/marketing/campaigns
├── CampaignList (Name, Status, Reach, Open Rate, Conversion Rate)
└── CampaignVisualEditor (Visual Workflow Canvas for Email/SMS Triggers)

/marketing/segments
├── CustomerSegmentBuilder (Filter Rules: e.g., "Placed > 3 Orders AND Total Spent > $500")
└── SegmentPopulationPreviewTable

/marketing/templates
└── WYSIWYG Email Template Editor (Drag-and-Drop Layout Elements, Dynamic Tags)
```

---

## 4. Production Zustand State Store Implementation

### 4.1. Auth & Multi-Tenant Context Store (`useAuthStore.ts`)

```typescript
import { create } from 'zustand';
import { persist, createJSONStorage } from 'zustand/middleware';

export interface UserParty {
  partyId: string;
  firstName: string;
  lastName: string;
  email: string;
  roles: string[];
}

interface AuthState {
  token: string | null;
  tenantId: string | null;
  user: UserParty | null;
  isAuthenticated: boolean;
  setAuth: (token: string, tenantId: string, user: UserParty) => void;
  clearAuth: () => void;
  switchTenant: (newTenantId: string) => void;
}

export const useAuthStore = create<AuthState>()(
  persist(
    (set) => ({
      token: null,
      tenantId: null,
      user: null,
      isAuthenticated: false,

      setAuth: (token: string, tenantId: string, user: UserParty) =>
        set({
          token,
          tenantId,
          user,
          isAuthenticated: true,
        }),

      clearAuth: () =>
        set({
          token: null,
          tenantId: null,
          user: null,
          isAuthenticated: false,
        }),

      switchTenant: (newTenantId: string) =>
        set((state) => ({
          tenantId: newTenantId,
        })),
    }),
    {
      name: 'global-commerce-auth-storage',
      storage: createJSONStorage(() => localStorage),
    }
  )
);
```

### 4.2. Reactive Shopping Cart Store (`useCartStore.ts`)

```typescript
import { create } from 'zustand';

export interface CartItem {
  productId: string;
  sku: string;
  name: string;
  unitPrice: number;
  quantity: number;
  imageUrl: string;
}

interface CartState {
  items: CartItem[];
  reservationToken: string | null;
  expiresAt: number | null;
  addItem: (item: CartItem) => void;
  removeItem: (productId: string) => void;
  updateQuantity: (productId: string, quantity: number) => void;
  setReservation: (token: string, ttlSeconds: number) => void;
  clearCart: () => void;
  getGrandTotal: () => number;
}

export const useCartStore = create<CartState>((set, get) => ({
  items: [],
  reservationToken: null,
  expiresAt: null,

  addItem: (newItem: CartItem) => {
    set((state) => {
      const existingIndex = state.items.findIndex(i => i.productId === newItem.productId);
      if (existingIndex > -1) {
        const updatedItems = [...state.items];
        updatedItems[existingIndex].quantity += newItem.quantity;
        return { items: updatedItems };
      }
      return { items: [...state.items, newItem] };
    });
  },

  removeItem: (productId: string) => {
    set((state) => ({
      items: state.items.filter((i) => i.productId !== productId),
    }));
  },

  updateQuantity: (productId: string, quantity: number) => {
    set((state) => ({
      items: state.items
        .map((item) => (item.productId === productId ? { ...item, quantity } : item))
        .filter((item) => item.quantity > 0),
    }));
  },

  setReservation: (token: string, ttlSeconds: number) => {
    set({
      reservationToken: token,
      expiresAt: Date.now() + ttlSeconds * 1000,
    });
  },

  clearCart: () => set({ items: [], reservationToken: null, expiresAt: null }),

  getGrandTotal: () => {
    return get().items.reduce((total, item) => total + item.unitPrice * item.quantity, 0);
  },
}));
```

---

## 5. React Query Hooks & API Integration

### 5.1. Product Catalog Search Hook (`useCatalogQuery.ts`)

```typescript
import { useQuery } from '@tanstack/react-query';
import { useAuthStore } from '../store/useAuthStore';

export interface ProductCatalogParams {
  category?: string;
  searchQuery?: string;
  minPrice?: number;
  maxPrice?: number;
  page: number;
  pageSize: number;
}

export const useCatalogQuery = (params: ProductCatalogParams) => {
  const { tenantId, token } = useAuthStore();

  return useQuery({
    queryKey: ['catalog', tenantId, params],
    queryFn: async () => {
      const queryParams = new URLSearchParams({
        page: params.page.toString(),
        pageSize: params.pageSize.toString(),
        ...(params.category && { category: params.category }),
        ...(params.searchQuery && { q: params.searchQuery }),
        ...(params.minPrice && { minPrice: params.minPrice.toString() }),
        ...(params.maxPrice && { maxPrice: params.maxPrice.toString() }),
      });

      const response = await fetch(`/api/v1/products?${queryParams.toString()}`, {
        headers: {
          'Content-Type': 'application/json',
          'X-Tenant-ID': tenantId || 'default-tenant',
          ...(token && { Authorization: `Bearer ${token}` }),
        },
      });

      if (!response.ok) {
        throw new Error(`Catalog API Error: ${response.statusText}`);
      }

      return response.json();
    },
    staleTime: 1000 * 60 * 5, // 5 minutes cache stale time
    enabled: !!tenantId,
  });
};
```

---

## 6. Production Ready React Component Specifications

### Storefront Product Card Component (`ProductCard.tsx`)

```tsx
import React from 'react';
import { ShoppingBag, ShieldCheck } from 'lucide-react';
import { useCartStore } from '../store/useCartStore';

interface ProductCardProps {
  productId: string;
  sku: string;
  name: string;
  price: number;
  currency: string;
  imageUrl: string;
  atpStock: number;
}

export const ProductCard: React.FC<ProductCardProps> = ({
  productId,
  sku,
  name,
  price,
  currency,
  imageUrl,
  atpStock,
}) => {
  const addItem = useCartStore((state) => state.addItem);

  const handleAddToCart = () => {
    addItem({
      productId,
      sku,
      name,
      unitPrice: price,
      quantity: 1,
      imageUrl,
    });
  };

  const isLowStock = atpStock > 0 && atpStock <= 5;
  const isOutOfStock = atpStock <= 0;

  return (
    <div className="group relative rounded-xl border border-gray-200 bg-white p-4 shadow-sm transition-all hover:shadow-md dark:border-gray-800 dark:bg-gray-900">
      <div className="aspect-square w-full overflow-hidden rounded-lg bg-gray-100 dark:bg-gray-800">
        <img
          src={imageUrl}
          alt={name}
          className="h-full w-full object-cover object-center transition-transform duration-300 group-hover:scale-105"
          loading="lazy"
        />
      </div>

      <div className="mt-4 flex flex-col justify-between">
        <div>
          <span className="text-xs font-semibold tracking-wider text-gray-500 uppercase">{sku}</span>
          <h3 className="text-sm font-medium text-gray-900 line-clamp-1 dark:text-gray-100">{name}</h3>
        </div>

        <div className="mt-2 flex items-center justify-between">
          <p className="text-lg font-bold text-gray-900 dark:text-white">
            {new Intl.NumberFormat('en-US', { style: 'currency', currency }).format(price)}
          </p>

          <span
            className={`text-xs px-2 py-1 rounded-full font-semibold ${
              isOutOfStock
                ? 'bg-red-100 text-red-700 dark:bg-red-900/30 dark:text-red-400'
                : isLowStock
                ? 'bg-amber-100 text-amber-700 dark:bg-amber-900/30 dark:text-amber-400'
                : 'bg-green-100 text-green-700 dark:bg-green-900/30 dark:text-green-400'
            }`}
          >
            {isOutOfStock ? 'Out of Stock' : isLowStock ? `Only ${atpStock} left` : 'In Stock'}
          </span>
        </div>

        <button
          onClick={handleAddToCart}
          disabled={isOutOfStock}
          className="mt-4 flex w-full items-center justify-center gap-2 rounded-lg bg-blue-600 px-4 py-2.5 text-sm font-semibold text-white transition-colors hover:bg-blue-700 disabled:cursor-not-allowed disabled:bg-gray-300 dark:disabled:bg-gray-800"
        >
          <ShoppingBag className="h-4 w-4" />
          {isOutOfStock ? 'Unavailable' : 'Add to Cart'}
        </button>
      </div>
    </div>
  );
};
```
