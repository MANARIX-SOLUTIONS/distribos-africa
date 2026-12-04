import { useQuery, useQueryClient } from "@tanstack/react-query";
import { NavLink, Outlet } from "react-router-dom";
import { apiGet, apiSend } from "../api/client";
import type { Me, Permissions } from "../api/types";
import { roleLabels } from "../api/types";
import { logout } from "../auth/oidc";
import { navigation } from "../navigation";
import { Button } from "../components/FormControls";

export function AppShell() {
  const queryClient = useQueryClient();
  const me = useQuery({
    queryKey: ["me"],
    queryFn: () => apiGet<Me>("/api/v1/me"),
  });
  const permissions = useQuery({
    queryKey: ["permissions"],
    queryFn: () => apiGet<Permissions>("/api/v1/me/permissions"),
  });
  const rights = permissions.data?.permissions ?? [];
  const canManageUsers = rights.includes("USERS_READ");
  const canReadStock = rights.includes("STOCK_READ");
  const canReadDeliveries = rights.includes("DELIVERIES_READ");
  const isDriver = permissions.data?.role === "DRIVER";

  async function switchCompany(companyId: string) {
    await apiSend("POST", "/api/v1/me/active-company", { companyId });
    await queryClient.invalidateQueries();
  }

  return (
    <div className="shell">
      <aside className="sidebar">
        <div className="brand">
          <span className="brand-mark" aria-hidden="true">
            D
          </span>
          <span>
            <strong>DistribOS</strong>
            <em>Africa</em>
          </span>
        </div>
        <p className="depot">
          {me.data?.activeCompany.tradeName ?? "Entreprise"}
        </p>
        <nav aria-label="Navigation principale">
          <NavLink to="/" end className="nav-link">
            Tableau de bord
          </NavLink>
          {navigation.map((group) => {
            const items = group.items.filter((item) => {
              if (item.to === "/utilisateurs") {
                return canManageUsers;
              }
              if (item.to === "/stock") {
                return canReadStock;
              }
              if (item.to === "/preparation") {
                return canReadDeliveries && !isDriver;
              }
              if (item.to === "/livraisons") {
                return canReadDeliveries;
              }
              if (isDriver) {
                return item.to === "/livraisons";
              }
              return true;
            });
            if (items.length === 0) {
              return null;
            }
            return (
              <section key={group.label} className="nav-group">
                <h2>{group.label}</h2>
                {items.map((item) => (
                  <NavLink key={item.to} to={item.to} className="nav-link">
                    {item.label}
                  </NavLink>
                ))}
              </section>
            );
          })}
        </nav>
      </aside>
      <div className="workspace">
        <header className="topbar">
          <input
            type="search"
            placeholder="Rechercher un client, une commande, une facture…"
            aria-label="Rechercher"
            disabled
            title="La recherche globale arrive avec les modules suivants"
          />
          {me.data && me.data.companies.length > 1 ? (
            <label className="company-switch">
              <span className="sr-only">Entreprise active</span>
              <select
                value={me.data.activeCompany.id}
                onChange={(event) => {
                  void switchCompany(event.target.value);
                }}
              >
                {me.data.companies.map((company) => (
                  <option key={company.id} value={company.id}>
                    {company.tradeName}
                  </option>
                ))}
              </select>
            </label>
          ) : null}
          <span className="session">
            {me.data
              ? `${me.data.displayName} · ${roleLabels[me.data.role] ?? me.data.role}`
              : "Session"}
          </span>
          <Button type="button" className="secondary" onClick={logout}>
            Se déconnecter
          </Button>
        </header>
        <main>
          <Outlet />
        </main>
      </div>
    </div>
  );
}
