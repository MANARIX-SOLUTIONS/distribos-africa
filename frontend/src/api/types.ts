export type Page<T> = {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
};

export type Me = {
  id: string;
  email: string;
  displayName: string;
  role: string;
  activeCompany: CompanyView;
  companies: CompanyMembership[];
};

export type CompanyView = {
  id: string;
  tradeName: string;
  currencyCode: string;
  timeZone: string;
};

export type CompanyMembership = {
  id: string;
  tradeName: string;
  role: string;
};

export type Permissions = {
  role: string;
  permissions: string[];
};

export type Company = CompanyView & {
  legalName: string;
  address?: string;
  phone?: string;
  email?: string;
  countryCode: string;
};

export type Warehouse = {
  id: string;
  code: string;
  name: string;
  address?: string;
  managerName?: string;
  isActive: boolean;
};

export type Customer = {
  id: string;
  customerCode: string;
  name: string;
  phone?: string;
  email?: string;
  address?: string;
  customerType: string;
  creditLimit: string;
  paymentTermDays: number;
  isActive: boolean;
};

export type ProductUnit = {
  id: string;
  code: string;
  name: string;
  conversionFactor: string;
  isBase: boolean;
  salePrice?: string;
  isActive: boolean;
};

export type Product = {
  id: string;
  sku: string;
  name: string;
  description?: string;
  category?: string;
  baseUnit: string;
  salePrice: string;
  currencyCode: string;
  stockAlertThreshold: string;
  isActive: boolean;
  units: ProductUnit[];
};

export type Membership = {
  id: string;
  userId?: string;
  email: string;
  displayName?: string;
  role: string;
  isActive: boolean;
  pending: boolean;
};

export type Driver = {
  userId: string;
  email: string;
  displayName?: string;
};

export const roleLabels: Record<string, string> = {
  ADMIN: "Administrateur",
  DIRECTION: "Direction",
  SALES: "Commercial",
  WAREHOUSE: "Dépôt",
  DRIVER: "Livreur",
  FINANCE: "Finance",
};

export type OrderLine = {
  id: string;
  productId: string;
  productUnitId: string;
  unitCode: string;
  quantity: string;
  conversionFactor: string;
  baseQuantity: string;
  reservedBaseQuantity: string;
  backorderedBaseQuantity: string;
  deliveredBaseQuantity: string;
  unitPrice: string;
  discountAmount: string;
  lineTotal: string;
};

export type DeliveryLine = {
  id: string;
  orderLineId: string;
  productId: string;
  productUnitId: string;
  unitCode: string;
  plannedQuantity: string;
  deliveredQuantity?: string;
  conversionFactor: string;
  plannedBaseQuantity: string;
  deliveredBaseQuantity?: string;
};

export type Delivery = {
  id: string;
  deliveryNumber: string;
  status: string;
  orderId: string;
  warehouseId: string;
  assignedDriverUserId?: string;
  deliveredAt?: string;
  receivedByName?: string;
  podObjectKey?: string;
  validatedAt?: string;
  cancelledAt?: string;
  version: number;
  invoiceEligible: boolean;
  lines: DeliveryLine[];
  createdAt: string;
};

export type DeliveryValidationResult = {
  id: string;
  status: string;
  validatedAt: string;
  invoiceEligible: boolean;
};

export type Order = {
  id: string;
  orderNumber: string;
  status: string;
  customerId: string;
  warehouseId: string;
  requestedDeliveryDate?: string;
  currencyCode: string;
  subtotalAmount: string;
  discountAmount: string;
  totalAmount: string;
  version: number;
  lines: OrderLine[];
  createdAt: string;
  submittedAt?: string;
  approvedAt?: string;
  cancelledAt?: string;
};

export type StockItem = {
  productId: string;
  physical: string;
  reserved: string;
  available: string;
};

export type StockMovement = {
  id: string;
  warehouseId: string;
  productId: string;
  movementType: string;
  quantity: string;
  reason?: string;
  orderId?: string;
  orderLineId?: string;
  deliveryId?: string;
  createdAt: string;
};

export const orderStatusLabels: Record<string, string> = {
  DRAFT: "Brouillon",
  SUBMITTED: "Soumise",
  APPROVED: "Confirmée",
  CANCELLED: "Annulée",
  PREPARING: "En préparation",
  PARTIALLY_DELIVERED: "Partiellement livrée",
  DELIVERED: "Livrée",
};

export const movementTypeLabels: Record<string, string> = {
  RECEIPT: "Entrée",
  ADJUSTMENT: "Ajustement",
  RESERVATION: "Réservation",
  RELEASE: "Libération",
  SHIPMENT: "Livraison",
};

export const deliveryStatusLabels: Record<string, string> = {
  DRAFT: "Brouillon",
  VALIDATED: "Validée",
  CANCELLED: "Annulée",
};

export const customerTypeLabels: Record<string, string> = {
  RETAILER: "Détaillant",
  SHOP: "Boutique",
  RESTAURANT: "Restaurant",
  OTHER: "Autre",
};
