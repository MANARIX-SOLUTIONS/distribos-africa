import { useLocation } from "react-router-dom";
import { findModule } from "../navigation";

export function ModulePage() {
  const { pathname } = useLocation();
  const module = findModule(pathname);

  return (
    <section className="page">
      <p className="eyebrow">{module?.sprint ?? "À venir"}</p>
      <h1>{module?.label ?? "Module"}</h1>
      <p className="lede">
        {module?.summary ?? "Cet écran n'est pas encore disponible."} Le
        socle n'expose pas encore ces données.
      </p>
      <article className="card empty">
        <h2>Rien à afficher</h2>
        <p>La liste, les filtres et les actions arriveront avec ce module.</p>
      </article>
    </section>
  );
}
