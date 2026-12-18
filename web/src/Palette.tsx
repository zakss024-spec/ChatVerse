import { useEffect, useMemo, useRef, useState } from "react";
import { AnimatePresence, motion } from "motion/react";
import { FAQ_ALL, FEATURES, PAGES } from "./content";
import { navigate } from "./router";

type Item = { kind: string; title: string; sub: string; to: string; hay: string };

export default function Palette({ open, onClose }: { open: boolean; onClose: () => void }) {
  const [q, setQ] = useState("");
  const [i, setI] = useState(0);
  const input = useRef<HTMLInputElement>(null);
  const all = useMemo<Item[]>(() => [
    ...PAGES.map((p) => ({ kind: "Halaman", title: p.label, sub: p.line, to: p.path, hay: `${p.label} ${p.line}` })),
    ...FEATURES.map((f) => ({ kind: "Fitur", title: f.title, sub: f.line, to: `/fitur?f=${f.n}`, hay: `${f.title} ${f.line} ${f.detail}` })),
    ...FAQ_ALL.map((f, n) => ({ kind: "Bantuan", title: f.q, sub: f.a, to: `/bantuan?q=${n}`, hay: `${f.q} ${f.a}` })),
  ], []);
  const res = useMemo(() => {
    const t = q.trim().toLowerCase();
    if (!t) return all.filter((a) => a.kind === "Halaman");
    return all.map((a) => ({ a, s: (a.title.toLowerCase().includes(t) ? 2 : 0) + (a.hay.toLowerCase().includes(t) ? 1 : 0) })).filter((x) => x.s).sort((x, y) => y.s - x.s).slice(0, 9).map((x) => x.a);
  }, [q, all]);
  useEffect(() => { if (open) { setQ(""); setI(0); setTimeout(() => input.current?.focus(), 30); } }, [open]);
  useEffect(() => setI(0), [q]);
  const go = (it?: Item) => { if (!it) return; onClose(); navigate(it.to); };
  return (
    <AnimatePresence>
      {open && (
        <motion.div className="pal-wrap" initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }} transition={{ duration: 0.15 }} onMouseDown={onClose}>
          <motion.div className="pal" role="dialog" aria-label="Cari di situs" initial={{ y: -14, scale: 0.98 }} animate={{ y: 0, scale: 1 }} exit={{ y: -8, opacity: 0 }} transition={{ duration: 0.18 }} onMouseDown={(e) => e.stopPropagation()}
            onKeyDown={(e) => {
              if (e.key === "Escape") onClose();
              else if (e.key === "ArrowDown") { e.preventDefault(); setI((v) => Math.min(res.length - 1, v + 1)); }
              else if (e.key === "ArrowUp") { e.preventDefault(); setI((v) => Math.max(0, v - 1)); }
              else if (e.key === "Enter") go(res[i]);
            }}>
            <input ref={input} value={q} onChange={(e) => setQ(e.target.value)} placeholder="Cari halaman, fitur, atau pertanyaan" aria-label="Kata kunci" />
            <ul>
              {res.length === 0 && <li className="empty">Tidak ada yang cocok dengan “{q}”.</li>}
              {res.map((r, n) => (
                <li key={r.kind + r.title}><button className={n === i ? "on" : ""} onMouseEnter={() => setI(n)} onClick={() => go(r)}>
                  <span className="mono">{r.kind}</span><b>{r.title}</b><small>{r.sub}</small>
                </button></li>
              ))}
            </ul>
            <p className="mono pal-foot">↑↓ pilih · Enter buka · Esc tutup</p>
          </motion.div>
        </motion.div>
      )}
    </AnimatePresence>
  );
}
