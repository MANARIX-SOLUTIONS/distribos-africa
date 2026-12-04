import type { ReactNode } from "react";
import { ApiError } from "../api/client";

export function ErrorText({ error }: { error: unknown }) {
  if (!error) {
    return null;
  }
  const message =
    error instanceof ApiError
      ? error.message
      : error instanceof Error
        ? error.message
        : "Une erreur est survenue.";
  return (
    <p className="notice" role="alert">
      {message}
    </p>
  );
}

export function Loading({ label = "Chargement…" }: { label?: string }) {
  return <p>{label}</p>;
}

export function Empty({ title, children }: { title: string; children: ReactNode }) {
  return (
    <article className="card empty">
      <h2>{title}</h2>
      <p>{children}</p>
    </article>
  );
}
