export function formatNumber(value) {
  return Number(value || 0).toLocaleString(undefined, { maximumFractionDigits: 1 });
}

export function formatRecommendationType(value) {
  if (!value) return "Recommendation";
  return value.charAt(0) + value.slice(1).toLowerCase();
}

export function formatShortDate(value) {
  return value.toLocaleDateString(undefined, { month: "short", day: "numeric", year: "numeric" });
}

export function formatSessionLabel(dateValue) {
  const date = new Date(dateValue);
  const today = new Date();
  const yesterday = new Date();
  yesterday.setDate(today.getDate() - 1);
  if (sameDay(date, today)) return "Today";
  if (sameDay(date, yesterday)) return "Yesterday";
  return date.toLocaleDateString(undefined, { month: "long", day: "numeric" });
}

export function sameDay(a, b) {
  return a.getFullYear() === b.getFullYear() && a.getMonth() === b.getMonth() && a.getDate() === b.getDate();
}

export function groupSessionsByDay(sessions) {
  const groups = new Map();
  sessions.slice(0, 12).forEach((session) => {
    const label = formatSessionLabel(session.startedAt || session.endedAt || new Date());
    if (!groups.has(label)) groups.set(label, []);
    groups.get(label).push(session);
  });
  return Array.from(groups.entries()).map(([label, items]) => ({ label, items }));
}

export function sumPagesInLastDays(sessions, days) {
  const cutoff = new Date();
  cutoff.setDate(cutoff.getDate() - days);
  return sessions
    .filter((session) => new Date(session.startedAt || session.endedAt) >= cutoff)
    .reduce((sum, session) => sum + (session.pagesRead || 0), 0);
}

export function sumPagesInWindow(sessions, fromDaysAgo, toDaysAgo) {
  const newer = new Date();
  newer.setDate(newer.getDate() - fromDaysAgo);
  const older = new Date();
  older.setDate(older.getDate() - toDaysAgo);
  return sessions
    .filter((session) => {
      const date = new Date(session.startedAt || session.endedAt);
      return date <= newer && date >= older;
    })
    .reduce((sum, session) => sum + (session.pagesRead || 0), 0);
}

export function addDays(date, days) {
  const next = new Date(date);
  next.setDate(next.getDate() + days);
  return next;
}

export function buildMilestones(currentPage, pageCount) {
  if (!pageCount) return [];
  const raw = [25, 50, 100, Math.ceil(pageCount * 0.1), Math.ceil(pageCount * 0.5)];
  return [...new Set(raw)]
    .filter((page) => page > currentPage && page <= pageCount)
    .sort((a, b) => a - b)
    .slice(0, 5)
    .map((page) => page === Math.ceil(pageCount * 0.1)
      ? `Page ${page} • First 10%`
      : page === Math.ceil(pageCount * 0.5)
        ? `Page ${page} • Halfway point`
        : `Page ${page}`);
}

export function buildSessionAnalytics(sessions, dashboard) {
  const weekCutoff = new Date();
  weekCutoff.setDate(weekCutoff.getDate() - 7);
  const weeklySessions = sessions.filter((session) => new Date(session.startedAt || session.endedAt) >= weekCutoff);
  const fastestPagesPerMinute = sessions
    .filter((session) => (session.durationMinutes || 0) > 0 && (session.pagesRead || 0) > 0)
    .reduce((best, session) => Math.max(best, (session.pagesRead || 0) / Math.max(1, session.durationMinutes || 1)), 0);
  const longestSession = sessions.reduce((best, session) => Math.max(best, session.durationMinutes || 0), 0);
  return {
    streak: dashboard?.currentStreakDays || 0,
    sessionsThisWeek: weeklySessions.length,
    avgSession: weeklySessions.length
      ? weeklySessions.reduce((sum, session) => sum + (session.durationMinutes || 0), 0) / weeklySessions.length
      : dashboard?.averageSessionMinutes || 0,
    fastestPagesPerMinute,
    longestSession
  };
}

export function buildProgressTimeline(sessions) {
  return sessions
    .slice()
    .sort((a, b) => new Date(a.startedAt) - new Date(b.startedAt))
    .slice(-6)
    .map((session) => ({
      date: new Date(session.startedAt || session.endedAt).toLocaleDateString(undefined, { month: "short", day: "numeric" }),
      page: session.pageEnd || session.currentPage || session.pageStart || 1,
      note: `${session.pagesRead || 0} pages in ${session.durationMinutes || 0} min`
    }));
}

export function buildWeekdayHeatmap(days) {
  const weekdayOrder = ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"];
  const totals = new Map(weekdayOrder.map((label) => [label, 0]));
  days.forEach((day) => {
    const date = new Date(day.date);
    const label = date.toLocaleDateString(undefined, { weekday: "short" });
    const normalized = label.slice(0, 3);
    if (totals.has(normalized)) {
      totals.set(normalized, totals.get(normalized) + (day.minutesRead || 0));
    }
  });
  const maxMinutes = Math.max(...totals.values(), 1);
  return weekdayOrder.map((label) => {
    const minutes = totals.get(label) || 0;
    return { label, minutes, level: minutes === 0 ? 0 : Math.max(1, Math.round((minutes / maxMinutes) * 5)) };
  });
}

export function buildReflection({ dashboard, activeBook, currentPage, pageCount, velocity, sessions }) {
  if (!sessions.length) {
    return "You have not logged enough reading yet to form a reliable pattern. A few real sessions will turn this page into a useful reading dashboard.";
  }
  if (activeBook && velocity > 0 && pageCount > 0) {
    return `You are building consistency before intensity, which is a smart way to approach a long book like ${activeBook.title}. At roughly ${formatNumber(velocity)} pages per day, even short sessions are starting to compound into visible progress.`;
  }
  if ((dashboard?.currentStreakDays || 0) >= 2) {
    return "Your streak is doing more for your reading life than any single long session would. Right now the pattern suggests that repeatability is your strongest reading skill.";
  }
  return "Your recent sessions are still short, but they are enough to start mapping a real habit. The next step is to make your reading cadence more regular so pace becomes meaningful.";
}

export function encodePin(pageNumber, text) {
  const cleanText = typeof text === "string" ? text.trim() : "";
  const safePage = Number(pageNumber) || 1;
  return cleanText ? `PIN::${safePage}::${cleanText}` : "";
}

export function decodePin(value) {
  if (typeof value !== "string" || !value.startsWith("PIN::")) return null;
  const match = value.match(/^PIN::(\d+)::([\s\S]+)$/);
  if (!match) return null;
  return { pageNumber: Number(match[1]) || 1, text: match[2].trim() };
}

export function cleanPayload(values, numericKeys = []) {
  return Object.fromEntries(
    Object.entries(values)
      .filter(([, value]) => value !== "" && value !== null && value !== undefined)
      .map(([key, value]) => [key, numericKeys.includes(key) ? Number(value) : value])
  );
}

export function normalizeSession(session) {
  return { ...session, sessionId: session.sessionId || session.id };
}
