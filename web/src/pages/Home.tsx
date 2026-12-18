import { useEffect, useRef } from "react";
import { motion } from "motion/react";
import { PAGES } from "../content";
import { gsap } from "../smooth";
import Hero from "../sections/Hero";
import Stage from "../sections/Stage";
import { Final, Glass, Heading, Marquee } from "../sections/Rest";
import { Link } from "../router";

const FACTS: [number, string, string, string][] = [
  [18, "", "fitur", "dari chat sampai siaran langsung"],
  [76, " MB", "ukuran APK", "turun dari sekitar 144 MB"],
  [8, ".0+", "Android", "versi minimum"],
  [0, "", "nomor HP", "yang diminta saat mendaftar"],
];

function Facts() {
  const ref = useRef<HTMLElement>(null);
  useEffect(() => {
    const ctx = gsap.context(() => {
      gsap.utils.toArray<HTMLElement>(".fact b").forEach((el, i) => {
        const to = FACTS[i][0], o = { v: 0 };
        gsap.to(o, { v: to, duration: 1.4, ease: "power3.out", scrollTrigger: { trigger: el, start: "top 90%", once: true }, onUpdate: () => { el.firstChild!.textContent = String(Math.round(o.v)); } });
      });
    }, ref);
    return () => ctx.revert();
  }, []);
  return (
    <section className="block" id="angka" data-toc="Angka" ref={ref}>
      <Heading n="02" title="Angka-angkanya" />
      <div className="facts">
        {FACTS.map(([, suf, l, d]) => (
          <div className="fact" key={l}><b><span>0</span>{suf}</b><p>{l}</p><small>{d}</small></div>
        ))}
      </div>
    </section>
  );
}

function Explore() {
  return (
    <section className="block" id="jelajah" data-toc="Halaman lain">
      <Heading n="04" title="Halaman lain" />
      <ul className="explore">
        {PAGES.filter((p) => p.key !== "beranda").map((p, i) => (
          <motion.li key={p.key} initial={{ opacity: 0, y: 18 }} whileInView={{ opacity: 1, y: 0 }} viewport={{ once: true, margin: "-6% 0px" }} transition={{ delay: (i % 4) * 0.05 }}>
            <Link to={p.path}><span className="mono">{String(i + 1).padStart(2, "0")}</span><b>{p.label}</b><small>{p.line}</small><i aria-hidden>→</i></Link>
          </motion.li>
        ))}
      </ul>
    </section>
  );
}

export default function Home({ screen, focus, setFocus }: { screen: number; focus: string | null; setFocus: (id: string) => void }) {
  return (
    <>
      <Hero />
      <Marquee />
      <Stage screen={screen} focus={focus} setFocus={setFocus} />
      <Facts />
      <Glass />
      <Explore />
      <Final />
    </>
  );
}
