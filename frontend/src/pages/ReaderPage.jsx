import { BookOpen, ChevronLeft, ChevronRight, MapPin, Pause, Play, Square, X, ZoomIn, ZoomOut } from "lucide-react";
import { memo, useMemo } from "react";
import PdfJsViewer from "../PdfJsViewer.jsx";
import { BookCard } from "../components/CommonComponents.jsx";
import { decodePin } from "../components/sessionHelpers.js";

const ReaderPage = memo(function ReaderPage({
  book,
  readerStatus,
  page,
  pageCount,
  viewerRef,
  loading,
  anchorText,
  pinMode,
  onTogglePin,
  onAnchorPick,
  onClearPin,
  onOpen,
  onPageChange,
  onViewerLoad,
  onViewerPageChange,
  onTogglePause,
  onClose,
  setSelectedBookId,
  books,
  authHeaders
}) {
  const pinnedLine = useMemo(() => decodePin(anchorText)?.text || "", [anchorText]);

  if (!book) {
    return (
      <section className="panel reader-empty">
        <h2>Open a book</h2>
        <p className="muted">Pick a PDF from your shelf and the reader will start a reading session automatically.</p>
        <div className="item-grid">
          {books.map((item) => <BookCard key={item.id} book={item} onOpen={() => { setSelectedBookId(item.id); onOpen(item.id); }} />)}
        </div>
      </section>
    );
  }

  return (
    <section className="panel reader-stage reader-stage-wide">
      <div className="reader-layout reader-layout-wide">
        <div className="reader-pdf-wrap">
          <PdfJsViewer
            ref={viewerRef}
            bookId={book.id}
            headers={authHeaders}
            initialPage={page || 1}
            highlightedAnchor={pinnedLine}
            pinMode={pinMode}
            onTogglePin={onTogglePin}
            onAnchorPick={onAnchorPick}
            onClearPin={onClearPin}
            onDocumentLoad={onViewerLoad}
            onPageChange={onViewerPageChange}
          />
        </div>
        <aside className="reader-side-panel">
          <div className="reader-side-card reader-side-hero">
            <span className="reader-side-label">Now Reading</span>
            <h2>{book.title}</h2>
            <p>{book.author || "Unknown author"}</p>
          </div>
          <div className="reader-side-card">
            <span className="reader-side-label">Page</span>
            <strong>{page} / {pageCount || "..."}</strong>
            <p className="muted">The viewer now fills the available width for easier reading.</p>
          </div>
          <div className="reader-side-actions">
            <button type="button" className="secondary-action" onClick={() => onPageChange(page - 1)} disabled={loading || page <= 1}>
              <ChevronLeft size={18} />
              Prev
            </button>
            <button type="button" className="secondary-action" onClick={() => onPageChange(page + 1)} disabled={loading || page >= pageCount}>
              Next
              <ChevronRight size={18} />
            </button>
            <button type="button" className="secondary-action" onClick={onTogglePause} disabled={loading}>
              {readerStatus === "PAUSED" ? <Play size={18} /> : <Pause size={18} />}
              {readerStatus === "PAUSED" ? "Resume" : "Pause"}
            </button>
            <button type="button" className={pinMode ? "primary-action" : "secondary-action"} onClick={onTogglePin} disabled={loading}>
              <MapPin size={18} />
              {pinMode ? "Pick A Line" : "Bookmark Line"}
            </button>
            <button type="button" className="secondary-action" onClick={() => viewerRef.current?.zoomOut()} disabled={loading}>
              <ZoomOut size={18} />
              Zoom Out
            </button>
            <button type="button" className="secondary-action" onClick={() => viewerRef.current?.zoomIn()} disabled={loading}>
              <ZoomIn size={18} />
              Zoom In
            </button>
            <button type="button" className="secondary-action" onClick={() => viewerRef.current?.fitPageWidth()} disabled={loading}>
              <BookOpen size={18} />
              Fit Width
            </button>
            {pinnedLine && (
              <button type="button" className="secondary-action danger-action" onClick={onClearPin} disabled={loading}>
                <X size={18} />
                Clear Pin
              </button>
            )}
            <button type="button" className="primary-action" onClick={onClose} disabled={loading}>
              <Square size={18} />
              Close
            </button>
          </div>
          <div className="reader-side-card">
            <span className="reader-side-label">Bookmark</span>
            <p>{pinnedLine || "No saved line yet. Use Bookmark Line, then click a line in the PDF."}</p>
          </div>
        </aside>
      </div>
    </section>
  );
});

export default ReaderPage;
