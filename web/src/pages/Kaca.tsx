import { useEffect, useRef, useState } from "react";
import { motion } from "motion/react";
import { PageHero, Sec } from "./common";

const TEXT = "Teks di belakang tombol ikut membesar dan bergeser warna di tepinya.";

export default function Kaca() {
  const area = useRef<HTMLDivElement>(null);
  const lens = useRef<HTMLDivElement>(null);
  const mag = useRef<HTMLParagraphElement>(null);
  const [zoom, setZoom] = useState(1.28);
  const [ca, setCa] = useState(2.5);
  const [blur, setBlur] = useState(1);
  const [size, setSize] = useState(240);

  const sync = () => {
    const a = area.current, l = lens.current, m = mag.current; if (!a || !l || !m) return;
    const ar = a.getBoundingClientRect(), lr = l.getBoundingClientRect();
    const lx = lr.left - ar.left, ly = lr.top - ar.top;
    m.style.width = ar.width + "px"; m.style.left = -lx + "px"; m.style.top = -ly + "px";
    m.style.transformOrigin = `${lx + lr.width / 2}px ${ly + lr.height / 2}px`;
  };
  useEffect(() => { sync(); addEventListener("resize", sync); return () => removeEventListener("resize", sync); });

  return (
    <div className="page">
      <PageHero k="lab kaca" title="Lab kaca" lead="Tiruan efek kaca ChatVerse di browser. Geser lensanya, lalu ubah angka di bawah untuk melihat tiap bagian efeknya." />
      <section className="psec wide" id="lensa" data-toc="Lensa">
        <div className="lens-area" ref={area}>
          <p className="bigtext" aria-hidden>{TEXT}</p>
          <motion.div ref={lens} className="lens" style={{ width: size, backdropFilter: `blur(${blur}px) saturate(1.5) brightness(1.08)`, WebkitBackdropFilter: `blur(${blur}px) saturate(1.5) brightness(1.08)` }}
            drag dragConstraints={area} dragElastic={0.12} dragMomentum onDrag={sync} onUpdate={sync} whileDrag={{ scale: 1.05 }} aria-label="Lensa kaca yang bisa digeser" role="img">
            <p className="bigtext mag" ref={mag} aria-hidden style={{ transform: `scale(${zoom})`, textShadow: `${ca}px 0 rgba(255,60,150,.55), ${-ca}px 0 rgba(34,229,240,.6)` }}>{TEXT}</p>
            <span className="rim" />
          </motion.div>
        </div>
        <div className="controls">
          <label>Pembesaran <b>{zoom.toFixed(2)}×</b><input type="range" min={1} max={1.9} step={0.02} value={zoom} onChange={(e) => setZoom(+e.target.value)} /></label>
          <label>Geser warna di tepi <b>{ca.toFixed(1)} px</b><input type="range" min={0} max={7} step={0.1} value={ca} onChange={(e) => setCa(+e.target.value)} /></label>
          <label>Blur latar <b>{blur} px</b><input type="range" min={0} max={8} step={1} value={blur} onChange={(e) => setBlur(+e.target.value)} /></label>
          <label>Ukuran lensa <b>{size} px</b><input type="range" min={140} max={340} step={10} value={size} onChange={(e) => setSize(+e.target.value)} /></label>
          <button className="link" onClick={() => { setZoom(1.28); setCa(2.5); setBlur(1); setSize(240); }}>Kembalikan ke awal</button>
        </div>
      </section>
      <Sec id="cara" toc="Cara kerja" n="01" title="Tiga bagian efeknya">
        <ol className="parts">
          <li><b>Blur.</b><span>Isi layar di belakang tombol diburamkan. Butuh Android 12 ke atas.</span></li>
          <li><b>Pembiasan.</b><span>Isi di dekat tepi tombol dibelokkan seperti lewat kaca tebal. Butuh Android 13 ke atas.</span></li>
          <li><b>Pergeseran warna.</b><span>Merah dan biru dibelokkan sedikit berbeda di tepi, jadi muncul pinggiran berwarna tipis.</span></li>
        </ol>
        <p className="side-note">Lensa di halaman ini hanya meniru hasilnya dengan memperbesar salinan teks. Di aplikasi, efeknya dihitung GPU dari isi layar yang sebenarnya.</p>
      </Sec>
      <Sec id="dukungan" toc="Dukungan" n="02" title="Di Android lama">
        <p>Android 8 sampai 11 memakai permukaan solid, Android 12 memakai blur, dan Android 13 ke atas mendapat pembiasan penuh. Fungsinya sama di semua versi.</p>
      </Sec>
    </div>
  );
}
