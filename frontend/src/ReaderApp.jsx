import {
  BarChart3,
  BookOpen,
  Bot,
  CalendarDays,
  Goal,
  Library,
  LogIn,
  LogOut,
  RefreshCw,
  Sparkles,
  Clock,
  Upload,
  UserPlus
} from "lucide-react";
import { lazy, Suspense, useCallback, useEffect, useMemo, useRef, useState } from "react";
import { api, clearTokens, getTokens, OAUTH_URL, readOAuthTokensFromHash, saveTokens } from "./api.js";
import { Notice, Input } from "./components/CommonComponents.jsx";
import { cleanPayload, normalizeSession, encodePin, decodePin } from "./components/sessionHelpers.js";

const DashboardPage = lazy(() => import("./pages/DashboardPage.jsx"));
const UploadPage = lazy(() => import("./pages/UploadPage.jsx"));
const LibraryPage = lazy(() => import("./pages/LibraryPage.jsx"));
const ReaderPage = lazy(() => import("./pages/ReaderPage.jsx"));
const SessionsPage = lazy(() => import("./pages/SessionsPage.jsx"));
const GoalsPage = lazy(() => import("./pages/GoalsPage.jsx"));
const AiPage = lazy(() => import("./pages/AiPage.jsx"));

const nowYear = new Date().getFullYear();
const tabs = [
  { id: "dashboard", label: "Dashboard", icon: BarChart3 },
  { id: "upload", label: "Upload", icon: Upload },
  { id: "library", label: "Library", icon: Library },
  { id: "reader", label: "Reader", icon: BookOpen },
  { id: "sessions", label: "Sessions", icon: Clock },
  { id: "goals", label: "Goals", icon: Goal },
  { id: "ai", label: "AI", icon: Bot }
];

const emptyUploadDetails = { title: "", author: "", description: "" };

function createEditableBook(book = null) {
  return {
    id: book?.id || "",
    title: book?.title || "",
    author: book?.author || "",
    genre: book?.genre || "",
    description: book?.description || "",
    isbn: book?.isbn || "",
    pageCount: book?.pageCount || "",
    publishedYear: book?.publishedYear || "",
    language: book?.language || ""
  };
}

