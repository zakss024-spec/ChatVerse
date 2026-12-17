import { useEffect, useRef, useState } from "react";
import { AnimatePresence, motion, useScroll, useTransform } from "motion/react";
import { gsap, ScrollTrigger, lenis } from "../smooth";
import { FAQ, FEATURES, LOG, MARQUEE, STEPS } from "../content";
import { Countdown, DownloadButton } from "./Hero";
import { store } from "../store";

export function Heading({ n, title, kicker }: { n: string; title: string; kicker?: string }) {
  const ref = useRef<HTMLDivElement>(null);
  useEffect(() => {
    if (store.reduced || !ref.current) return;
    const t = gsap.from(ref.current.querySelectorAll(".rv"), {
      yPercent: 110, duration: 1, ease: "expo.out", stagger: 0.08,
      scrollTrigger: { trigger: ref.current, start: "top 85%" },
    });
    return () => { t.scrollTrigger?.kill(); t.kill(); };
  }, []);
  return (
    <div className="heading" ref={ref}>
      <p className="mono"><span className="mask"><span className="rv">// {n}{kicker ? ` · ${kicker}` : ""}</span></span></p>
      <h2><span className="mask"><span className="rv">{title}</span></span></h2>
    </div>
  );
}

export function Marquee() {
  const rows = useRef<HTMLDivElement[]>([]);
  useEffect(() => {
    if (store.reduced) return;
    let x1 = 0, x2 = 0, raf = 0;
    const loop = () => {
      const v = lenis ? lenis.velocity : 0;
      x1 -= 0.6 + Math.abs(v) * 0.35; x2 += 0.6 + Math.abs(v) * 0.35;
      rows.current.forEach((r, i) => {
        if (!r) return;
        const half = r.scrollWidth / 2;
        const x = i === 0 ? x1 : x2;
        r.style.transform = `translate3d(${((x % half) - (i === 0 ? 0 : half))}px,0,0)`;
      });
      raf = requestAnimationFrame(loop);
    };
    raf = requestAnimationFrame(loop);
    return () => cancelAnimationFrame(raf);
  }, []);
  const line = [...MARQUEE, ...MARQUEE];
  return (
    <section className="marquee" aria-label="Sorotan">
      {[0, 1].map((r) => (
        <div className={`mrow ${r ? "alt" : ""}`} key={r}>
          <div ref={(el) => { if (el) rows.current[r] = el; }} className="mtrack" aria-hidden={r === 1}>
            {(r ? [...line].reverse() : line).concat(r ? [...line].reverse() : line).map((t, i) => <span key={i}>{t}<i /></span>)}
          </div>
        </div>
      ))}
    </section>
  );
}

export function Features() {
  const [open, setOpen] = useState<string | null>("05");
  return (
    <section className="block" id="fitur">
      <Heading n="02" title="Semua fiturnya, satu per satu" kicker="18 fitur" />
      <ol className="index">
        {FEATURES.map((f) => {
          const on = open === f.n;
          return (
            <motion.li key={f.n} initial={{ opacity: 0, y: 24 }} whileInView={{ opacity: 1, y: 0 }} viewport={{ once: true, margin: "-8% 0px" }} transition={{ duration: 0.5, ease: [0.2, 0.7, 0.2, 1] }} className={on ? "on" : ""}>
              <button onClick={() => setOpen(on ? null : f.n)} aria-expanded={on}>
                <span className="mono n">{f.n}</span>
                <span className="t">{f.title}</span>
                <span className="l">{f.line}</span>
                <span className="mono s">{f.since ? `v${f.since}` : ""}</span>
                <span className="x" aria-hidden>{on ? "−" : "+"}</span>
              </button>
              <AnimatePresence initial={false}>
                {on && (
                  <motion.div className="det" initial={{ height: 0, opacity: 0 }} animate={{ height: "auto", opacity: 1 }} exit={{ height: 0, opacity: 0 }} transition={{ duration: 0.3 }}>
                    <p>{f.detail}</p>
                  </motion.div>
                )}
              </AnimatePresence>
            </motion.li>
          );
        })}
      </ol>
    </section>
  );
}

const LENS_TEXT = "Pesanmu tidak perlu terlihat seperti aplikasi chat lain. Isi layar di belakang tombol ikut dibiaskan.";

