import { NavLink, Outlet } from "react-router-dom";
import { navigation } from "../navigation";

export function AppShell() {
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
        <p className="depot">Dépôt · non configuré</p>
        <nav aria-label="Navigation principale">
          <NavLink to="/" end className="nav-link">
            Tableau de bord
          </NavLink>
          {navigation.map((group) => (
            <section key={group.label} className="nav-group">
              <h2>{group.label}</h2>
              {group.items.map((item) => (
                <NavLink key={item.to} to={item.to} className="nav-link">
                  {item.label}
                </NavLink>
              ))}
            </section>
          ))}
        </nav>
      </aside>
      <div className="workspace">
        <header className="topbar">
          <input
            type="search"
            placeholder="Rechercher un client, une commande, une facture…"
            aria-label="Rechercher"
            disabled
            title="La recherche arrive avec les modules métier"
          />
          <span className="session">Socle Sprint 0</span>
        </header>
        <main>
          <Outlet />
        </main>
      </div>
    </div>
  );
}
