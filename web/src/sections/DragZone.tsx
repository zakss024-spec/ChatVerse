import { useRef } from "react";
import { store } from "../store";

/** Area di atas HP: geser kiri-kanan untuk memutar, atas-bawah untuk memiringkan. Scroll vertikal tetap jalan di layar sentuh. */
export default function DragZone({ className = "", hint }: { className?: string; hint?: string }) {
  const last = useRef<{ x: number; y: number; id: number } | null>(null);
  const moved = useRef(false);
  return (
    <div
      className={`dragzone ${className}`}
      onPointerDown={(e) => {
        (e.currentTarget as HTMLElement).setPointerCapture(e.pointerId);
        last.current = { x: e.clientX, y: e.clientY, id: e.pointerId };
        store.dragging = true; store.velY = 0; store.velX = 0; moved.current = false;
      }}
      onPointerMove={(e) => {
        if (!last.current) return;
        const dx = e.clientX - last.current.x, dy = e.clientY - last.current.y;
        last.current.x = e.clientX; last.current.y = e.clientY;
        if (e.pointerType === "touch" && Math.abs(dy) > Math.abs(dx) * 1.6 && !moved.current) return;
        moved.current = true;
        store.dragY += dx * 0.011; store.dragX += dy * 0.006;
        store.velY = dx * 0.011 * 0.35; store.velX = dy * 0.006 * 0.35;
      }}
      onPointerUp={() => { last.current = null; store.dragging = false; }}
      onPointerCancel={() => { last.current = null; store.dragging = false; }}
      role="img"
      aria-label="Model 3D HP dengan aplikasi ChatVerse. Geser untuk memutar."
    >
      {hint && <span className="drag-hint"><i aria-hidden>←</i> {hint} <i aria-hidden>→</i></span>}
    </div>
  );
}
