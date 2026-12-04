import { createBrowserRouter } from "react-router-dom";
import { RequireAuth } from "../auth/RequireAuth";
import { AppShell } from "../layout/AppShell";
import { AuthCallbackPage } from "../pages/AuthCallbackPage";
import { CustomerDetailPage } from "../pages/CustomerDetailPage";
import { CustomersPage } from "../pages/CustomersPage";
import { DeliveriesPage } from "../pages/DeliveriesPage";
import { DeliveryDetailPage } from "../pages/DeliveryDetailPage";
import { ForgotPasswordPage } from "../pages/ForgotPasswordPage";
import { FoundationPage } from "../pages/FoundationPage";
import { LoginPage } from "../pages/LoginPage";
import { ModulePage } from "../pages/ModulePage";
import { OrderDetailPage } from "../pages/OrderDetailPage";
import { OrdersPage } from "../pages/OrdersPage";
import { PreparationPage } from "../pages/PreparationPage";
import { ProductDetailPage } from "../pages/ProductDetailPage";
import { ProductsPage } from "../pages/ProductsPage";
import { SettingsPage } from "../pages/SettingsPage";
import { StockPage } from "../pages/StockPage";
import { UsersPage } from "../pages/UsersPage";
import { WarehousesPage } from "../pages/WarehousesPage";
import { modules } from "../navigation";

const implemented = new Set([
  "/clients",
  "/commandes",
  "/preparation",
  "/livraisons",
  "/produits",
  "/depots",
  "/stock",
  "/utilisateurs",
  "/parametres",
]);

export const router = createBrowserRouter([
  { path: "/login", element: <LoginPage /> },
  { path: "/mot-de-passe-oublie", element: <ForgotPasswordPage /> },
  { path: "/auth/callback", element: <AuthCallbackPage /> },
  {
    element: <RequireAuth />,
    children: [
      {
        path: "/",
        element: <AppShell />,
        children: [
          { index: true, element: <FoundationPage /> },
          { path: "clients", element: <CustomersPage /> },
          { path: "clients/:customerId", element: <CustomerDetailPage /> },
          { path: "commandes", element: <OrdersPage /> },
          { path: "commandes/:orderId", element: <OrderDetailPage /> },
          { path: "preparation", element: <PreparationPage /> },
          { path: "livraisons", element: <DeliveriesPage /> },
          { path: "livraisons/:deliveryId", element: <DeliveryDetailPage /> },
          { path: "stock", element: <StockPage /> },
          { path: "produits", element: <ProductsPage /> },
          { path: "produits/:productId", element: <ProductDetailPage /> },
          { path: "depots", element: <WarehousesPage /> },
          { path: "utilisateurs", element: <UsersPage /> },
          { path: "parametres", element: <SettingsPage /> },
          ...modules
            .filter((module) => !implemented.has(module.to))
            .map((module) => ({
              path: module.to.slice(1),
              element: <ModulePage />,
            })),
        ],
      },
    ],
  },
]);
