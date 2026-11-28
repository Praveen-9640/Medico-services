// All backend calls go through the API Gateway (never directly to a microservice).
export const BASE_URL = import.meta.env.VITE_API_URL || "http://localhost:8080";

const TOKEN_KEY = "vhms_token";
const USER_KEY = "vhms_user";

export const saveSession = (token, user) => {
  localStorage.setItem(TOKEN_KEY, token);
  localStorage.setItem(USER_KEY, JSON.stringify(user));
};

export const getToken = () => localStorage.getItem(TOKEN_KEY);

export const getUser = () => {
  try {
    return JSON.parse(localStorage.getItem(USER_KEY));
  } catch {
    return null;
  }
};

export const clearSession = () => {
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(USER_KEY);
};

/** Turns the backend ApiError JSON into one readable message. */
const buildMessage = (body, status) => {
  if (!body) return `Request failed (${status})`;
  if (body.errors) {
    return Object.entries(body.errors)
      .map(([field, msg]) => `${field}: ${msg}`)
      .join("\n");
  }
  return body.message || `Request failed (${status})`;
};

export async function apiFetch(path, options = {}) {
  const headers = { "Content-Type": "application/json", ...(options.headers || {}) };
  const token = getToken();
  if (token) headers.Authorization = `Bearer ${token}`;

  let response;
  try {
    response = await fetch(`${BASE_URL}${path}`, { ...options, headers });
  } catch {
    throw new Error("Cannot reach the server. Is the API Gateway running on port 8080?");
  }

  if (response.status === 204) return null;

  let body = null;
  try {
    body = await response.json();
  } catch {
    /* empty or non JSON body */
  }

  if (!response.ok) {
    // expired / invalid token on a protected call -> force a fresh login
    if (response.status === 401 && token && !path.startsWith("/api/auth/login")) {
      clearSession();
      window.location.href = "/roles";
    }
    throw new Error(buildMessage(body, response.status));
  }
  return body;
}