export function Glass() {
  const area = useRef<HTMLDivElement>(null);
  const lens = useRef<HTMLDivElement>(null);
  const mag = useRef<HTMLParagraphElement>(null);

  // Salinan teks di dalam lensa diperbesar di sekitar pusat lensa: itu yang terlihat sebagai pembiasan.
  const sync = () => {
    const a = area.current, l = lens.current, m = mag.current;
    if (!a || !l || !m) return;
    const ar = a.getBoundingClientRect(), lr = l.getBoundingClientRect();
    const lx = lr.left - ar.left, ly = lr.top - ar.top;
    m.style.width = ar.width + "px";
    m.style.left = -lx + "px"; m.style.top = -ly + "px";
    m.style.transformOrigin = `${lx + lr.width / 2}px ${ly + lr.height / 2}px`;
  };
  useEffect(() => {
    sync();
    window.addEventListener("resize", sync);
    return () => window.removeEventListener("resize", sync);
  }, []);

  return (
    <section className="block glass-sec" id="kaca">
      <Heading n="03" title="Kaca cair, coba sendiri" kicker="geser lensnya" />
      <div className="lens-area" ref={area}>
        <p className="bigtext" aria-hidden>{LENS_TEXT}</p>
        <motion.div
          ref={lens} className="lens" drag dragConstraints={area} dragElastic={0.12} dragMomentum
          onDrag={sync} onUpdate={sync} whileDrag={{ scale: 1.06 }} dragTransition={{ bounceStiffness: 220, bounceDamping: 18 }}
          aria-label="Lensa kaca yang bisa digeser" role="img"
        >
          <p className="bigtext mag" ref={mag} aria-hidden>{LENS_TEXT}</p>
          <span className="rim" />
        </motion.div>
      </div>
      <p className="side-note">Ini tiruan di browser: pembesaran, pergeseran warna di tepi, dan blur. Di app, efek serupa dihitung di GPU pada isi layar yang sebenarnya dan ikut bergerak bersama jarimu. Pembiasan penuh butuh Android 13 ke atas, blur butuh Android 12 ke atas.</p>
    </section>
  );
}

export function Changelog() {
  const ref = useRef<HTMLDivElement>(null);
  const { scrollYProgress } = useScroll({ target: ref, offset: ["start 70%", "end 60%"] });
  const h = useTransform(scrollYProgress, [0, 1], ["0%", "100%"]);
  return (
    <section className="block" id="catatan">
      <Heading n="04" title="Perjalanan versi" kicker="catatan rilis" />
      <div className="log" ref={ref}>
        <div className="spine"><motion.i style={{ height: h }} /></div>
        {LOG.map((l) => (
          <motion.article key={l.v} initial={{ opacity: 0, x: 24 }} whileInView={{ opacity: 1, x: 0 }} viewport={{ once: true, margin: "-10% 0px" }} transition={{ duration: 0.5 }}>
            <p className="ver">{l.v}</p>
            <div><h3>{l.title}</h3><ul>{l.items.map((it) => <li key={it}>{it}</li>)}</ul></div>
          </motion.article>
        ))}
      </div>
    </section>
  );
}

export function Install() {
  return (
    <section className="block" id="pasang">
      <Heading n="05" title="Cara memasang" kicker="empat langkah" />
      <ol className="steps">
        {STEPS.map((s, i) => (
          <motion.li key={s.t} initial={{ opacity: 0, y: 20 }} whileInView={{ opacity: 1, y: 0 }} viewport={{ once: true }} transition={{ delay: i * 0.06 }}>
            <b>{s.t}</b><span>{s.d}</span>
          </motion.li>
        ))}
      </ol>
      <p className="spec mono">Android 8.0+ · sekitar 76 MB · panggilan, siaran, dan musik status butuh internet</p>
    </section>
  );
}

export function Faq() {
  const [open, setOpen] = useState<number | null>(null);
  return (
    <section className="block" id="tanya">
      <Heading n="06" title="Tanya jawab" />
      <div className="faq">
        {FAQ.map((f, i) => (
          <div key={f.q} className={open === i ? "on" : ""}>
            <button onClick={() => setOpen(open === i ? null : i)} aria-expanded={open === i}><span>{f.q}</span><i aria-hidden>{open === i ? "−" : "+"}</i></button>
            <AnimatePresence initial={false}>
              {open === i && <motion.p initial={{ height: 0, opacity: 0 }} animate={{ height: "auto", opacity: 1 }} exit={{ height: 0, opacity: 0 }} transition={{ duration: 0.25 }}>{f.a}</motion.p>}
            </AnimatePresence>
          </div>
        ))}
      </div>
    </section>
  );
}

export function Final() {
  useEffect(() => {
    const st = ScrollTrigger.refresh; st();
  }, []);
  return (
    <section className="final" id="unduh">
      <p className="mono">// 07 · unduh</p>
      <h2>Siap ngobrol tanpa nomor HP?</h2>
      <Countdown big />
      <DownloadButton />
    </section>
  );
}

export function Footer() {
  return (
    <footer>
      <span>ChatVerse © 2026</span>
      <span className="mono">Lagu latar bukan karya ChatVerse; hak ciptanya milik pemegang aslinya.</span>
      <a href="#atas">Kembali ke atas ↑</a>
    </footer>
  );
}
