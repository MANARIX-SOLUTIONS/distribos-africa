import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { apiGet, apiSend } from "../api/client";
import type { Membership, Page } from "../api/types";
import { roleLabels } from "../api/types";
import { Button, SelectField, TextField } from "../components/FormControls";
import { Empty, ErrorText, Loading } from "../components/Feedback";
import { Pager } from "../components/Pager";

const roles = Object.entries(roleLabels);

export function UsersPage() {
  const queryClient = useQueryClient();
  const [page, setPage] = useState(0);
  const [email, setEmail] = useState("");
  const [role, setRole] = useState("SALES");
  const users = useQuery({
    queryKey: ["users", page],
    queryFn: () => apiGet<Page<Membership>>(`/api/v1/users?page=${page}&size=20`),
  });
  const invite = useMutation({
    mutationFn: () =>
      apiSend<Membership>("POST", "/api/v1/users", { email, role }),
    onSuccess: async () => {
      setEmail("");
      await queryClient.invalidateQueries({ queryKey: ["users"] });
    },
  });

  return (
    <section className="page">
      <p className="eyebrow">Administration</p>
      <h1>Utilisateurs et rôles</h1>
      <p className="lede">
        L'invitation associe un e-mail à l'entreprise. La personne se connecte
        ensuite avec le fournisseur d'identité.
      </p>
      <form
        className="toolbar"
        onSubmit={(event) => {
          event.preventDefault();
          invite.mutate();
        }}
      >
        <TextField
          label="E-mail"
          type="email"
          required
          value={email}
          onChange={(event) => setEmail(event.target.value)}
        />
        <SelectField
          label="Rôle"
          value={role}
          onChange={(event) => setRole(event.target.value)}
        >
          {roles.map(([value, label]) => (
            <option key={value} value={value}>
              {label}
            </option>
          ))}
        </SelectField>
        <Button type="submit" disabled={invite.isPending}>
          Inviter
        </Button>
      </form>
      <ErrorText error={invite.error} />
      {users.isPending ? <Loading /> : null}
      <ErrorText error={users.error} />
      {users.data && users.data.items.length === 0 ? (
        <Empty title="Aucun utilisateur">Invitez le premier collaborateur.</Empty>
      ) : null}
      {users.data && users.data.items.length > 0 ? (
        <table className="table">
          <thead>
            <tr>
              <th>E-mail</th>
              <th>Nom</th>
              <th>Rôle</th>
              <th>Statut</th>
              <th></th>
            </tr>
          </thead>
          <tbody>
            {users.data.items.map((member) => (
              <MemberRow key={member.id} member={member} />
            ))}
          </tbody>
        </table>
      ) : null}
      <Pager
        page={users.data?.page ?? 0}
        totalPages={users.data?.totalPages ?? 0}
        onPage={setPage}
      />
    </section>
  );
}

function MemberRow({ member }: { member: Membership }) {
  const queryClient = useQueryClient();
  const update = useMutation({
    mutationFn: (next: { role: string; isActive: boolean }) =>
      apiSend("PATCH", `/api/v1/users/${member.id}`, next),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["users"] }),
  });

  return (
    <tr>
      <td>{member.email}</td>
      <td>{member.displayName ?? (member.pending ? "En attente" : "—")}</td>
      <td>
        <select
          aria-label={`Rôle de ${member.email}`}
          value={member.role}
          onChange={(event) =>
            update.mutate({ role: event.target.value, isActive: member.isActive })
          }
        >
          {roles.map(([value, label]) => (
            <option key={value} value={value}>
              {label}
            </option>
          ))}
        </select>
      </td>
      <td>{member.isActive ? "Actif" : "Inactif"}</td>
      <td>
        <Button
          type="button"
          className="secondary"
          onClick={() =>
            update.mutate({ role: member.role, isActive: !member.isActive })
          }
        >
          {member.isActive ? "Désactiver" : "Réactiver"}
        </Button>
        <ErrorText error={update.error} />
      </td>
    </tr>
  );
}
