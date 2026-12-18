import { type ReactNode } from "react";
import { motion } from "motion/react";

export function PageHero({ k, title, lead, children }: { k: string; title: string; lead: string; children?: ReactNode }) {
  const words = title.split(" ");
  return (
    <header className="phead" id="atas" data-toc="Awal">
      <motion.p className="mono" initial={{ opacity: 0 }} animate={{ opacity: 1 }} transition={{ delay: 0.1 }}>// {k}</motion.p>
      <h1 aria-label={title}>
        {words.map((w, i) => (
          <span className="mask" key={i} aria-hidden><motion.span initial={{ y: "115%" }} animate={{ y: 0 }} transition={{ duration: 0.9, delay: 0.08 + i * 0.06, ease: [0.16, 1, 0.3, 1] }}>{w}&nbsp;</motion.span></span>
        ))}
      </h1>
      <motion.p className="lead" initial={{ opacity: 0, y: 16 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: 0.4, duration: 0.6 }}>{lead}</motion.p>
      {children}
    </header>
  );
}

export function Sec({ id, toc, n, title, children, screen, hs }: { id: string; toc: string; n?: string; title: string; children: ReactNode; screen?: number; hs?: string }) {
  return (
    <motion.section className="psec" id={id} data-toc={toc} data-screen={screen} data-hs={hs} initial={{ opacity: 0, y: 28 }} whileInView={{ opacity: 1, y: 0 }} viewport={{ once: true, margin: "-8% 0px" }} transition={{ duration: 0.55, ease: [0.2, 0.7, 0.2, 1] }}>
      {n && <p className="mono">// {n}</p>}
      <h2>{title}</h2>
      {children}
    </motion.section>
  );
}
