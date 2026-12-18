import { useEffect, useRef } from "react";
import { gsap } from "../smooth";
import { useApk, useCountdown } from "../useCountdown";
import DragZone from "./DragZone";
import { scrollToEl } from "../smooth";

const WORD = "ChatVerse".split("");
const pad = (n: number) => String(n).padStart(2, "0");

export function Countdown({ big = false }: { big?: boolean }) {
  const c = useCountdown();
  if (c.done) return <p className="mono done">ChatVerse sudah rilis.</p>;
  const cells: [number, string][] = [[c.d, "hari"], [c.h, "jam"], [c.m, "menit"], [c.s, "detik"]];
  return (
    <div className={`clock ${big ? "big" : ""}`} role="timer" aria-label="Hitung mundur menuju rilis">
      {cells.map(([v, l]) => (
        <div key={l}><span>{pad(v)}</span><small>{l}</small></div>
      ))}
    </div>
  );
}

export function DownloadButton() {
  const c = useCountdown();
  const apk = useApk(c.done);
  if (!c.done) return (
    <div className="get">
      <a className="btn" aria-disabled="true" tabIndex={-1} href="#pasang" onClick={(e) => e.preventDefault()}>Unduh APK</a>
      <p className="note">Tombol unduh terbuka sendiri saat hitung mundur selesai.</p>
    </div>
  );
  return (
    <div className="get">
      {apk.state === "ready"
        ? <a className="btn" href={apk.url}>Unduh APK {apk.tag} <span className="mono">{apk.size}</span></a>
        : <a className="btn" aria-disabled="true" href="#pasang" onClick={(e) => e.preventDefault()}>{apk.state === "error" ? "Tautan belum siap" : "Menyiapkan…"}</a>}
      <p className="note">{apk.state === "error" ? "Muat ulang halaman ini beberapa saat lagi." : "Setelah selesai, buka file-nya dan ikuti langkah di Cara memasang."}</p>
    </div>
  );
}

export default function Hero() {
  const ref = useRef<HTMLElement>(null);
  useEffect(() => {
    const ctx = gsap.context(() => {
      gsap.from(".hero .ch", { yPercent: 115, rotate: 4, opacity: 0, duration: 1.1, ease: "expo.out", stagger: 0.045, delay: 0.15 });
      gsap.from(".hero .rise", { y: 28, opacity: 0, duration: 0.9, ease: "power3.out", stagger: 0.09, delay: 0.7 });
      // glitch jarang pada satu huruf, mirip wordmark di halaman login app
      const letters = gsap.utils.toArray<HTMLElement>(".hero .ch");
      const glitch = () => {
        const el = letters[Math.floor(Math.random() * letters.length)];
        gsap.timeline()
          .to(el, { x: gsap.utils.random(-8, 8), skewX: gsap.utils.random(-18, 18), color: "#22E5F0", duration: 0.05 })
          .to(el, { x: gsap.utils.random(-5, 5), color: "#F2F8FF", duration: 0.05 })
          .to(el, { x: 0, skewX: 0, color: "", duration: 0.08 });
        gsap.delayedCall(gsap.utils.random(3.5, 8), glitch);
      };
      gsap.delayedCall(2.2, glitch);
    }, ref);
    return () => ctx.revert();
  }, []);

  return (
    <header className="hero" ref={ref} id="atas" data-toc="Awal">
      <div className="beams" aria-hidden><i /><i /></div>
      <div className="hero-copy">
        <p className="mono rise">// aplikasi chat untuk android</p>
        <h1 aria-label="ChatVerse">
          {WORD.map((ch, i) => <span className="mask" key={i} aria-hidden><span className="ch">{ch}</span></span>)}
        </h1>
        <p className="lead rise">Aplikasi chat untuk Android. Daftar pakai username dan password, tanpa nomor HP. Ada chat pribadi dan grup, status dengan musik, panggilan video, dan siaran langsung.</p>
        <div className="rise hero-clock">
          <p className="mono">Rilis 20 Desember 2026, 09.00 WIB</p>
          <Countdown />
        </div>
        <div className="rise hero-actions">
          <DownloadButton />
          <button className="link" onClick={() => scrollToEl("#bedah")}>Lihat isi aplikasi ↓</button>
        </div>
      </div>
      <DragZone className="hero-drag" hint="geser HP-nya" />
    </header>
  );
}
