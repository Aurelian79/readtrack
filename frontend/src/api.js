const ACCESS_TOKEN_KEY = "readtrack.accessToken";

export const API_BASE = import.meta.env.VITE_API_BASE_URL || "";
export const OAUTH_URL = import.meta.env.VITE_OAUTH_URL || "http://localhost:8080/oauth2/authorization/google";

export function getTokens() {
  return {
    accessToken: localStorage.getItem(ACCESS_TOKEN_KEY),
    refreshToken: null // Refresh token is stored in HttpOnly cookie
  };
}

export function saveTokens({ accessToken, refreshToken }) {
  if (accessToken) localStorage.setItem(ACCESS_TOKEN_KEY, accessToken);
  // refreshToken is not stored in localStorage - it's in an HttpOnly cookie
}

export function clearTokens() {
  localStorage.removeItem(ACCESS_TOKEN_KEY);
}

export function readOAuthTokensFromHash() {
  const params = new URLSearchParams(window.location.hash.replace(/^#/, ""));
  const accessToken = params.get("access_token");
  if (accessToken) {
    saveTokens({ accessToken });
    window.history.replaceState({}, document.title, "/");
    return true;
  }
  return false;
}

export async function apiFetch(path, options = {}) {
  const { accessToken } = getTokens();
  const headers = new Headers(options.headers || {});

  if (!(options.body instanceof FormData) && !headers.has("Content-Type")) {
    headers.set("Content-Type", "application/json");
  }

  if (accessToken) {
    headers.set("Authorization", `Bearer ${accessToken}`);
  }

  const response = await fetch(`${API_BASE}${path}`, {
    ...options,
    headers,
    credentials: "include" // Send cookies
  });

  if (response.status === 204) {
    return null;
  }

  const text = await response.text();
  let data = null;
  if (text) {
    try {
      data = JSON.parse(text);
    } catch (err) {
      data = { message: text };
    }
  }

  if (!response.ok) {
    const message = data?.message || data?.error || `Request failed: ${response.status}`;
    throw new Error(message);
  }

  return data;
}

export const api = {
  me: () => apiFetch("/api/auth/me"),
  register: (payload) => apiFetch("/api/auth/register", {
    method: "POST",
    body: JSON.stringify(payload)
  }),
  login: (payload) => apiFetch("/api/auth/login", {
    method: "POST",
    body: JSON.stringify(payload)
  }),
  refresh: () => apiFetch("/api/auth/refresh", {
    method: "POST"
  }),
  logout: () => apiFetch("/api/auth/logout", {
    method: "POST"
  }),
  dashboard: (year) => apiFetch(`/api/analytics/dashboard?year=${year}`),
  heatmap: (year) => apiFetch(`/api/analytics/heatmap?year=${year}`),
  wrapped: (year) => apiFetch(`/api/wrapped/${year}`),
  books: (query = "") => apiFetch(`/api/books?q=${encodeURIComponent(query)}&size=25`),
  createBook: (book) => apiFetch("/api/books", {
    method: "POST",
    body: JSON.stringify(book)
  }),
  updateBook: (bookId, book) => apiFetch(`/api/books/${bookId}`, {
    method: "PUT",
    body: JSON.stringify(book)
  }),
  uploadBook: (file, details = {}) => {
    const form = new FormData();
    form.append("file", file);
    Object.entries(details).forEach(([key, value]) => {
      if (value !== "" && value !== null && value !== undefined) {
        form.append(key, value);
      }
    });
    return apiFetch("/api/books/upload", {
      method: "POST",
      body: form,
      headers: {}
    });
  },
  library: () => apiFetch("/api/books/me"),
  updateUserBook: (bookId, update) => apiFetch(`/api/books/${bookId}/me`, {
    method: "PATCH",
    body: JSON.stringify(update)
  }),
  deleteUserBook: (bookId) => apiFetch(`/api/books/${bookId}/me`, {
    method: "DELETE"
  }),
  sessions: () => apiFetch("/api/reading-sessions"),
  createSession: (session) => apiFetch("/api/reading-sessions", {
    method: "POST",
    body: JSON.stringify(session)
  }),
  quickLog: (log) => apiFetch("/api/reading-sessions/quick-log", {
    method: "POST",
    body: JSON.stringify(log)
  }),
  progress: (bookId) => apiFetch(`/api/reading-progress/${bookId}`),
  updateProgress: (bookId, progress) => apiFetch(`/api/reading-progress/${bookId}`, {
    method: "PUT",
    body: JSON.stringify(progress)
  }),
  goal: (year) => apiFetch(`/api/goals/${year}`),
  saveGoal: (year, goal) => apiFetch(`/api/goals/${year}`, {
    method: "PUT",
    body: JSON.stringify(goal)
  }),
  insights: (year) => apiFetch(`/api/ai/insights?year=${year}`, { method: "POST" }),
  recommendations: () => apiFetch("/api/ai/recommendations", { method: "POST" }),
  summarize: (text = null) => apiFetch("/api/ai/summaries", {
    method: "POST",
    body: JSON.stringify({ text })
  }),
  profile: () => apiFetch("/api/ai/reading-profile"),
  bookContentUrl: (bookId) => `${API_BASE}/api/books/${bookId}/content`,
  startReadingSession: (bookId, pageNumber) => apiFetch("/api/reading-sessions/start", {
    method: "POST",
    body: JSON.stringify({ bookId, pageNumber })
  }),
  pageTurn: (sessionId, pageNumber) => apiFetch(`/api/reading-sessions/${sessionId}/page`, {
    method: "PATCH",
    body: JSON.stringify({ pageNumber })
  }),
  pauseSession: (sessionId, pageNumber) => apiFetch(`/api/reading-sessions/${sessionId}/pause`, {
    method: "POST",
    body: JSON.stringify({ pageNumber })
  }),
  resumeSession: (sessionId, pageNumber) => apiFetch(`/api/reading-sessions/${sessionId}/resume`, {
    method: "POST",
    body: JSON.stringify({ pageNumber })
  }),
  closeSession: (sessionId, pageNumber) => apiFetch(`/api/reading-sessions/${sessionId}/close`, {
    method: "POST",
    body: JSON.stringify({ pageNumber })
  }),
  activeSessions: () => apiFetch("/api/reading-sessions/active")
};
