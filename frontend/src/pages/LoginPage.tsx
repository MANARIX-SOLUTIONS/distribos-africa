import { zodResolver } from "@hookform/resolvers/zod";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { Link } from "react-router-dom";
import { z } from "zod";
import { Button, TextField } from "../components/FormControls";

const loginSchema = z.object({
  identifier: z
    .string()
    .trim()
    .min(1, "Saisissez un e-mail ou un numéro."),
  password: z.string().min(1, "Saisissez le mot de passe."),
  remember: z.boolean(),
});

type LoginValues = z.infer<typeof loginSchema>;

export function LoginPage() {
  const [notice, setNotice] = useState<string | null>(null);
  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<LoginValues>({
    resolver: zodResolver(loginSchema),
    defaultValues: { identifier: "", password: "", remember: false },
  });

  function onSubmit() {
    setNotice(
      "L'authentification sera branchée au sprint Identité. Aucune session n'est ouverte.",
    );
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
        <form onSubmit={handleSubmit(onSubmit)} noValidate>
          <h2>Connexion</h2>
          <p>
            Connectez-vous avec l'adresse ou le numéro fourni par votre
            administrateur.
          </p>
          {notice ? (
            <p className="notice" role="status">
              {notice}
            </p>
          ) : null}
          <TextField
            label="E-mail ou numéro de téléphone"
            autoComplete="username"
            {...register("identifier")}
            error={errors.identifier?.message}
          />
          <TextField
            label="Mot de passe"
            type="password"
            autoComplete="current-password"
            {...register("password")}
            error={errors.password?.message}
          />
          <label className="check">
            <input type="checkbox" {...register("remember")} />
            Rester connecté sur cet appareil
          </label>
          <Button type="submit" disabled={isSubmitting}>
            Se connecter
          </Button>
          <p className="auth-links">
            <Link to="/mot-de-passe-oublie">Mot de passe oublié ?</Link>
            <Link to="/">Continuer vers le socle</Link>
          </p>
        </form>
      </section>
    </div>
  );
}
