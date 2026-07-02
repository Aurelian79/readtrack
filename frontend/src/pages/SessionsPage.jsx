import { BookOpen, CalendarDays, Check, Clock } from "lucide-react";
import { Metric, Fact, ActivityRow } from "../components/CommonComponents.jsx";
import {
  formatNumber,
  formatShortDate,
  sumPagesInLastDays,
  sumPagesInWindow,
  addDays,
  groupSessionsByDay,
  buildMilestones,
  buildSessionAnalytics,
  buildProgressTimeline,
  buildWeekdayHeatmap,
  buildReflection
} from "../components/sessionHelpers.js";

export default function SessionsPage({ sessions, library, dashboard, heatmap, onOpenBook }) {
  const activeEntry = library.find((item) => item.status === "READING") || library[0] || null;
  const activeBook = activeEntry?.book || null;
  const activeSessions = activeBook ? sessions.filter((session) => session.book.id === activeBook.id) : [];
  const currentPage = activeSessions.reduce((maxPage, session) => Math.max(maxPage, session.currentPage || session.pageEnd || session.pageStart || 1), 1);
  const pageCount = activeBook?.pageCount || 0;
  const completion = pageCount ? (currentPage / pageCount) * 100 : 0;
  const pagesThisWeek = sumPagesInLastDays(sessions, 7);
  const pagesPrevWeek = sumPagesInWindow(sessions, 8, 14);
  const velocity = pagesThisWeek / 7;
  const trend = velocity > (pagesPrevWeek / 7) + 0.25 ? "Improving" : velocity + 0.25 < (pagesPrevWeek / 7) ? "Slowing" : "Steady";
  const predictedFinish = activeBook && pageCount && velocity > 0
    ? addDays(new Date(), Math.ceil(Math.max(0, pageCount - currentPage) / velocity))
    : null;
  const groupedSessions = groupSessionsByDay(sessions);
  const timeline = buildProgressTimeline(activeSessions);
  const milestones = buildMilestones(currentPage, pageCount);
  const analytics = buildSessionAnalytics(sessions, dashboard);
  const reflection = buildReflection({ dashboard, activeBook, currentPage, pageCount, velocity, sessions });

  return (
    <div className="stack">
      {activeBook && (
        <section className="split sessions-top">
          <div className="panel continue-card">
            <div className="section-head">
              <h2>Continue Reading</h2>
              <span>{completion.toFixed(1)}% complete</span>
            </div>
            <strong className="continue-title">{activeBook.title}</strong>
            <p className="muted">{activeBook.author || "Unknown author"}</p>
            <div className="facts">
              <dt>Progress</dt>
              <dd>{currentPage} / {pageCount || "?"} pages</dd>
              <dt>Current pace</dt>
              <dd>{formatNumber(velocity)} pages/day</dd>
              <dt>Predicted completion</dt>
              <dd>{predictedFinish ? formatShortDate(predictedFinish) : "Need more reading data"}</dd>
            </div>
            <button type="button" className="primary-action" onClick={() => onOpenBook(activeBook.id)}>
              <BookOpen size={18} />
              Continue Reading
            </button>
          </div>
          <div className="panel">
            <div className="section-head">
              <h2>Reading Analytics</h2>
              <span>This week</span>
            </div>
            <div className="metric-grid metric-grid-compact">
              <Metric icon={CalendarDays} label="Streak" value={`${analytics.streak}d`} />
              <Metric icon={Clock} label="Sessions" value={analytics.sessionsThisWeek} />
              <Metric icon={BookOpen} label="Avg Session" value={`${formatNumber(analytics.avgSession)} min`} />
              <Metric icon={Check} label="Velocity" value={`${formatNumber(velocity)} p/day`} />
            </div>
            <div className="facts">
              <dt>Fastest session</dt>
              <dd>{analytics.fastestPagesPerMinute ? `${formatNumber(analytics.fastestPagesPerMinute)} pages/min` : "Not enough data"}</dd>
              <dt>Longest session</dt>
              <dd>{analytics.longestSession ? `${analytics.longestSession} min` : "Not enough data"}</dd>
              <dt>Trend</dt>
              <dd>{trend}</dd>
            </div>
          </div>
        </section>
      )}

      <section className="split sessions-top">
        <div className="panel">
          <div className="section-head">
            <h2>Reading Activity</h2>
            <span>{sessions.length} sessions</span>
          </div>
          <div className="activity-list">
            {groupedSessions.length ? groupedSessions.map((group) => (
              <div key={group.label} className="activity-group">
                <h3>{group.label}</h3>
                {group.items.map((session) => <ActivityRow key={session.id} session={session} onOpenBook={onOpenBook} />)}
              </div>
            )) : <p className="muted">No recent sessions yet.</p>}
          </div>
        </div>

        <div className="stack">
          <div className="panel">
            <div className="section-head">
              <h2>Reading Velocity</h2>
              <span>{trend}</span>
            </div>
            <div className="facts">
              <dt>Average</dt>
              <dd>{formatNumber(velocity)} pages/day</dd>
              <dt>Last 7 days</dt>
              <dd>{pagesThisWeek} pages</dd>
              <dt>Previous 7 days</dt>
              <dd>{pagesPrevWeek} pages</dd>
            </div>
          </div>
          <div className="panel">
            <div className="section-head">
              <h2>Upcoming Milestones</h2>
              <span>{activeBook ? activeBook.title : "Current read"}</span>
            </div>
            <ul className="plain-list">
              {milestones.length ? milestones.map((milestone) => <li key={milestone}>{milestone}</li>) : <li>No milestones yet</li>}
            </ul>
          </div>
        </div>
      </section>

      <section className="split sessions-top">
        <div className="panel">
          <div className="section-head">
            <h2>Progress Timeline</h2>
            <span>{activeBook ? activeBook.title : "Timeline"}</span>
          </div>
          <div className="timeline-list">
            {timeline.length ? timeline.map((item) => (
              <div key={`${item.date}-${item.page}`} className="timeline-row">
                <strong>{item.date}</strong>
                <span>Page {item.page}</span>
                <span>{item.note}</span>
              </div>
            )) : <p className="muted">Open a book and log sessions to see your progress timeline.</p>}
          </div>
        </div>
        <div className="panel">
          <div className="section-head">
            <h2>Weekly Reading Heatmap</h2>
            <span>Habit view</span>
          </div>
          <div className="weekday-heatmap">
            {buildWeekdayHeatmap(heatmap?.days || []).map((day) => (
              <div key={day.label} className="weekday-row">
                <span>{day.label}</span>
                <div className="weekday-bars" aria-hidden="true">
                  {Array.from({ length: 5 }).map((_, index) => (
                    <i key={index} className={index < day.level ? "filled" : ""} />
                  ))}
                </div>
                <strong>{day.minutes} min</strong>
              </div>
            ))}
          </div>
        </div>
      </section>

      <section className="panel">
        <div className="section-head">
          <h2>Today's Reflection</h2>
          <span>Reading coach</span>
        </div>
        <p className="reflection">{reflection}</p>
      </section>
    </div>
  );
}
