import { zodResolver } from "@hookform/resolvers/zod";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useEffect } from "react";
import { useForm } from "react-hook-form";
import { z } from "zod";
import { apiGet, apiSend } from "../api/client";
import type { Company, Permissions } from "../api/types";
import { Button, TextField } from "../components/FormControls";
import { ErrorText, Loading } from "../components/Feedback";

const schema = z.object({
  tradeName: z.string().trim().min(1, "Le nom commercial est obligatoire."),
  legalName: z.string().trim().min(1, "La raison sociale est obligatoire."),
  address: z.string(),
  phone: z.string(),
  email: z.string(),
  countryCode: z.string().trim().length(2, "Code pays sur 2 lettres."),
  currencyCode: z.string().trim().length(3, "Code devise sur 3 lettres."),
  timeZone: z.string().trim().min(1, "Le fuseau est obligatoire."),
});

type Values = z.infer<typeof schema>;

export function SettingsPage() {
  const queryClient = useQueryClient();
  const company = useQuery({
    queryKey: ["company"],
    queryFn: () => apiGet<Company>("/api/v1/company"),
  });
  const permissions = useQuery({
    queryKey: ["permissions"],
    queryFn: () => apiGet<Permissions>("/api/v1/me/permissions"),
  });
  const canWrite = permissions.data?.permissions.includes("COMPANY_WRITE") ?? false;
  const form = useForm<Values>({
    resolver: zodResolver(schema),
    defaultValues: emptyCompany(),
  });

  useEffect(() => {
    if (company.data) {
      form.reset({
        tradeName: company.data.tradeName,
        legalName: company.data.legalName,
        address: company.data.address ?? "",
        phone: company.data.phone ?? "",
        email: company.data.email ?? "",
        countryCode: company.data.countryCode,
        currencyCode: company.data.currencyCode,
        timeZone: company.data.timeZone,
      });
    }
  }, [company.data, form]);

  return (
    <section className="page">
      <p className="eyebrow">Administration</p>
      <h1>Paramètres</h1>
      <p className="lede">Profil de l'entreprise connectée.</p>
      {company.isPending ? <Loading /> : null}
      <ErrorText error={company.error} />
      <form
        className="form-grid"
        onSubmit={form.handleSubmit(async (values) => {
          try {
            await apiSend("PATCH", "/api/v1/company", {
              ...values,
              email: values.email || null,
            });
            await queryClient.invalidateQueries();
          } catch (error) {
            form.setError("root", {
              message: error instanceof Error ? error.message : "Enregistrement impossible.",
            });
          }
        })}
      >
        {form.formState.errors.root?.message ? (
          <p className="notice" role="alert">
            {form.formState.errors.root.message}
          </p>
        ) : null}
        <TextField
          label="Nom commercial"
          {...form.register("tradeName")}
          error={form.formState.errors.tradeName?.message}
          disabled={!canWrite}
        />
        <TextField
          label="Raison sociale"
          {...form.register("legalName")}
          error={form.formState.errors.legalName?.message}
          disabled={!canWrite}
        />
        <TextField label="Adresse" {...form.register("address")} disabled={!canWrite} />
        <TextField label="Téléphone" {...form.register("phone")} disabled={!canWrite} />
        <TextField
          label="E-mail"
          type="email"
          {...form.register("email")}
          error={form.formState.errors.email?.message}
          disabled={!canWrite}
        />
        <TextField
          label="Pays"
          {...form.register("countryCode")}
          error={form.formState.errors.countryCode?.message}
          disabled={!canWrite}
        />
        <TextField
          label="Devise"
          {...form.register("currencyCode")}
          error={form.formState.errors.currencyCode?.message}
          disabled={!canWrite}
        />
        <TextField
          label="Fuseau"
          {...form.register("timeZone")}
          error={form.formState.errors.timeZone?.message}
          disabled={!canWrite}
        />
        {canWrite ? (
          <Button type="submit" disabled={form.formState.isSubmitting}>
            Enregistrer
          </Button>
        ) : (
          <p>Seuls les administrateurs modifient ces paramètres.</p>
        )}
        {form.formState.isSubmitSuccessful ? (
          <p className="ok" role="status">
            Paramètres enregistrés.
          </p>
        ) : null}
      </form>
    </section>
  );
}

function emptyCompany(): Values {
  return {
    tradeName: "",
    legalName: "",
    address: "",
    phone: "",
    email: "",
    countryCode: "SN",
    currencyCode: "XOF",
    timeZone: "Africa/Dakar",
  };
}
