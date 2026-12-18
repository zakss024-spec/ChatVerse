import { useEffect, useMemo, useState } from "react";
import { AnimatePresence, motion } from "motion/react";
import { FAQ_ALL } from "../content";
import { useLocation } from "../router";
import { PageHero } from "./common";

export default function Bantuan() {
  const { search } = useLocation();
  const [q, setQ] = useState("");
  const [cat, setCat] = useState("Semua");
  const [open, setOpen] = useState<number | null>(null);
  const cats = useMemo(() => ["Semua", ...new Set(FAQ_ALL.map((f) => f.c))], []);
  useEffect(() => {
    const n = new URLSearchParams(search).get("q");
    if (n !== null && FAQ_ALL[+n]) { setQ(""); setCat("Semua"); setOpen(+n); }
  }, [search]);
  const rows = FAQ_ALL.map((f, i) => ({ ...f, i })).filter((f) => (cat === "Semua" || f.c === cat) && (!q.trim() || `${f.q} ${f.a}`.toLowerCase().includes(q.trim().toLowerCase())));
  return (
    <div className="page">
      <PageHero k="bantuan" title="Bantuan" lead={`${FAQ_ALL.length} pertanyaan yang sering muncul. Ketik kata kunci atau pilih kategori.`} />
      <section className="psec wide" id="tanya" data-toc="Pertanyaan">
        <div className="filters">
          <input className="search" type="search" placeholder="Cari pertanyaan" value={q} onChange={(e) => setQ(e.target.value)} aria-label="Cari pertanyaan" />
          <div className="fchips" role="group" aria-label="Kategori">
            {cats.map((c) => <button key={c} className={cat === c ? "on" : ""} onClick={() => setCat(c)} aria-pressed={cat === c}>{c}</button>)}
          </div>
        </div>
        <div className="faq wide">
          {rows.map((f) => (
            <div key={f.i} className={open === f.i ? "on" : ""}>
              <button onClick={() => setOpen(open === f.i ? null : f.i)} aria-expanded={open === f.i}><span>{f.q}</span><i aria-hidden>{open === f.i ? "−" : "+"}</i></button>
              <AnimatePresence initial={false}>
                {open === f.i && <motion.p initial={{ height: 0, opacity: 0 }} animate={{ height: "auto", opacity: 1 }} exit={{ height: 0, opacity: 0 }} transition={{ duration: 0.25 }}>{f.a}</motion.p>}
              </AnimatePresence>
            </div>
          ))}
          {rows.length === 0 && <p className="empty">Tidak ada pertanyaan yang cocok. Coba kata kunci lain.</p>}
        </div>
      </section>
    </div>
  );
}
