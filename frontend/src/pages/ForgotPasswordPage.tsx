import { zodResolver } from "@hookform/resolvers/zod";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { Link } from "react-router-dom";
import { z } from "zod";
import { Button, TextField } from "../components/FormControls";

const resetSchema = z.object({
  identifier: z
    .string()
    .trim()
    .min(1, "Saisissez un e-mail ou un numéro."),
});

type ResetValues = z.infer<typeof resetSchema>;

export function ForgotPasswordPage() {
  const [sent, setSent] = useState(false);
  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<ResetValues>({
    resolver: zodResolver(resetSchema),
    defaultValues: { identifier: "" },
  });

  return (
    <div className="auth">
      <section className="auth-story">
        <p className="brand-lockup">DistribOS Africa</p>
        <h1>Réinitialisation du mot de passe</h1>
        <p>
          L'envoi du lien arrivera avec les notifications. Cet écran ne
          révèle pas si un compte existe.
        </p>
      </section>
      <section className="auth-panel">
        <form
          onSubmit={handleSubmit(() => setSent(true))}
          noValidate
        >
          <h2>Mot de passe oublié</h2>
          {sent ? (
            <p className="notice" role="status">
              Aucun message n'a été envoyé. Le canal e-mail et SMS n'est pas
              encore branché.
            </p>
          ) : (
            <p>Saisissez l'e-mail ou le numéro du compte.</p>
          )}
          <TextField
            label="E-mail ou numéro de téléphone"
            autoComplete="username"
            {...register("identifier")}
            error={errors.identifier?.message}
          />
          <Button type="submit">Envoyer le lien</Button>
          <p className="auth-links">
            <Link to="/login">Retour à la connexion</Link>
          </p>
        </form>
      </section>
    </div>
  );
}
