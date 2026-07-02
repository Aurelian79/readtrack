import { BookOpen, CalendarDays, Check, Clock, Library } from "lucide-react";
import { Metric, Fact } from "../components/CommonComponents.jsx";
import { formatNumber } from "../components/sessionHelpers.js";

export default function DashboardPage({ data, year }) {
  const dashboard = data.dashboard;
  const wrapped = data.wrapped;
  const heatmapDays = data.heatmap?.days || [];
  return (
    <div className="stack">
      <section className="metric-grid">
        <Metric icon={Library} label="Books" value={dashboard?.totalBooks ?? 0} />
        <Metric icon={BookOpen} label="Completed" value={dashboard?.completedBooks ?? 0} />
        <Metric icon={Clock} label="Hours" value={formatNumber(dashboard?.totalHours)} />
        <Metric icon={CalendarDays} label="Streak" value={`${dashboard?.currentStreakDays ?? 0}d`} />
      </section>
      <section className="panel">
        <div className="section-head">
          <h2>{year} Heatmap</h2>
          <span>{dashboard?.totalPages ?? 0} pages</span>
        </div>
        <div className="heatmap">
          {heatmapDays.map((day) => <span key={day.date} className={`heat heat-${day.intensity}`} title={`${day.date}: ${day.minutesRead} min, ${day.pagesRead} pages`} />)}
        </div>
      </section>
      <section className="split">
        <div className="panel">
          <h2>Wrapped</h2>
          <dl className="facts">
            <Fact label="Top genre" value={wrapped?.topGenre} />
            <Fact label="Top author" value={wrapped?.topAuthor} />
            <Fact label="Active month" value={wrapped?.mostActiveMonth} />
            <Fact label="Consistency" value={`${wrapped?.readingConsistencyScore ?? 0}%`} />
          </dl>
        </div>
        <div className="panel">
          <h2>Your shelf</h2>
          <div className="chips">
            {Object.entries(dashboard?.favoriteGenres || {}).map(([genre, count]) => <span key={genre}>{genre} - {count}</span>)}
            {!Object.keys(dashboard?.favoriteGenres || {}).length && <span>No genre data yet</span>}
          </div>
        </div>
      </section>
    </div>
  );
}
