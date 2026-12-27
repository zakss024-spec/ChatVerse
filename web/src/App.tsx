import { lazy, Suspense, useCallback, useEffect, useState, type ComponentType } from "react";
import { AnimatePresence, motion } from "motion/react";
import { HOTSPOTS, PAGES } from "./content";
import { audio } from "./audio";
import { store } from "./store";
import { initSmooth, lenis, scrollToEl, ScrollTrigger } from "./smooth";
import { Link, useLocation } from "./router";
import { DockCtx } from "./dock";
import Sidebar, { SoundButton } from "./Sidebar";
import Palette from "./Palette";
import { HotspotLayer, useStageProgress } from "./sections/Stage";
import Home from "./pages/Home";
import Fitur from "./pages/Fitur";
import Keamanan from "./pages/Keamanan";
import Kaca from "./pages/Kaca";
import Panduan from "./pages/Panduan";
import Catatan from "./pages/Catatan";
import Bantuan from "./pages/Bantuan";
import Unduh from "./pages/Unduh";
import Tentang from "./pages/Tentang";
import NotFound from "./pages/NotFound";
import Undangan from "./pages/Undangan";

const Scene = lazy(() => import("./three/Scene"));

function hasWebGL() {
  try { const c = document.createElement("canvas"); return !!(c.getContext("webgl2") || c.getContext("webgl")); } catch { return false; }
}
const TITLES: Record<string, string> = { "/": "ChatVerse — chat Android tanpa nomor HP" };
const toTop = () => { if (lenis) lenis.scrollTo(0, { immediate: true }); else window.scrollTo(0, 0); };

export default function App() {
  const { path, hash } = useLocation();
  const [screen, setScreen] = useState(0);
  const [focus, setFocusState] = useState<string | null>(null);
  const [gl] = useState(hasWebGL);
  const [open, setOpen] = useState(false);
  const [pal, setPal] = useState(false);
  const [min, setMinState] = useState(() => {
    try { const v = localStorage.getItem("cv-sb"); if (v) return v === "min"; } catch { /* abaikan */ }
    return window.innerWidth < 1200;
  });
  const setMin = (v: boolean) => { setMinState(v); try { localStorage.setItem("cv-sb", v ? "min" : "full"); } catch { /* abaikan */ } };
  useEffect(() => { document.documentElement.dataset.sb = min ? "min" : "full"; }, [min]);

  const setFocus = useCallback((id: string) => { store.focus = id; setFocusState(id); }, []);
  const show = useCallback((i: number, id?: string) => {
    store.screen = i; setScreen(i);
    const f = id ?? HOTSPOTS.find((h) => h.screen === i)?.id ?? null;
    store.focus = f; setFocusState(f);
  }, []);

  useEffect(() => {
    initSmooth();
    audio.autoplay();
    let raf = 0;
    const loop = () => { document.documentElement.style.setProperty("--lvl", store.level.toFixed(3)); raf = requestAnimationFrame(loop); };
    raf = requestAnimationFrame(loop);
    const key = (e: KeyboardEvent) => {
      const t = e.target as HTMLElement;
      const typing = /INPUT|TEXTAREA/.test(t.tagName);
      if ((e.key === "k" && (e.metaKey || e.ctrlKey)) || (e.key === "/" && !typing)) { e.preventDefault(); setPal((v) => !v); }
    };
    addEventListener("keydown", key);
    return () => { cancelAnimationFrame(raf); removeEventListener("keydown", key); };
  }, []);

  const page = PAGES.find((p) => p.path === path);
  const inviteCode = path.match(/^\/i\/([0-9a-f]{16})$/)?.[1] ?? "";
  useEffect(() => {
    document.title = page ? (TITLES[path] ?? `${page.label} — ChatVerse`) : inviteCode ? "Undangan — ChatVerse" : "Halaman tidak ada — ChatVerse";
    if (path !== "/") store.mode = page?.dock ? "dock" : "off";
    setOpen(false);
  }, [path, page]);

  useStageProgress(useCallback((i: number) => { if (location.pathname !== "/") return; setScreen(i); const first = HOTSPOTS.find((h) => h.screen === i); setFocusState(first?.id ?? null); store.focus = first?.id ?? null; }, []));

  const after = () => {
    ScrollTrigger.refresh();
    if (location.hash) setTimeout(() => scrollToEl(location.hash), 80);
  };
  useEffect(() => { if (hash) setTimeout(() => scrollToEl(hash), 120); }, [hash]);

  const Page: ComponentType<any> = ({
    "/": Home, "/fitur": Fitur, "/keamanan": Keamanan, "/kaca": Kaca, "/panduan": Panduan, "/catatan": Catatan,
    "/bantuan": Bantuan, "/unduh": Unduh, "/tentang": Tentang,
  } as Record<string, ComponentType<any>>)[path] ?? (inviteCode ? Undangan : NotFound);

  return (
    <DockCtx.Provider value={{ screen, focus, show }}>
      {gl && <Suspense fallback={null}><Scene /></Suspense>}
      <div className="grain" aria-hidden />
      <header className="mbar">
        <button className="menu-btn" onClick={() => setOpen(true)} aria-label="Buka menu"><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" strokeWidth="1.7" strokeLinecap="round" aria-hidden><path d="M4 7h16M4 12h16M4 17h10" /></svg></button>
        <Link to="/" className="brand">ChatVerse</Link>
        <SoundButton compact />
      </header>
      <Sidebar path={path} open={open} setOpen={setOpen} min={min} setMin={setMin} onSearch={() => setPal(true)} />
      <Palette open={pal} onClose={() => setPal(false)} />
      <div className="content">
        <AnimatePresence mode="wait" onExitComplete={toTop}>
          <motion.main key={path} initial={{ opacity: 0, y: 22 }} animate={{ opacity: 1, y: 0 }} exit={{ opacity: 0, y: -10 }} transition={{ duration: 0.3, ease: [0.2, 0.7, 0.2, 1] }} onAnimationComplete={after}>
            <Page screen={screen} focus={focus} setFocus={setFocus} code={inviteCode} />
          </motion.main>
        </AnimatePresence>
        <footer className="foot">
          <div className="foot-grid">
            <div><b className="brand">ChatVerse</b><p>Aplikasi chat Android tanpa nomor HP.</p></div>
            {["Jelajah", "Pelajari", "Ikut serta"].map((g) => (
              <nav key={g} aria-label={g}><p className="mono">{g}</p>{PAGES.filter((p) => p.group === g).map((p) => <Link key={p.key} to={p.path}>{p.label}</Link>)}</nav>
            ))}
          </div>
          <div className="foot-base"><span>ChatVerse © 2026</span><span className="mono">Lagu latar bukan karya ChatVerse; hak ciptanya milik pemegang aslinya.</span><button onClick={() => { toTop(); }}>Ke atas ↑</button></div>
        </footer>
      </div>
      <HotspotLayer focus={focus} setFocus={setFocus} />
    </DockCtx.Provider>
  );
}
