import { useState } from "react";
import { Link } from "react-router-dom";
import { startLogin } from "../auth/oidc";
import { Button } from "../components/FormControls";
import { ErrorText } from "../components/Feedback";

export function ForgotPasswordPage() {
  const [error, setError] = useState<unknown>(null);

  return (
    <div className="auth">
      <section className="auth-story">
        <p className="brand-lockup">DistribOS Africa</p>
        <h1>Réinitialisation du mot de passe</h1>
        <p>
          Le mot de passe est géré par le fournisseur d'identité. DistribOS ne
          le conserve pas.
        </p>
      </section>
      <section className="auth-panel">
        <form
          onSubmit={(event) => {
            event.preventDefault();
            setError(null);
            startLogin({ remember: false, action: "UPDATE_PASSWORD" }).catch(
              (reason: unknown) => setError(reason),
            );
          }}
        >
          <h2>Mot de passe oublié</h2>
          <p>
            Continuer ouvre la page de réinitialisation du fournisseur
            d'identité.
          </p>
          <ErrorText error={error} />
          <Button type="submit">Réinitialiser le mot de passe</Button>
          <p className="auth-links">
            <Link to="/login">Retour à la connexion</Link>
          </p>
        </form>
      </section>
    </div>
  );
}
