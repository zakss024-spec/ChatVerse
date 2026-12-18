import { useEffect, useRef, useState } from "react";
import { AnimatePresence, motion } from "motion/react";
import { HOTSPOTS, SCREENS, STORY } from "../content";
import { store } from "../store";
import { scrollToY } from "../smooth";
import DragZone from "./DragZone";

export default function Stage({ screen, focus, setFocus }: { screen: number; focus: string | null; setFocus: (id: string) => void }) {
  const track = useRef<HTMLElement>(null);
  const spots = HOTSPOTS.filter((h) => h.screen === screen);
  const active = HOTSPOTS.find((h) => h.id === focus) ?? spots[0];
  const step = STORY[screen];

  const jump = (i: number) => {
    const el = track.current; if (!el) return;
    const top = el.getBoundingClientRect().top + window.scrollY;
    const span = el.offsetHeight - window.innerHeight;
    scrollToY(top + span * ((i + 0.5) / SCREENS.length));
  };

  return (
    <section className="stage-track" id="bedah" data-toc="Isi aplikasi" ref={track} aria-label="Isi aplikasi">
      <div className="stage">
        <div className="stage-copy">
          <p className="mono">// isi aplikasi · {step.n}/05</p>
          <AnimatePresence mode="wait">
            <motion.div key={screen} initial={{ opacity: 0, y: 18 }} animate={{ opacity: 1, y: 0 }} exit={{ opacity: 0, y: -12 }} transition={{ duration: 0.28 }}>
              <h2>{step.title}</h2>
              <p className="stage-body">{step.body}</p>
            </motion.div>
          </AnimatePresence>
          <nav className="chips" aria-label="Pilih layar">
            {SCREENS.map((s, i) => (
              <button key={s.key} className={i === screen ? "on" : ""} onClick={() => jump(i)} aria-pressed={i === screen}>{s.label}</button>
            ))}
          </nav>
          <div className="card" aria-live="polite">
            <AnimatePresence mode="wait">
              {active && (
                <motion.div key={active.id} initial={{ opacity: 0, x: -10 }} animate={{ opacity: 1, x: 0 }} exit={{ opacity: 0 }} transition={{ duration: 0.22 }}>
                  <p className="mono"><b>{String(spots.indexOf(active) + 1).padStart(2, "0")}</b> / {String(spots.length).padStart(2, "0")}</p>
                  <h3>{active.title}</h3>
                  <p>{active.text}</p>
                </motion.div>
              )}
            </AnimatePresence>
            <div className="card-tabs">
              {spots.map((h, i) => (
                <button key={h.id} className={h.id === active?.id ? "on" : ""} onClick={() => setFocus(h.id)} aria-label={h.title}>{i + 1}</button>
              ))}
            </div>
          </div>
          <p className="mono tiny">Geser HP untuk memutar · ketuk titik bernomor · scroll untuk ganti layar</p>
        </div>
        <DragZone className="stage-drag" />
      </div>
    </section>
  );
}

/** Titik penjelasan yang menempel di layar HP 3D. Posisinya diperbarui tiap frame oleh Scene. */
export function HotspotLayer({ focus, setFocus }: { focus: string | null; setFocus: (id: string) => void }) {
  return (
    <div className="hs-layer">
      {HOTSPOTS.map((h) => {
        const idx = HOTSPOTS.filter((x) => x.screen === h.screen).indexOf(h) + 1;
        return (
          <button
            key={h.id}
            ref={(el) => { if (el) hotspotRegistry.set(h.id, el); else hotspotRegistry.delete(h.id); }}
            className={`hs ${focus === h.id ? "on" : ""}`}
            onClick={() => setFocus(h.id)}
            aria-label={`${h.title}: tampilkan penjelasan`}
          ><span>{idx}</span></button>
        );
      })}
    </div>
  );
}
import { hotspotEls as hotspotRegistry } from "../hotspots";
export function useStageProgress(onScreen: (i: number) => void) {
  const [, force] = useState(0);
  useEffect(() => {
    let raf = 0; let lastScreen = -1;
    const loop = () => {
      const vh = window.innerHeight;
      const hero = document.querySelector(".hero") as HTMLElement | null;
      const track = document.querySelector(".stage-track") as HTMLElement | null;
      if (hero && track) {
        const hr = hero.getBoundingClientRect(), tr = track.getBoundingClientRect();
        let mode: "hero" | "stage" | "off" = "off";
        if (tr.top < vh * 0.55 && tr.bottom > vh * 0.45) mode = "stage";
        else if (hr.bottom > vh * 0.35) mode = "hero";
        store.mode = mode;
        if (mode === "stage") {
          const span = tr.height - vh;
          const p = Math.max(0, Math.min(0.9999, -tr.top / span));
          store.stageProgress = p;
          const s = Math.min(4, Math.floor(p * 5));
          if (s !== lastScreen) { lastScreen = s; store.screen = s; onScreen(s); }
        } else if (lastScreen !== (tr.top > 0 ? 0 : 4)) {
          lastScreen = tr.top > 0 ? 0 : 4; store.screen = lastScreen; onScreen(lastScreen);
        }
      }
      raf = requestAnimationFrame(loop);
    };
    raf = requestAnimationFrame(loop);
    force(1);
    return () => cancelAnimationFrame(raf);
  }, [onScreen]);
}
