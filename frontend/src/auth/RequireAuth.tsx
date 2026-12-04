import { Navigate, Outlet, useLocation } from "react-router-dom";
import { loadSession } from "./oidc";

export function RequireAuth() {
  const location = useLocation();
  if (!loadSession()) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  }
  return <Outlet />;
}
