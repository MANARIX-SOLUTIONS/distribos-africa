import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { completeLogin } from "../auth/oidc";

export function AuthCallbackPage() {
  const navigate = useNavigate();
  const params = new URLSearchParams(window.location.search);
  const code = params.get("code");
  const state = params.get("state");
  const providerError = params.get("error_description") ?? params.get("error");
  const initialError =
    providerError || !code || !state
      ? (providerError ?? "La connexion n'a pas abouti.")
      : null;
  const [error, setError] = useState<string | null>(initialError);

  useEffect(() => {
    if (!code || !state || providerError) {
      return;
    }
    let active = true;
    completeLogin(code, state)
      .then(() => {
        if (active) {
          navigate("/", { replace: true });
        }
      })
      .catch((reason: unknown) => {
        if (active) {
          setError(reason instanceof Error ? reason.message : "Connexion impossible.");
        }
      });
    return () => {
      active = false;
    };
  }, [code, navigate, providerError, state]);

  return (
    <section className="page">
      <h1>Connexion</h1>
      {error ? (
        <p className="notice" role="alert">
          {error}
        </p>
      ) : (
        <p>Ouverture de votre espace…</p>
      )}
    </section>
  );
}
