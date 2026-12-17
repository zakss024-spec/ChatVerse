import { lazy, Suspense, useCallback, useEffect, useState } from "react";
import { HOTSPOTS } from "./content";
import { audio } from "./audio";
import { store } from "./store";
import { initSmooth, scrollToEl } from "./smooth";
import Hero from "./sections/Hero";
import Stage, { HotspotLayer, useStageProgress } from "./sections/Stage";
import { Changelog, Faq, Features, Final, Footer, Glass, Install, Marquee } from "./sections/Rest";

const Scene = lazy(() => import("./three/Scene"));

function hasWebGL() {
  try { const c = document.createElement("canvas"); return !!(c.getContext("webgl2") || c.getContext("webgl")); } catch { return false; }
}

function SoundButton() {
  const [s, setS] = useState(audio.state);
  useEffect(() => audio.subscribe(setS), []);
  const label = s === "playing" ? "Suara menyala" : s === "muted" ? "Suara mati" : "Ketuk di mana saja untuk suara";
  return (
    <button className={`sound ${s}`} onClick={() => audio.toggle()} aria-label={s === "playing" ? "Matikan suara" : "Nyalakan suara"}>
      <span className="eq" aria-hidden><i /><i /><i /><i /></span>
      <span className="mono">{label}</span>
    </button>
  );
}

export default function App() {
  const [screen, setScreen] = useState(0);
  const [focus, setFocusState] = useState<string | null>(null);
  const [gl] = useState(hasWebGL);
  const setFocus = useCallback((id: string) => { store.focus = id; setFocusState(id); }, []);

  useEffect(() => {
    initSmooth();
    audio.autoplay();
    let raf = 0;
    const loop = () => { document.documentElement.style.setProperty("--lvl", store.level.toFixed(3)); raf = requestAnimationFrame(loop); };
    raf = requestAnimationFrame(loop);
    return () => cancelAnimationFrame(raf);
  }, []);

  useStageProgress(useCallback((i: number) => { setScreen(i); const first = HOTSPOTS.find((h) => h.screen === i); setFocusState(first?.id ?? null); store.focus = first?.id ?? null; }, []));

  return (
    <>
      {gl && <Suspense fallback={null}><Scene /></Suspense>}
      <div className="grain" aria-hidden />
      <nav className="top" aria-label="Navigasi">
        <a className="brand" href="#atas" onClick={(e) => { e.preventDefault(); scrollToEl("#atas"); }}>ChatVerse</a>
        <div className="links">
          {[["#bedah", "Bedah"], ["#fitur", "Fitur"], ["#kaca", "Kaca"], ["#pasang", "Pasang"], ["#tanya", "Tanya"]].map(([h, t]) => (
            <a key={h} href={h} onClick={(e) => { e.preventDefault(); scrollToEl(h); }}>{t}</a>
          ))}
        </div>
        <SoundButton />
      </nav>
      <main>
        <Hero />
        <Marquee />
        <Stage screen={screen} focus={focus} setFocus={setFocus} />
        <Features />
        <Glass />
        <Changelog />
        <Install />
        <Faq />
        <Final />
      </main>
      <Footer />
      <HotspotLayer focus={focus} setFocus={setFocus} />
    </>
  );
}
