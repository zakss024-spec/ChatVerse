import { useState } from "react";
import { AnimatePresence, motion } from "motion/react";
import { Dock, useDockSections } from "../dock";
import { PageHero, Sec } from "./common";

const SAMPLE = [
  { t: "Tadi pagi", h: 3 }, { t: "Kemarin siang", h: 20 }, { t: "3 hari lalu", h: 72 },
  { t: "6 hari lalu", h: 144 }, { t: "3 minggu lalu", h: 504 }, { t: "4 bulan lalu", h: 2880 },
];
const MODES = [{ k: "Mati", h: Infinity }, { k: "24 jam", h: 24 }, { k: "7 hari", h: 168 }, { k: "90 hari", h: 2160 }];

function Vanish() {
  const [m, setM] = useState(1);
  const lim = MODES[m].h;
  const gone = SAMPLE.filter((s) => s.h > lim).length;
  return (
    <div className="tool">
      <div className="seg" role="radiogroup" aria-label="Batas waktu">
        {MODES.map((x, i) => <button key={x.k} role="radio" aria-checked={i === m} className={i === m ? "on" : ""} onClick={() => setM(i)}>{x.k}</button>)}
      </div>
      <ul className="vlist">
        {SAMPLE.map((s) => {
          const dead = s.h > lim;
          return (
            <motion.li key={s.t} animate={{ opacity: dead ? 0.22 : 1, x: dead ? 10 : 0 }} transition={{ duration: 0.35 }} className={dead ? "dead" : ""}>
              <span className="bub">Contoh pesan</span><span className="mono">{s.t}</span><span className="mono st">{dead ? "dihapus" : "tersimpan"}</span>
            </motion.li>
          );
        })}
      </ul>
      <p className="side-note">{lim === Infinity ? "Bawaan aplikasi: tidak ada pesan yang dihapus otomatis." : `Dengan batas ${MODES[m].k}, ${gone} dari ${SAMPLE.length} pesan contoh ini hilang. Penghapusan terjadi di server, jadi pesannya hilang untuk kedua pihak dan tidak bisa dipulihkan. Hanya chat pribadi, dan hanya pesan setelah fitur dinyalakan.`}</p>
    </div>
  );
}

function Lock() {
  const [s, setS] = useState(8);
  const locked = s > 20;
  return (
    <div className="tool">
      <label className="range">Lama kamu berada di luar ChatVerse: <b>{s} detik</b>
        <input type="range" min={0} max={60} value={s} onChange={(e) => setS(+e.target.value)} />
      </label>
      <AnimatePresence mode="wait">
        <motion.p key={String(locked)} className={`verdict ${locked ? "lock" : "open"}`} initial={{ opacity: 0, y: 8 }} animate={{ opacity: 1, y: 0 }} exit={{ opacity: 0 }} transition={{ duration: 0.18 }}>
          {locked ? "Terkunci. Aplikasi meminta sidik jari atau PIN perangkat." : "Langsung terbuka. Masih dalam masa tenggang."}
        </motion.p>
      </AnimatePresence>
      <p className="side-note">Batasnya sekitar 20 detik, jadi angka di atas hanya perkiraan. Kunci aplikasi harus dinyalakan dulu di Pengaturan dan butuh Android 10 ke atas.</p>
    </div>
  );
}

export default function Keamanan() {
  useDockSections();
  return (
    <div className="page">
      <PageHero k="keamanan" title="Keamanan dan privasi" lead="Apa yang diminta ChatVerse dari kamu, apa yang bisa kamu kunci, dan apa yang tidak kami klaim." />
      <div className="split">
        <div className="split-main">
          <Sec id="akun" toc="Akun" n="01" title="Akun tanpa nomor HP" screen={3} hs="id">
            <p>Mendaftar hanya butuh username (3 sampai 30 karakter: huruf, angka, titik, garis bawah) dan password (8 sampai 128 karakter). Tidak ada SMS dan tidak ada nomor yang dibagikan ke orang yang baru kamu kenal.</p>
            <p>Teman menemukanmu lewat ID akun yang tampil di profil. ID itu bisa disalin dari layar profil.</p>
          </Sec>
          <Sec id="kunci" toc="Kunci aplikasi" n="02" title="Kunci aplikasi" screen={4} hs="sidik">
            <p>Dinyalakan di Pengaturan. Setelah itu ChatVerse meminta sidik jari atau PIN perangkat tiap kali dibuka lagi. Geser angkanya untuk lihat kapan aplikasi terkunci:</p>
            <Lock />
          </Sec>
          <Sec id="hilang" toc="Pesan hilang" n="03" title="Pesan hilang sendiri" screen={1} hs="timer">
            <p>Ikon jam di header chat pribadi mengatur batas 24 jam, 7 hari, atau 90 hari. Pilih batas di bawah untuk melihat pesan contoh mana yang kena.</p>
            <Vanish />
          </Sec>
          <Sec id="batas" toc="Yang perlu diketahui" n="04" title="Yang perlu diketahui">
            <ul className="plain">
              <li>Situs ini tidak mengklaim enkripsi ujung ke ujung. Pesan disimpan di server agar tersinkron dan agar penghapusan otomatis bisa berjalan.</li>
              <li>Pesan hilang sendiri mati secara bawaan, hanya untuk chat pribadi, dan tidak berlaku untuk pesan sebelum kamu menyalakannya.</li>
              <li>Penerima masih bisa memotret layar atau menyalin pesan sebelum pesan terhapus.</li>
              <li>Kunci aplikasi melindungi aplikasi yang terbuka di HP-mu. Ia tidak melindungi akun dari password yang bocor.</li>
            </ul>
          </Sec>
          <Sec id="kebiasaan" toc="Kebiasaan aman" n="05" title="Kebiasaan yang membantu">
            <ul className="plain">
              <li>Pakai password yang hanya dipakai di ChatVerse.</li>
              <li>Unduh APK hanya dari situs ini. Android akan menanyakan izin pemasangan dari sumber luar, dan itu wajar untuk APK.</li>
              <li>Bagikan ID akunmu hanya ke orang yang memang ingin kamu ajak chat.</li>
            </ul>
          </Sec>
        </div>
        <Dock />
      </div>
    </div>
  );
}
