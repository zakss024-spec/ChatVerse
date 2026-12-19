import { useEffect, useState } from "react";
import { motion } from "motion/react";
import { PAGES, APP_VERSION } from "./content";
import { Link } from "./router";
import { audio } from "./audio";
import { scrollToEl } from "./smooth";
import { useCountdown } from "./useCountdown";

const Icon = ({ d }: { d: string }) => (
  <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" strokeWidth="1.6" strokeLinecap="round" strokeLinejoin="round" aria-hidden><path d={d} /></svg>
);

export function SoundButton({ compact = false }: { compact?: boolean }) {
  const [s, setS] = useState(audio.state);
  useEffect(() => audio.subscribe(setS), []);
  const label = s === "playing" ? "Suara menyala" : s === "muted" ? "Suara mati" : "Ketuk untuk suara";
  return (
    <button className={`sound ${s}`} onClick={() => audio.toggle()} aria-label={s === "playing" ? "Matikan suara" : "Nyalakan suara"}>
      <span className="eq" aria-hidden><i /><i /><i /><i /></span>
      {!compact && <span className="mono lbl">{label}</span>}
    </button>
  );
}

function useToc(path: string) {
  const [items, setItems] = useState<{ id: string; label: string }[]>([]);
  const [active, setActive] = useState("");
  useEffect(() => {
    let io: IntersectionObserver | null = null;
    const t = setTimeout(() => {
      const els = [...document.querySelectorAll<HTMLElement>("[data-toc]")].filter((e) => e.id);
      setItems(els.map((e) => ({ id: e.id, label: e.dataset.toc! })));
      io = new IntersectionObserver((es) => {
        const v = es.filter((e) => e.isIntersecting).sort((a, b) => a.boundingClientRect.top - b.boundingClientRect.top)[0];
        if (v) setActive(v.target.id);
      }, { rootMargin: "-20% 0px -65% 0px" });
      els.forEach((e) => io!.observe(e));
    }, 700);
    return () => { clearTimeout(t); io?.disconnect(); setItems([]); setActive(""); };
  }, [path]);
  return { items, active };
}

export default function Sidebar({ path, open, setOpen, min, setMin, onSearch }: {
  path: string; open: boolean; setOpen: (v: boolean) => void; min: boolean; setMin: (v: boolean) => void; onSearch: () => void;
}) {
  const c = useCountdown();
  const { items, active } = useToc(path);
  const groups = [...new Set(PAGES.map((p) => p.group))];
  const left = c.done ? "Sudah rilis" : `${c.d} hari ${String(c.h).padStart(2, "0")}:${String(c.m).padStart(2, "0")}:${String(c.s).padStart(2, "0")}`;
  return (
    <>
      <div className={`scrim ${open ? "on" : ""}`} onClick={() => setOpen(false)} aria-hidden />
      <aside className={`sb ${min ? "min" : ""} ${open ? "open" : ""}`} aria-label="Menu situs">
        <div className="sb-head">
          <Link to="/" className="brand" onClick={() => setOpen(false)}><span className="b-full">ChatVerse</span><span className="b-min" aria-hidden>C</span></Link>
          <button className="sb-toggle" onClick={() => setMin(!min)} aria-label={min ? "Lebarkan menu" : "Ciutkan menu"} title={min ? "Lebarkan" : "Ciutkan"}>
            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" strokeWidth="1.6" strokeLinecap="round" aria-hidden><path d={min ? "M9 6l6 6-6 6" : "M15 6l-6 6 6 6"} /></svg>
          </button>
        </div>
        <button className="sb-search" onClick={() => { onSearch(); setOpen(false); }}>
          <Icon d="M11 4a7 7 0 1 0 0 14 7 7 0 0 0 0-14zM20 20l-4-4" /><span className="t">Cari</span><kbd>Ctrl K</kbd>
        </button>
        <nav className="sb-nav">
          {groups.map((g) => (
            <div key={g} className="sb-group">
              <p className="mono">{g}</p>
              {PAGES.filter((p) => p.group === g).map((p) => {
                const on = p.path === path;
                return (
                  <Link key={p.key} to={p.path} className={`sb-link ${on ? "on" : ""}`} aria-current={on ? "page" : undefined} title={p.label} onClick={() => setOpen(false)}>
                    {on && <motion.i layoutId="sb-mark" className="mark" transition={{ type: "spring", stiffness: 420, damping: 36 }} />}
                    <Icon d={p.icon} /><span className="t"><b>{p.label}</b><small>{p.line}</small></span>
                  </Link>
                );
              })}
            </div>
          ))}
          {items.length > 1 && (
            <div className="sb-toc">
              <p className="mono">Di halaman ini</p>
              {items.map((i) => (
                <a key={i.id} href={`#${i.id}`} className={active === i.id ? "on" : ""} onClick={(e) => { e.preventDefault(); scrollToEl(`#${i.id}`); setOpen(false); }}>{i.label}</a>
              ))}
            </div>
          )}
        </nav>
        <div className="sb-foot">
          <Link to="/unduh" className="sb-dl" onClick={() => setOpen(false)}>
            <span className="mono">{c.done ? "Rilis" : "Rilis 20 Des, 09.00 WIB"}</span>
            <b>{left}</b>
          </Link>
          <div className="sb-row"><SoundButton /><span className="mono ver">v{APP_VERSION}</span></div>
        </div>
      </aside>
    </>
  );
}
