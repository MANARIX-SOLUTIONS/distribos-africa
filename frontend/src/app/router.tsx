import { createBrowserRouter } from "react-router-dom";
import { AppShell } from "../layout/AppShell";
import { ForgotPasswordPage } from "../pages/ForgotPasswordPage";
import { FoundationPage } from "../pages/FoundationPage";
import { LoginPage } from "../pages/LoginPage";
import { ModulePage } from "../pages/ModulePage";
import { modules } from "../navigation";

export const router = createBrowserRouter([
  { path: "/login", element: <LoginPage /> },
  { path: "/mot-de-passe-oublie", element: <ForgotPasswordPage /> },
  {
    path: "/",
    element: <AppShell />,
    children: [
      { index: true, element: <FoundationPage /> },
      ...modules.map((module) => ({
        path: module.to.slice(1),
        element: <ModulePage />,
      })),
    ],
  },
]);
