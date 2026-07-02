import { getDocument, GlobalWorkerOptions } from "pdfjs-dist";
import {
  EventBus,
  PDFLinkService,
  PDFViewer
} from "pdfjs-dist/web/pdf_viewer.mjs";
import "pdfjs-dist/web/pdf_viewer.css";
import { forwardRef, useEffect, useImperativeHandle, useRef, useState } from "react";
import { api } from "./api.js";

GlobalWorkerOptions.workerSrc = new URL("pdfjs-dist/build/pdf.worker.min.mjs", import.meta.url).toString();

const zoomStep = 1.1;

const PdfJsViewer = forwardRef(function PdfJsViewer({
  bookId,
  headers = {},
  initialPage = 1,
  onDocumentLoad,
  onPageChange,
  onAnchorPick,
  onClearPin,
  onTogglePin,
  highlightedAnchor = "",
  pinMode = false
}, ref) {
  const containerRef = useRef(null);
  const viewerRef = useRef(null);
  const pdfViewerRef = useRef(null);
  const currentBookRef = useRef(null);
  const headersRef = useRef(headers);
  headersRef.current = headers;
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [page, setPage] = useState(initialPage || 1);
  const [pageCount, setPageCount] = useState(0);

  useImperativeHandle(ref, () => ({
    goToPage(nextPage) {
      const pdfViewer = pdfViewerRef.current;
      if (!pdfViewer?.pagesCount) return;
      pdfViewer.currentPageNumber = clampPage(nextPage, pdfViewer.pagesCount);
      containerRef.current?.focus();
    },
    zoomIn() {
      zoom(zoomStep);
    },
    zoomOut() {
      zoom(1 / zoomStep);
    },
    fitPageWidth() {
      if (pdfViewerRef.current) {
        pdfViewerRef.current.currentScaleValue = "page-width";
      }
    },
    getCurrentPage() {
      return pdfViewerRef.current?.currentPageNumber || page || 1;
    },
    getPageCount() {
      return pdfViewerRef.current?.pagesCount || pageCount || 0;
    }
  }), [page, pageCount]);

  useEffect(() => {
    if (!bookId || !containerRef.current || !viewerRef.current) return undefined;

    const abortController = new AbortController();
    const eventBus = new EventBus();
    const linkService = new PDFLinkService({ eventBus });
    const pdfViewer = new PDFViewer({
      container: containerRef.current,
      viewer: viewerRef.current,
      eventBus,
      linkService,
      removePageBorders: false,
      textLayerMode: 1,
      annotationMode: 1
    });

    pdfViewerRef.current = pdfViewer;
    linkService.setViewer(pdfViewer);
    setLoading(true);
    setError("");
    setPage(initialPage || 1);
    setPageCount(0);

    const onPagesInit = () => {
      pdfViewer.currentScaleValue = "page-width";
      if (initialPage) {
        pdfViewer.currentPageNumber = clampPage(initialPage, pdfViewer.pagesCount);
      }
      containerRef.current?.focus();
    };

    const onPageChanging = ({ pageNumber }) => {
      setPage(pageNumber);
      onPageChange?.(pageNumber, pdfViewer.pagesCount || 0);
    };

    eventBus.on("pagesinit", onPagesInit);
    eventBus.on("pagechanging", onPageChanging);

    const url = api.bookContentUrl(bookId);
    const loadingTask = getDocument({
      url,
      httpHeaders: headersRef.current,
      disableAutoFetch: false,
      disableStream: false,
      disableRange: false
    });

    loadingTask.promise
      .then((pdfDocument) => {
        if (abortController.signal.aborted) return;
        pdfViewer.setDocument(pdfDocument);
        linkService.setDocument(pdfDocument, null);
        currentBookRef.current = bookId;
        setPageCount(pdfDocument.numPages);
        onDocumentLoad?.(pdfDocument.numPages);
      })
      .catch((err) => {
        if (abortController.signal.aborted || err?.name === "AbortException") return;
        setError(err?.message || "Could not load PDF.");
      })
      .finally(() => {
        if (!abortController.signal.aborted) setLoading(false);
      });

    return () => {
      eventBus.off("pagesinit", onPagesInit);
      eventBus.off("pagechanging", onPageChanging);
      abortController.abort();
      pdfViewer.setDocument(null);
      linkService.setDocument(null, null);
      loadingTask.destroy();
      pdfViewerRef.current = null;
      currentBookRef.current = null;
    };
  }, [bookId]);

  useEffect(() => {
    const container = containerRef.current;
    if (!container) return;

    container.querySelectorAll(".reader-anchor-highlight").forEach((node) => {
      node.classList.remove("reader-anchor-highlight");
    });

    if (!highlightedAnchor) return;

    const normalizedAnchor = normalizeText(highlightedAnchor);
    const spans = container.querySelectorAll(".textLayer span");
    for (const span of spans) {
      const text = normalizeText(span.textContent || "");
      if (text && text === normalizedAnchor) {
        span.classList.add("reader-anchor-highlight");
        break;
      }
    }
  }, [highlightedAnchor, page]);

  function goToPage(nextPage) {
    const pdfViewer = pdfViewerRef.current;
    if (!pdfViewer?.pagesCount) return;
    pdfViewer.currentPageNumber = clampPage(nextPage, pdfViewer.pagesCount);
    containerRef.current?.focus();
  }

  function zoom(multiplier) {
    const pdfViewer = pdfViewerRef.current;
    if (!pdfViewer) return;
    pdfViewer.currentScale = Math.max(0.25, Math.min(4, pdfViewer.currentScale * multiplier));
  }

  function handleKeyDown(event) {
    if (event.target instanceof HTMLInputElement || event.target instanceof HTMLTextAreaElement) return;
    if (event.key === "ArrowRight" || event.key === "PageDown") {
      event.preventDefault();
      goToPage(page + 1);
    }
    if (event.key === "ArrowLeft" || event.key === "PageUp") {
      event.preventDefault();
      goToPage(page - 1);
    }
  }

  function handleViewerClick(event) {
    if (!pinMode) return;
    const span = event.target instanceof HTMLElement ? event.target.closest(".textLayer span") : null;
    const text = span?.textContent?.replace(/\s+/g, " ").trim() || "";
    if (!text) return;
    onAnchorPick?.(text);
    containerRef.current?.focus();
  }

  return (
    <div className="pdf-shell">
      <div className="pdf-toolbar">
        <div className="pdf-toolbar-group">
          <label className="pdf-page-jump">
            <input
              value={page}
              type="number"
              min="1"
              max={pageCount || undefined}
              onChange={(event) => goToPage(Number(event.target.value))}
            />
            <span>/ {pageCount || "..."}</span>
          </label>
        </div>
      </div>
      <div className="pdf-viewer-frame">
        {loading && <div className="pdf-status">Loading PDF...</div>}
        {error && <div className="pdf-status error">{error}</div>}
        <div
          ref={containerRef}
          className={`pdf-viewer-container ${pinMode ? "pin-mode" : ""}`}
          tabIndex={0}
          onClick={handleViewerClick}
          onKeyDown={handleKeyDown}
        >
          <div ref={viewerRef} className="pdfViewer" />
        </div>
      </div>
    </div>
  );
});

function clampPage(page, pageCount) {
  const numeric = Number.isFinite(Number(page)) ? Number(page) : 1;
  return Math.max(1, Math.min(pageCount || 1, numeric));
}

function normalizeText(value) {
  return value.replace(/\s+/g, " ").trim().toLowerCase();
}

export default PdfJsViewer;
