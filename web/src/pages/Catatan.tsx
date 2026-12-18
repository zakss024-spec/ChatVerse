import { useRef } from "react";
import { motion, useScroll, useTransform } from "motion/react";
import { LOG } from "../content";
import { PageHero } from "./common";

const SIZES = [{ v: "≤ 0.9.3", mb: 144 }, { v: "0.9.4", mb: 76 }];

export default function Catatan() {
  const ref = useRef<HTMLDivElement>(null);
  const { scrollYProgress } = useScroll({ target: ref, offset: ["start 70%", "end 60%"] });
  const h = useTransform(scrollYProgress, [0, 1], ["0%", "100%"]);
  return (
    <div className="page">
      <PageHero k="catatan rilis" title="Catatan rilis" lead="Apa yang berubah di tiap versi, dari yang terbaru. Isinya diambil dari catatan rilis aplikasi." />
      <section className="psec wide" id="ukuran" data-toc="Ukuran APK">
        <h2>Ukuran APK</h2>
        <div className="bars">
          {SIZES.map((s) => (
            <div key={s.v} className="bar"><span className="mono">{s.v}</span>
              <motion.i initial={{ width: 0 }} whileInView={{ width: `${(s.mb / 144) * 100}%` }} viewport={{ once: true }} transition={{ duration: 0.9, ease: [0.2, 0.7, 0.2, 1] }} />
              <b>± {s.mb} MB</b></div>
          ))}
        </div>
        <p className="side-note">Mulai 0.9.4 versi emulator tidak ikut dibungkus ke APK. HP Android biasa tidak terpengaruh.</p>
      </section>
      <section className="psec wide" id="versi" data-toc="Semua versi">
        <div className="log" ref={ref}>
          <div className="spine"><motion.i style={{ height: h }} /></div>
          {LOG.map((l, i) => (
            <motion.article key={l.v} id={`v${l.v.replace(/\./g, "-")}`} data-toc={`v${l.v}`} initial={{ opacity: 0, x: 24 }} whileInView={{ opacity: 1, x: 0 }} viewport={{ once: true, margin: "-10% 0px" }} transition={{ duration: 0.5 }}>
              <p className="ver">{l.v}{i === 0 && <em className="mono tag">terbaru</em>}</p>
              <div><h3>{l.title}</h3><ul>{l.items.map((it) => <li key={it}>{it}</li>)}</ul></div>
            </motion.article>
          ))}
        </div>
      </section>
    </div>
  );
}
