import { BookOpen } from "lucide-react";
import { getDocument, GlobalWorkerOptions } from "pdfjs-dist";
import { useEffect, useRef, useState } from "react";

GlobalWorkerOptions.workerSrc = new URL("pdfjs-dist/build/pdf.worker.min.mjs", import.meta.url).toString();

export default function PdfCover({ url, headers = {}, alt, className = "" }) {
  const canvasRef = useRef(null);
  const [hasError, setHasError] = useState(false);
  const headerSignature = JSON.stringify(headers);

  useEffect(() => {
    if (!url || !canvasRef.current) {
      setHasError(true);
      return undefined;
    }

    let cancelled = false;
    let loadingTask = null;
    let renderTask = null;

    async function renderPreview() {
      try {
        setHasError(false);
        loadingTask = getDocument({ url, httpHeaders: headers });
        const pdf = await loadingTask.promise;
        const page = await pdf.getPage(1);

        if (cancelled || !canvasRef.current) {
          await pdf.destroy();
          return;
        }

        const baseViewport = page.getViewport({ scale: 1 });
        const targetWidth = 220;
        const scale = targetWidth / baseViewport.width;
        const viewport = page.getViewport({ scale });
        const canvas = canvasRef.current;
        const context = canvas.getContext("2d");

        canvas.width = Math.ceil(viewport.width);
        canvas.height = Math.ceil(viewport.height);

        renderTask = page.render({
          canvasContext: context,
          viewport
        });

        await renderTask.promise;
        await pdf.destroy();
      } catch {
        if (!cancelled) {
          setHasError(true);
        }
      }
    }

    void renderPreview();

    return () => {
      cancelled = true;
      renderTask?.cancel?.();
      loadingTask?.destroy?.();
    };
  }, [headerSignature, url]);

  if (hasError) {
    return (
      <div className={`pdf-cover-fallback ${className}`.trim()} aria-label={alt}>
        <BookOpen size={32} />
      </div>
    );
  }

  return <canvas ref={canvasRef} className={`pdf-cover-canvas ${className}`.trim()} aria-label={alt} />;
}
