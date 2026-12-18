import { useContext, useEffect, useMemo, useState } from "react";
import { AnimatePresence, motion } from "motion/react";
import { CATS, FEATURES, FEATURE_META } from "../content";
import { Dock, DockCtx } from "../dock";
import { useLocation } from "../router";
import { scrollToEl } from "../smooth";
import { PageHero } from "./common";

export default function Fitur() {
  const { show } = useContext(DockCtx);
  const { search } = useLocation();
  const [cat, setCat] = useState<string>("Semua");
  const [q, setQ] = useState("");
  const [open, setOpen] = useState<string | null>(null);

  const pick = (n: string, toggle = true) => {
    const m = FEATURE_META[n];
    show(m.screen, m.hs);
    setOpen((o) => (toggle && o === n ? null : n));
  };
  useEffect(() => {
    const f = new URLSearchParams(search).get("f");
    if (f && FEATURE_META[f]) { setCat("Semua"); setQ(""); pick(f, false); setTimeout(() => scrollToEl(`#f${f}`), 500); }
    else show(1);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [search]);

  const list = useMemo(() => {
    const t = q.trim().toLowerCase();
    return FEATURES.filter((f) => (cat === "Semua" || FEATURE_META[f.n].c === cat) && (!t || `${f.title} ${f.line} ${f.detail}`.toLowerCase().includes(t)));
  }, [cat, q]);
  const count = (c: string) => FEATURES.filter((f) => FEATURE_META[f.n].c === c).length;

  return (
    <div className="page">
      <PageHero k="fitur" title="Semua fitur" lead="Pilih satu fitur dan HP di sebelah menampilkan layar tempat fitur itu dipakai. Titik bernomor di layar bisa diketuk untuk penjelasannya." />
      <div className="split">
        <section className="split-main" id="daftar" data-toc="Daftar fitur">
          <div className="filters">
            <input className="search" type="search" placeholder="Cari fitur" value={q} onChange={(e) => setQ(e.target.value)} aria-label="Cari fitur" />
            <div className="fchips" role="group" aria-label="Kategori">
              {["Semua", ...CATS].map((c) => (
                <button key={c} className={cat === c ? "on" : ""} onClick={() => setCat(c)} aria-pressed={cat === c}>{c}<sup>{c === "Semua" ? FEATURES.length : count(c)}</sup></button>
              ))}
            </div>
          </div>
          <ol className="index tight">
            <AnimatePresence initial={false} mode="popLayout">
              {list.map((f) => {
                const on = open === f.n; const m = FEATURE_META[f.n];
                return (
                  <motion.li layout key={f.n} id={`f${f.n}`} className={on ? "on" : ""} initial={{ opacity: 0, y: 14 }} animate={{ opacity: 1, y: 0 }} exit={{ opacity: 0, scale: 0.98 }} transition={{ duration: 0.3 }}>
                    <button onClick={() => pick(f.n)} onMouseEnter={() => matchMedia("(hover:hover)").matches && show(m.screen, m.hs)} aria-expanded={on}>
                      <span className="mono n">{f.n}</span>
                      <span className="t">{f.title}</span>
                      <span className="l">{f.line}</span>
                      <span className="mono s">{m.c}</span>
                      <span className="x" aria-hidden>{on ? "−" : "+"}</span>
                    </button>
                    <AnimatePresence initial={false}>
                      {on && (
                        <motion.div className="det" initial={{ height: 0, opacity: 0 }} animate={{ height: "auto", opacity: 1 }} exit={{ height: 0, opacity: 0 }} transition={{ duration: 0.28 }}>
                          <p>{f.detail}</p>
                          <p className="mono meta">{f.since ? `Sejak v${f.since}` : "Sejak versi awal"} · {m.c}</p>
                          <button className="see mono" onClick={() => scrollToEl("#dock")}>Lihat di layar HP ↑</button>
                        </motion.div>
                      )}
                    </AnimatePresence>
                  </motion.li>
                );
              })}
            </AnimatePresence>
          </ol>
          {list.length === 0 && <p className="empty">Tidak ada fitur yang cocok dengan “{q}”.</p>}
        </section>
        <Dock />
      </div>
    </div>
  );
}
