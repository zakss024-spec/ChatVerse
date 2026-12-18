import { MILESTONES } from "../content";
import { PageHero, Sec } from "./common";

const STACK: [string, string][] = [
  ["React 19", "Susunan halaman dan perpindahan antar halaman"],
  ["three.js, React Three Fiber, drei", "HP 3D. Layarnya digambar lewat Canvas 2D lalu dipasang sebagai tekstur"],
  ["GSAP dan ScrollTrigger", "Judul yang muncul per huruf, angka yang menghitung, glitch pada wordmark"],
  ["Motion", "Panel yang membuka-tutup, lensa yang bisa digeser, perpindahan halaman"],
  ["Lenis", "Scroll yang halus, disambungkan ke GSAP"],
  ["Web Audio", "Mengukur bass lagu untuk menggerakkan sorot lampu, debu, dan batang equalizer"],
];

export default function Tentang() {
  return (
    <div className="page">
      <PageHero k="tentang" title="Tentang ChatVerse" lead="ChatVerse adalah aplikasi chat Android yang dibuat satu orang. Daftarnya pakai username dan password, bukan nomor HP." />
      <Sec id="isi" toc="Aplikasinya" n="01" title="Aplikasinya">
        <p>Tampilannya mengikuti aplikasi chat yang sudah familiar, dengan tombol dan bar bergaya kaca. Fiturnya bertambah tiap versi: stiker, voice note, panggilan video dengan efek latar, siaran langsung, status dengan musik, kunci aplikasi, dan pesan yang hilang sendiri.</p>
        <ul className="miles">{MILESTONES.map((m) => <li key={m.v}><b className="mono">v{m.v}</b><span>{m.t}</span></li>)}</ul>
      </Sec>
      <Sec id="situs" toc="Situs ini" n="02" title="Situs ini dibuat dengan">
        <ul className="stack">{STACK.map(([a, b]) => <li key={a}><b>{a}</b><span>{b}</span></li>)}</ul>
        <p className="side-note">Warnanya diambil dari video yang jadi musik latar dan dari tema Neon Night di aplikasi: hitam malam, sorot putih kebiruan, dan satu aksen cyan.</p>
      </Sec>
      <Sec id="kredit" toc="Kredit" n="03" title="Kredit dan hak cipta">
        <ul className="plain">
          <li>Font: Space Grotesk, Inter, dan JetBrains Mono, semuanya berlisensi terbuka.</li>
          <li>Lagu latar bukan karya ChatVerse. Hak ciptanya milik pemegang aslinya, dan musiknya bisa dimatikan lewat tombol Suara di menu.</li>
          <li>Situs ini tidak menyertakan lirik lagu.</li>
        </ul>
      </Sec>
    </div>
  );
}
