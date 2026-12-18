import { createContext, useContext, useEffect } from "react";
import { AnimatePresence, motion } from "motion/react";
import { HOTSPOTS, SCREENS } from "./content";
import DragZone from "./sections/DragZone";

export const DockCtx = createContext<{ screen: number; focus: string | null; show: (screen: number, id?: string) => void }>({ screen: 0, focus: null, show: () => {} });

/** HP 3D yang menempel di kolom kanan. Posisi dan ukurannya dibaca Scene dari elemen .dock-slot. */
export function Dock() {
  const { screen, focus, show } = useContext(DockCtx);
  const spots = HOTSPOTS.filter((h) => h.screen === screen);
  const active = HOTSPOTS.find((h) => h.id === focus && h.screen === screen) ?? spots[0];
  return (
    <aside className="dock" id="dock" aria-label="Model HP 3D">
      <DragZone className="dock-slot" hint="geser HP-nya" />
      <div className="dock-note">
        <div className="dock-chips">
          {SCREENS.map((s, i) => <button key={s.key} className={i === screen ? "on" : ""} onClick={() => show(i)} aria-pressed={i === screen}>{s.label}</button>)}
        </div>
        <AnimatePresence mode="wait">
          {active && (
            <motion.div key={active.id} className="dock-card" initial={{ opacity: 0, y: 6 }} animate={{ opacity: 1, y: 0 }} exit={{ opacity: 0 }} transition={{ duration: 0.2 }}>
              <p className="mono"><b>{String(spots.indexOf(active) + 1).padStart(2, "0")}</b>/{String(spots.length).padStart(2, "0")} · {active.title}</p>
              <p>{active.text}</p>
              <div className="card-tabs">{spots.map((h, i) => <button key={h.id} className={h.id === active.id ? "on" : ""} onClick={() => show(screen, h.id)} aria-label={h.title}>{i + 1}</button>)}</div>
            </motion.div>
          )}
        </AnimatePresence>
      </div>
    </aside>
  );
}

/** Ganti layar HP saat bagian bertanda data-screen melewati tengah layar. */
export function useDockSections() {
  const { show } = useContext(DockCtx);
  useEffect(() => {
    const els = [...document.querySelectorAll<HTMLElement>("[data-screen]")];
    const io = new IntersectionObserver((es) => {
      for (const e of es) if (e.isIntersecting) { const t = e.target as HTMLElement; show(+t.dataset.screen!, t.dataset.hs || undefined); }
    }, { rootMargin: "-45% 0px -50% 0px" });
    els.forEach((e) => io.observe(e));
    return () => io.disconnect();
  }, [show]);
}