export default function ReaderApp() {
  const [tab, setTab] = useState("dashboard");
  const [user, setUser] = useState(null);
  const [authChecked, setAuthChecked] = useState(false);
  const [busy, setBusy] = useState(false);
  const [toast, setToast] = useState("");
  const [error, setError] = useState("");
  const [year, setYear] = useState(nowYear);
  const [authMode, setAuthMode] = useState("login");
  const [authForm, setAuthForm] = useState({ email: "", password: "", displayName: "" });
  const [uploadFile, setUploadFile] = useState(null);
  const [uploadDetails, setUploadDetails] = useState(emptyUploadDetails);
  const [data, setData] = useState({
    dashboard: null, heatmap: null, wrapped: null, library: [],
    sessions: [], goal: null, insights: [], recommendations: [],
    profile: null, activeSessions: []
  });
  const [selectedBookId, setSelectedBookId] = useState("");
  const [readerSession, setReaderSession] = useState(null);
  const [readerStatus, setReaderStatus] = useState("idle");
  const [readerPage, setReaderPage] = useState(1);
  const [readerPageCount, setReaderPageCount] = useState(0);
  const [readerLoading, setReaderLoading] = useState(false);
  const [anchorText, setAnchorText] = useState("");
  const [pinMode, setPinMode] = useState(false);
  const [editingBook, setEditingBook] = useState(null);
  const [summary, setSummary] = useState(null);
  const [goal, setGoal] = useState({ targetBooks: 12, targetPages: 3600, targetMinutes: 3600 });
  const viewerRef = useRef(null);
  const pageSyncTimerRef = useRef(null);
  const pageSyncPendingRef = useRef(false);
  const autoPausedSessionRef = useRef(null);
  const readerStateRef = useRef({ session: null, status: "idle", page: 1, pageCount: 0, selectedBookId: "", anchorText: "", tab: "dashboard" });
  const currentReaderBookRef = useRef(null);
  const accessToken = getTokens().accessToken;
  const authHeaders = useMemo(() => accessToken ? { Authorization: `Bearer ${accessToken}` } : {}, [accessToken]);

  const loggedIn = Boolean(user);
  const selectedBook = useMemo(
    () => data.library.find((item) => item.book.id === selectedBookId)?.book || null,
    [data.library, selectedBookId]
  );
  const libraryBooks = useMemo(() => data.library.map((item) => item.book), [data.library]);

  useEffect(() => {
    readOAuthTokensFromHash();
    loadMe();
  }, []);

  useEffect(() => {
    const params = new URLSearchParams(window.location.search);
    if (params.get("error") === "oauth_failed") {
      setError("Google sign-in failed. Please try again.");
      window.history.replaceState({}, document.title, "/");
    }
  }, []);

  useEffect(() => {
    if (loggedIn) loadAll();
  }, [loggedIn, year]);

  // Open reader when selectedBookId changes AND we're on the reader tab
  // But only if the book is different from what's currently loaded
  useEffect(() => {
    if (selectedBookId && tab === "reader" && currentReaderBookRef.current !== selectedBookId) {
      void openReader(selectedBookId);
    }
  }, [selectedBookId, tab]);

  useEffect(() => {
    readerStateRef.current = {
      session: readerSession, status: readerStatus, page: readerPage,
      pageCount: readerPageCount, selectedBookId, anchorText, tab
    };
  }, [readerSession, readerStatus, readerPage, readerPageCount, selectedBookId, anchorText, tab]);

  useEffect(() => {
    return () => { if (pageSyncTimerRef.current) clearTimeout(pageSyncTimerRef.current); };
  }, []);

  // Save progress on page unload
  useEffect(() => {
    function onBeforeUnload() {
      flushPageSync();
    }
    window.addEventListener("beforeunload", onBeforeUnload);
    return () => window.removeEventListener("beforeunload", onBeforeUnload);
  }, []);

  useEffect(() => {
    function onVisibilityChange() {
      const state = readerStateRef.current;
      if (document.hidden && state.tab === "reader" && state.status === "ACTIVE" && state.session?.sessionId) {
        flushPageSync();
        autoPausedSessionRef.current = state.session.sessionId;
        void pauseCurrentReader();
        return;
      }
      if (!document.hidden && state.tab === "reader" && state.status === "PAUSED" && state.session?.sessionId && state.selectedBookId && autoPausedSessionRef.current === state.session.sessionId) {
        void resumeVisibleReader(state.session.sessionId, state.page);
      }
    }
    document.addEventListener("visibilitychange", onVisibilityChange);
    return () => document.removeEventListener("visibilitychange", onVisibilityChange);
  }, []);

  function flushPageSync() {
    if (pageSyncTimerRef.current) {
      clearTimeout(pageSyncTimerRef.current);
      pageSyncTimerRef.current = null;
    }
    if (pageSyncPendingRef.current) {
      const state = readerStateRef.current;
      if (state.session?.sessionId && state.selectedBookId && state.status === "ACTIVE") {
        const pageTotal = state.pageCount || 0;
        api.pageTurn(state.session.sessionId, state.page).catch(() => {});
        api.updateProgress(state.selectedBookId, {
          pageNumber: state.page,
          anchorText: state.anchorText,
          completionPercentage: pageTotal ? Math.round((state.page / pageTotal) * 10000) / 100 : 0
        }).catch(() => {});
      }
      pageSyncPendingRef.current = false;
    }
  }

  async function run(action, successMessage, options = {}) {
    if (!options.quiet) setBusy(true);
    setError("");
    setToast("");
    try {
      const result = await action();
      if (successMessage) setToast(successMessage);
      return result;
    } catch (err) {
      setError(err.message);
      return null;
    } finally {
      if (!options.quiet) setBusy(false);
    }
  }

  async function loadMe() {
    if (!getTokens().accessToken) { setAuthChecked(true); return; }
    try { setUser(await api.me()); }
    catch { clearTokens(); setUser(null); }
    finally { setAuthChecked(true); }
  }

  async function submitLocalAuth(event) {
    event.preventDefault();
    const payload = authMode === "register" ? authForm : { email: authForm.email, password: authForm.password };
    const response = await run(() => (authMode === "register" ? api.register(payload) : api.login(payload)), authMode === "register" ? "Account created" : "Signed in");
    if (response) { saveTokens(response); await loadMe(); }
  }

  async function loadAll(options = {}) {
    await run(async () => {
      const [dashboard, heatmap, wrapped, library, sessions, currentGoal, profile, activeSessions] = await Promise.all([
        api.dashboard(year), api.heatmap(year), api.wrapped(year), api.library(),
        api.sessions(), api.goal(year), api.profile(), api.activeSessions()
      ]);
      setData((current) => ({ ...current, dashboard, heatmap, wrapped, library, sessions, goal: currentGoal, profile, activeSessions }));
      setGoal({ targetBooks: currentGoal?.targetBooks ?? 0, targetPages: currentGoal?.targetPages ?? 0, targetMinutes: currentGoal?.targetMinutes ?? 0 });
      if (!selectedBookId && library?.length) setSelectedBookId(library[0].book.id);
    }, null, options);
  }

  async function refreshSessionsAndLibrary() {
    try {
      const [library, sessions, activeSessions] = await Promise.all([api.library(), api.sessions(), api.activeSessions()]);
      setData((current) => ({ ...current, library, sessions, activeSessions }));
    } catch { /* non-critical */ }
  }

  async function refreshAccess() {
    const response = await run(() => api.refresh(), "Session refreshed");
    if (response) { saveTokens(response); await loadMe(); }
  }

  async function logout() {
    flushPageSync();
    await run(async () => {
      await api.logout();
      clearTokens();
      setUser(null);
      setData((current) => ({ ...current, library: [], sessions: [], activeSessions: [] }));
      setReaderSession(null);
      setSelectedBookId("");
      setReaderPage(1);
      setReaderPageCount(0);
      setReaderStatus("idle");
      setPinMode(false);
      setAnchorText("");
      currentReaderBookRef.current = null;
    }, "Signed out");
  }

  async function uploadBook(event) {
    event.preventDefault();
    if (!uploadFile) { setError("Choose a PDF file first."); return; }
    const uploaded = await run(() => api.uploadBook(uploadFile, cleanPayload(uploadDetails)), "Book uploaded");
    if (uploaded) {
      setUploadFile(null);
      setUploadDetails(emptyUploadDetails);
      event.target.reset();
      await loadAll();
      if (uploaded.bookId) { setSelectedBookId(uploaded.bookId); await goToTab("reader"); }
    }
  }

  async function saveGoal(event) {
    event.preventDefault();
    const saved = await run(() => api.saveGoal(year, cleanPayload(goal, ["targetBooks", "targetPages", "targetMinutes"])), "Goal saved");
    if (saved) await loadAll();
  }

  async function generateInsights() {
    const response = await run(() => api.insights(year), "Insights generated");
    if (response) setData((current) => ({ ...current, insights: response.insights || [] }));
  }

  async function generateRecommendations() {
    const response = await run(() => api.recommendations(), "Recommendations generated");
    if (response) setData((current) => ({ ...current, recommendations: response.recommendations || [] }));
  }

  async function summarize(event) {
    event.preventDefault();
    const response = await run(() => api.summarize(), "Summary ready");
    if (response) setSummary(response);
  }

  async function goToTab(nextTab) {
    if (nextTab !== "reader") {
      flushPageSync();
      await pauseCurrentReader();
    }
    setTab(nextTab);
  }

  async function selectReaderBook(bookId) {
    setSelectedBookId(bookId);
    if (tab === "reader") {
      if (currentReaderBookRef.current !== bookId) {
        await openReader(bookId);
      }
      return;
    }
    await goToTab("reader");
  }

  async function pauseCurrentReader() {
    const state = readerStateRef.current;
    if (state.status !== "ACTIVE" || !state.session?.sessionId) return;
    try {
      const next = await api.pauseSession(state.session.sessionId, state.page);
      setReaderStatus(next.status || "PAUSED");
      setReaderSession(normalizeSession(next));
    } catch (err) { setError(err.message); }
  }

  async function resumeVisibleReader(sessionId, pageNumber) {
    try {
      const next = await api.resumeSession(sessionId, pageNumber || 1);
      autoPausedSessionRef.current = null;
      setReaderStatus(next.status || "ACTIVE");
      setReaderSession(normalizeSession(next));
    } catch (err) { setError(err.message); }
  }

  async function openReader(bookId) {
    const book = data.library.find((item) => item.book.id === bookId)?.book || null;
    if (!book) return;
    setReaderLoading(true);
    setPinMode(false);
    try {
      const savedProgress = await api.progress(bookId).catch(() => null);
      const savedPin = decodePin(savedProgress?.anchorText);
      const initialPage = savedPin?.pageNumber || savedProgress?.pageNumber || 1;
      const currentSessionMatchesBook = readerSession?.sessionId && currentReaderBookRef.current === bookId;
      const existing = data.activeSessions.find((session) => session.book.id === bookId && session.status === "ACTIVE");
      const started = currentSessionMatchesBook && readerStatus === "PAUSED"
        ? await api.resumeSession(readerSession.sessionId, initialPage)
        : existing || await api.startReadingSession(bookId, initialPage);
      const session = normalizeSession(started);
      const pageNumber = savedPin?.pageNumber || savedProgress?.pageNumber || session.currentPage || initialPage;
      setReaderSession(session);
      setReaderStatus(session.status || "ACTIVE");
      setReaderPage(pageNumber);
      setReaderPageCount(book.pageCount || 0);
      setAnchorText(savedProgress?.anchorText || "");
      currentReaderBookRef.current = bookId;
      viewerRef.current?.goToPage(pageNumber);
      await refreshSessionsAndLibrary();
    } catch (err) { setError(err.message); }
    finally { setReaderLoading(false); }
  }

  async function changePage(nextPage) {
    if (!readerSession) return;
    const pageCount = viewerRef.current?.getPageCount() || readerPageCount || 1;
    const safePage = Math.max(1, Math.min(pageCount, nextPage));
    viewerRef.current?.goToPage(safePage);
    setReaderPage(safePage);
    schedulePageSync(safePage, pageCount);
  }

  function handleViewerLoad(totalPages) { setReaderPageCount(totalPages || 0); }

  function handleViewerPageChange(pageNumber, totalPages) {
    setReaderPage(pageNumber);
    if (totalPages) setReaderPageCount(totalPages);
    schedulePageSync(pageNumber, totalPages || readerPageCount);
  }

  function schedulePageSync(pageNumber, totalPages) {
    if (pageSyncTimerRef.current) clearTimeout(pageSyncTimerRef.current);
    pageSyncPendingRef.current = true;
    pageSyncTimerRef.current = setTimeout(async () => {
      pageSyncTimerRef.current = null;
      pageSyncPendingRef.current = false;
      const state = readerStateRef.current;
      if (!state.session?.sessionId || !state.selectedBookId || state.status !== "ACTIVE") return;
      const pageTotal = totalPages || state.pageCount || 0;
      try {
        const nextSession = await api.pageTurn(state.session.sessionId, pageNumber);
        setReaderSession(normalizeSession(nextSession));
        setReaderStatus(nextSession.status || state.status);
        await api.updateProgress(state.selectedBookId, {
          pageNumber, anchorText: state.anchorText,
          completionPercentage: pageTotal ? Math.round((pageNumber / pageTotal) * 10000) / 100 : 0
        });
      } catch (err) { setError(err.message); }
    }, 3000);
  }

  async function togglePause() {
    if (!readerSession) return;
    flushPageSync();
    if (readerStatus === "PAUSED") {
      const next = await api.resumeSession(readerSession.sessionId, readerPage);
      autoPausedSessionRef.current = null;
      setReaderStatus(next.status || "ACTIVE");
      setReaderSession(normalizeSession(next));
      return;
    }
    autoPausedSessionRef.current = null;
    const next = await api.pauseSession(readerSession.sessionId, readerPage);
    setReaderStatus(next.status || "PAUSED");
    setReaderSession(normalizeSession(next));
  }

  async function closeReader() {
    if (!readerSession) return;
    flushPageSync();
    await api.closeSession(readerSession.sessionId, readerPage);
    autoPausedSessionRef.current = null;
    setReaderSession(null);
    setReaderStatus("idle");
    setPinMode(false);
    currentReaderBookRef.current = null;
    await refreshSessionsAndLibrary();
    setTab("library");
  }

  async function saveLinePin(text) {
    if (!selectedBookId || !text) return;
    try {
      const pageTotal = viewerRef.current?.getPageCount() || readerPageCount || 0;
      const pinValue = encodePin(readerPage, text);
      await api.updateProgress(selectedBookId, {
        pageNumber: readerPage, anchorText: pinValue,
        completionPercentage: pageTotal ? Math.round((readerPage / pageTotal) * 10000) / 100 : 0
      });
      setAnchorText(pinValue);
      setPinMode(false);
      setToast("Reading pin saved");
    } catch (err) { setError(err.message); }
  }

  async function clearLinePin() {
    if (!selectedBookId) return;
    try {
      const pageTotal = viewerRef.current?.getPageCount() || readerPageCount || 0;
      await api.updateProgress(selectedBookId, {
        pageNumber: readerPage, anchorText: "",
        completionPercentage: pageTotal ? Math.round((readerPage / pageTotal) * 10000) / 100 : 0
      });
      setAnchorText("");
      setPinMode(false);
      setToast("Reading pin removed");
    } catch (err) { setError(err.message); }
  }

  function startEditingBook(book) { setEditingBook(createEditableBook(book)); }
  function cancelEditingBook() { setEditingBook(null); }

  async function saveBookDetails(event) {
    event.preventDefault();
    if (!editingBook?.id) return;
    const { id, ...details } = editingBook;
    const saved = await run(() => api.updateBook(id, cleanPayload(details, ["pageCount", "publishedYear"])), "Book details updated");
    if (saved) { setEditingBook(null); await refreshSessionsAndLibrary(); }
  }

  async function deleteBook(bookId) {
    if (!window.confirm("Remove this book from your library?")) return;
    setBusy(true); setError(""); setToast("");
    try {
      await api.deleteUserBook(bookId);
      setToast("Book removed");
      if (selectedBookId === bookId) {
        autoPausedSessionRef.current = null;
        setSelectedBookId("");
        setReaderSession(null);
        setReaderStatus("idle");
        setReaderPage(1);
        setAnchorText("");
        currentReaderBookRef.current = null;
      }
      await refreshSessionsAndLibrary();
    } catch (err) { setError(err.message); }
    finally { setBusy(false); }
  }

  const handleTogglePin = useCallback(() => setPinMode((c) => !c), []);

  if (!authChecked) return <div className="center-screen">Loading ReadTrack AI</div>;

  if (!loggedIn) {
    return (
      <main className="login-screen">
        <section className="login-panel">
          <div><p className="eyebrow">ReadTrack AI</p><h1>Reader-first library</h1></div>
          <div className="auth-toggle">
            <button type="button" className={authMode === "login" ? "selected" : ""} onClick={() => setAuthMode("login")}><LogIn size={16} /> Login</button>
            <button type="button" className={authMode === "register" ? "selected" : ""} onClick={() => setAuthMode("register")}><UserPlus size={16} /> Register</button>
          </div>
          <form className="auth-form" onSubmit={submitLocalAuth}>
            {authMode === "register" && <Input label="Username" value={authForm.displayName} onChange={(value) => setAuthForm({ ...authForm, displayName: value })} />}
            <Input label="Email" type="email" value={authForm.email} onChange={(value) => setAuthForm({ ...authForm, email: value })} required />
            <Input label="Password" type="password" value={authForm.password} onChange={(value) => setAuthForm({ ...authForm, password: value })} required />
            <button className="primary-action" type="submit">{authMode === "register" ? <UserPlus size={18} /> : <LogIn size={18} />}{authMode === "register" ? "Create Account" : "Login"}</button>
          </form>
          <div className="auth-divider"><span>or</span></div>
          <a className="primary-action" href={OAUTH_URL}><Sparkles size={18} /> Continue with Google</a>
          {error && <Notice tone="error" message={error} />}
        </section>
      </main>
    );
  }

  return (
    <main className="app-shell">
      <aside className="sidebar">
        <div className="brand"><BookOpen size={24} /><div><strong>ReadTrack AI</strong><span>{user.email}</span></div></div>
        <nav className="nav-list">
          {tabs.map((item) => {
            const Icon = item.icon;
            return <button key={item.id} type="button" className={tab === item.id ? "active" : ""} onClick={() => goToTab(item.id)}><Icon size={18} /><span>{item.label}</span></button>;
          })}
        </nav>
        <div className="sidebar-actions">
          <button type="button" onClick={refreshAccess}><RefreshCw size={18} /><span>Refresh</span></button>
          <button type="button" onClick={logout}><LogOut size={18} /><span>Logout</span></button>
        </div>
      </aside>

      <section className={tab === "reader" ? "workspace workspace-reader" : "workspace"}>
        {tab !== "reader" && (
          <header className="topbar">
            <div><p className="eyebrow">{user.displayName || "Reader"}</p><h1>{tabs.find((item) => item.id === tab)?.label}</h1></div>
            {tab === "dashboard" && <label className="year-control"><CalendarDays size={18} /><input value={year} type="number" onChange={(event) => setYear(Number(event.target.value))} /></label>}
          </header>
        )}
        {(toast || error || busy) && (
          <div className="notice-row">
            {busy && <Notice tone="info" message="Working..." />}
            {toast && <Notice tone="success" message={toast} />}
            {error && <Notice tone="error" message={error} />}
          </div>
        )}
        <Suspense fallback={<div className="panel"><p>Loading...</p></div>}>
          {tab === "dashboard" && <DashboardPage data={data} year={year} />}
          {tab === "upload" && <UploadPage uploadFile={uploadFile} setUploadFile={setUploadFile} uploadDetails={uploadDetails} setUploadDetails={setUploadDetails} uploadBook={uploadBook} />}
          {tab === "library" && <LibraryPage data={data} editingBook={editingBook} setEditingBook={setEditingBook} selectedBookId={selectedBookId} setSelectedBookId={setSelectedBookId} openReader={selectReaderBook} onStartEditBook={startEditingBook} onSaveBookDetails={saveBookDetails} onCancelEditBook={cancelEditingBook} onDeleteBook={deleteBook} />}
          {/* Reader stays mounted when active, unmounts when inactive.
              Cannot use display:none or visibility:hidden because PDF.js
              requires the container to have real dimensions during init. */}
          {tab === "reader" && (
            <ReaderPage
              book={selectedBook}
              readerSession={readerSession}
              readerStatus={readerStatus}
              page={readerPage}
              pageCount={readerPageCount}
              viewerRef={viewerRef}
              loading={readerLoading}
              anchorText={anchorText}
              pinMode={pinMode}
              onTogglePin={handleTogglePin}
              onAnchorPick={saveLinePin}
              onClearPin={clearLinePin}
              onOpen={openReader}
              onPageChange={changePage}
              onViewerLoad={handleViewerLoad}
              onViewerPageChange={handleViewerPageChange}
              onTogglePause={togglePause}
              onClose={closeReader}
              setSelectedBookId={setSelectedBookId}
              books={libraryBooks}
              authHeaders={authHeaders}
            />
          )}
          {tab === "sessions" && <SessionsPage sessions={data.sessions} library={data.library} dashboard={data.dashboard} heatmap={data.heatmap} onOpenBook={(bookId) => { setSelectedBookId(bookId); goToTab("reader"); }} />}
          {tab === "goals" && <GoalsPage goal={goal} setGoal={setGoal} saveGoal={saveGoal} currentGoal={data.goal} wrapped={data.wrapped} />}
          {tab === "ai" && <AiPage profile={data.profile} insights={data.insights} recommendations={data.recommendations} generateInsights={generateInsights} generateRecommendations={generateRecommendations} summarize={summarize} summary={summary} />}
        </Suspense>
      </section>
    </main>
  );
}
