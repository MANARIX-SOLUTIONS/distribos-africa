import { useState } from "react";
import { Link, Navigate } from "react-router-dom";
import { loadSession, startLogin } from "../auth/oidc";
import { Button, TextField } from "../components/FormControls";

export function LoginPage() {
  const [identifier, setIdentifier] = useState("");
  const [remember, setRemember] = useState(false);
  const [error, setError] = useState<string | null>(null);

  if (loadSession()) {
    return <Navigate to="/" replace />;
  }

  return (
    <div className="auth">
      <section className="auth-story">
        <p className="brand-lockup">DistribOS Africa</p>
        <h1>Ce qui est commandé, livré, facturé et encore dû.</h1>
        <p>
          Une seule plateforme pour les équipes commerciales, le dépôt, la
          livraison et la finance.
        </p>
      </section>
      <section className="auth-panel">
        <form
          onSubmit={(event) => {
            event.preventDefault();
            setError(null);
            startLogin({
              loginHint: identifier.trim() || undefined,
              remember,
            }).catch(() => {
              setError("Impossible de joindre le fournisseur d'identité.");
            });
          }}
          noValidate
        >
          <h2>Connexion</h2>
          <p>
            Vous serez redirigé vers le fournisseur d'identité de votre
            entreprise.
          </p>
          {error ? (
            <p className="notice" role="alert">
              {error}
            </p>
          ) : null}
          <TextField
            label="E-mail"
            type="email"
            autoComplete="username"
            value={identifier}
            onChange={(event) => setIdentifier(event.target.value)}
          />
          <label className="check">
            <input
              type="checkbox"
              checked={remember}
              onChange={(event) => setRemember(event.target.checked)}
            />
            Rester connecté sur cet appareil
          </label>
          <Button type="submit">Se connecter</Button>
          <p className="auth-links">
            <Link to="/mot-de-passe-oublie">Mot de passe oublié ?</Link>
          </p>
        </form>
      </section>
    </div>
  );
}
