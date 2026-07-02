import { BookOpen, Pencil, Trash2 } from "lucide-react";
import { memo } from "react";
import PdfCover from "../PdfCover.jsx";
import { api, getTokens } from "../api.js";
import { formatRecommendationType } from "./sessionHelpers.js";

export const Metric = memo(function Metric({ icon: Icon, label, value }) {
  return (
    <div className="metric">
      <Icon size={20} />
      <span>{label}</span>
      <strong>{value}</strong>
    </div>
  );
});

export function BookCard({ book, onOpen }) {
  return (
    <article className="book-card">
      <BookVisual book={book} />
      <strong>{book.title}</strong>
      <span>{book.author || "Unknown author"}</span>
      <div className="chips">
        <span>{book.genre || "No genre"}</span>
        <span>{book.pageCount || 0} pages</span>
      </div>
      {onOpen && (
        <button type="button" className="secondary-action" onClick={onOpen}>
          <BookOpen size={16} />
          Read
        </button>
      )}
    </article>
  );
}

export function LibraryCard({ book, active, onOpen, onEdit, onDelete }) {
  return (
    <article className={`library-card ${active ? "active" : ""}`}>
      <BookVisual book={book} />
      <strong>{book.title}</strong>
      <span>{book.author || "Unknown author"}</span>
      <div className="chips">
        <span>{book.genre || "No genre"}</span>
        <span>{book.pageCount || 0} pages</span>
      </div>
      <div className="library-card-actions">
        <button type="button" className="icon-action" onClick={onEdit} title="Edit book">
          <Pencil size={16} />
        </button>
        <button type="button" className="icon-action primary-icon" onClick={onOpen} title="Read book">
          <BookOpen size={16} />
        </button>
        <button type="button" className="icon-action danger-icon" onClick={onDelete} title="Delete book">
          <Trash2 size={16} />
        </button>
      </div>
    </article>
  );
}

export function BookVisual({ book, size = "default" }) {
  const accessToken = getTokens().accessToken;
  const headers = accessToken ? { Authorization: `Bearer ${accessToken}` } : {};
  const className = size === "large" ? "reader-cover" : size === "small" ? "book-cover small" : "book-cover";

  if (book.coverImageUrl) {
    return (
      <div className={className}>
        <img src={book.coverImageUrl} alt={book.title} />
      </div>
    );
  }

  return (
    <div className={className}>
      <PdfCover url={api.bookContentUrl(book.id)} headers={headers} alt={book.title} />
    </div>
  );
}

export function Input({ label, value, onChange, type = "text", required = false }) {
  return (
    <label className="field">
      {label}
      <input value={value} type={type} required={required} onChange={(event) => onChange(event.target.value)} />
    </label>
  );
}

export function Notice({ tone, message }) {
  return <div className={`notice ${tone}`}>{message}</div>;
}

export function Fact({ label, value }) {
  return (
    <>
      <dt>{label}</dt>
      <dd>{value || "Not enough data"}</dd>
    </>
  );
}

export function ListPanel({ title, items }) {
  return (
    <div className="panel">
      <h2>{title}</h2>
      <ul className="plain-list">
        {items.length ? items.map((item) => <li key={item}>{item}</li>) : <li>No results yet</li>}
      </ul>
    </div>
  );
}

export function RecommendationPanel({ items }) {
  return (
    <div className="panel">
      <div className="section-head">
        <h2>Recommendations</h2>
        <span>Built from your shelf, reading progress, and habits</span>
      </div>
      {items.length ? (
        <div className="recommendation-list">
          {items.map((item, index) => (
            <article className="recommendation-card" key={`${item.title || item.reason}-${index}`}>
              <div className="recommendation-meta">
                <span className="recommendation-type">{formatRecommendationType(item.recommendationType)}</span>
                <strong>{item.confidence}% match</strong>
              </div>
              <h3>{item.title}</h3>
              {(item.author || item.genre) && (
                <p className="muted">{[item.author, item.genre].filter(Boolean).join(" - ")}</p>
              )}
              <p>{item.reason}</p>
            </article>
          ))}
        </div>
      ) : (
        <p className="muted">No results yet</p>
      )}
    </div>
  );
}

export function ProgressBar({ label, value }) {
  return (
    <div className="progress-row">
      <span>{label}</span>
      <div className="progress-track"><i style={{ width: `${Math.min(100, value)}%` }} /></div>
      <strong>{Math.round(value)}%</strong>
    </div>
  );
}

export function ActivityRow({ session, onOpenBook }) {
  return (
    <div className="activity-row">
      <div>
        <strong>{session.book.title}</strong>
        <p className="muted">
          Pages {session.pageStart || session.currentPage || 1} {session.pageEnd ? `→ ${session.pageEnd}` : ""}
          {" • "}
          {session.pagesRead || 0} pages
          {" • "}
          {session.durationMinutes || 0} min
        </p>
      </div>
      <button type="button" className="secondary-action" onClick={() => onOpenBook(session.book.id)}>
        Open
      </button>
    </div>
  );
}

export function SummaryPanel({ summary }) {
  return (
    <div className="summary-stack">
      <div className="summary">
        <strong>Overview</strong>
        <p>{summary.overview}</p>
      </div>
      <SummarySection title="Reading Taste" items={summary.readingTaste} />
      <SummarySection title="Reading Pattern" items={summary.readingPattern} />
      <SummarySection title="Genres To Try" items={summary.genresToTry} />
      <SummarySection title="Next Steps" items={summary.nextSteps} />
    </div>
  );
}

function SummarySection({ title, items }) {
  if (!items?.length) return null;
  return (
    <div className="summary-detail-card">
      <h3>{title}</h3>
      <ul className="plain-list">
        {items.map((item, index) => <li key={`${title}-${index}`}>{item}</li>)}
      </ul>
    </div>
  );
}
