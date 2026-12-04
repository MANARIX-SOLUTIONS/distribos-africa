const issuer =
  import.meta.env.VITE_OIDC_ISSUER ?? "http://localhost:8081/realms/distribos";
const clientId = import.meta.env.VITE_OIDC_CLIENT_ID ?? "distribos-web";

const SESSION_KEY = "distribos.session";
const PKCE_KEY = "distribos.pkce";

export type Session = {
  accessToken: string;
  refreshToken: string;
  expiresAt: number;
  remember: boolean;
};

type TokenResponse = {
  access_token: string;
  refresh_token?: string;
  expires_in: number;
};

type PkceState = {
  verifier: string;
  state: string;
  remember: boolean;
};

let current = readStored();
const exchanges = new Map<string, Promise<Session>>();

export function issuerUrl() {
  return issuer;
}

export function loadSession() {
  return current;
}

export function saveSession(session: Session) {
  const target = session.remember ? localStorage : sessionStorage;
  const other = session.remember ? sessionStorage : localStorage;
  other.removeItem(SESSION_KEY);
  target.setItem(SESSION_KEY, JSON.stringify(session));
  current = session;
}

export function clearSession() {
  localStorage.removeItem(SESSION_KEY);
  sessionStorage.removeItem(SESSION_KEY);
  current = null;
}

export async function authorizedToken() {
  if (!current) {
    return null;
  }
  if (current.expiresAt - Date.now() > 30_000) {
    return current.accessToken;
  }
  try {
    const tokens = await tokenRequest({
      grant_type: "refresh_token",
      refresh_token: current.refreshToken,
    });
    saveSession(toSession(tokens, current.remember));
    return current.accessToken;
  } catch {
    clearSession();
    return null;
  }
}

export async function startLogin(options: {
  loginHint?: string;
  remember: boolean;
  action?: string;
}) {
  const verifier = randomUrl(32);
  const digest = await crypto.subtle.digest(
    "SHA-256",
    new TextEncoder().encode(verifier),
  );
  const challenge = base64Url(new Uint8Array(digest));
  const state = randomUrl(16);
  const pkce: PkceState = {
    verifier,
    state,
    remember: options.remember,
  };
  sessionStorage.setItem(PKCE_KEY, JSON.stringify(pkce));
  const url = new URL(`${issuer}/protocol/openid-connect/auth`);
  url.searchParams.set("client_id", clientId);
  url.searchParams.set("redirect_uri", redirectUri());
  url.searchParams.set("response_type", "code");
  url.searchParams.set("scope", "openid email profile");
  url.searchParams.set("code_challenge", challenge);
  url.searchParams.set("code_challenge_method", "S256");
  url.searchParams.set("state", state);
  if (options.loginHint) {
    url.searchParams.set("login_hint", options.loginHint);
  }
  if (options.action) {
    url.searchParams.set("kc_action", options.action);
  }
  window.location.assign(url.toString());
}

export function completeLogin(code: string, state: string) {
  const existing = exchanges.get(code);
  if (existing) {
    return existing;
  }
  const raw = sessionStorage.getItem(PKCE_KEY);
  sessionStorage.removeItem(PKCE_KEY);
  const promise = exchange(code, state, raw);
  exchanges.set(code, promise);
  return promise;
}

export function logout() {
  clearSession();
  const url = new URL(`${issuer}/protocol/openid-connect/logout`);
  url.searchParams.set("client_id", clientId);
  url.searchParams.set(
    "post_logout_redirect_uri",
    `${window.location.origin}/login`,
  );
  window.location.assign(url.toString());
}

async function exchange(code: string, state: string, raw: string | null) {
  if (!raw) {
    throw new Error("La connexion a expiré. Recommencez.");
  }
  const pkce = JSON.parse(raw) as PkceState;
  if (pkce.state !== state) {
    throw new Error("La réponse du fournisseur d'identité est invalide.");
  }
  const tokens = await tokenRequest({
    grant_type: "authorization_code",
    code,
    redirect_uri: redirectUri(),
    code_verifier: pkce.verifier,
  });
  const session = toSession(tokens, pkce.remember);
  saveSession(session);
  return session;
}

async function tokenRequest(fields: Record<string, string>) {
  const body = new URLSearchParams({ client_id: clientId, ...fields });
  const response = await fetch(`${issuer}/protocol/openid-connect/token`, {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body,
  });
  if (!response.ok) {
    throw new Error("Le fournisseur d'identité a refusé la connexion.");
  }
  return (await response.json()) as TokenResponse;
}

function toSession(tokens: TokenResponse, remember: boolean): Session {
  return {
    accessToken: tokens.access_token,
    refreshToken: tokens.refresh_token ?? "",
    expiresAt: Date.now() + tokens.expires_in * 1000,
    remember,
  };
}

function readStored(): Session | null {
  const raw =
    localStorage.getItem(SESSION_KEY) ?? sessionStorage.getItem(SESSION_KEY);
  if (!raw) {
    return null;
  }
  try {
    const session = JSON.parse(raw) as Session;
    return session.accessToken ? session : null;
  } catch {
    return null;
  }
}

function redirectUri() {
  return `${window.location.origin}/auth/callback`;
}

function randomUrl(size: number) {
  const bytes = new Uint8Array(size);
  crypto.getRandomValues(bytes);
  return base64Url(bytes);
}

function base64Url(bytes: Uint8Array) {
  let binary = "";
  bytes.forEach((byte) => {
    binary += String.fromCharCode(byte);
  });
  return btoa(binary).replaceAll("+", "-").replaceAll("/", "_").replaceAll("=", "");
}
