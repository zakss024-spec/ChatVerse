import { STEPS } from "../content";
import { Dock, useDockSections } from "../dock";
import { Link } from "../router";
import { PageHero, Sec } from "./common";

const TASKS: { t: string; d: string; s: number; hs?: string }[] = [
  { t: "Daftar", d: "Di halaman login, isi username dan password lalu daftar. Tidak ada kode SMS.", s: 3, hs: "id" },
  { t: "Balas dengan kutipan", d: "Di chat, geser pesan yang mau dibalas. Tahan pesan untuk aksi cepat lain.", s: 1 },
  { t: "Kirim voice note", d: "Tahan tombol mikrofon sambil bicara. Lepas untuk mengirim, atau buang sebelum terkirim.", s: 1, hs: "ketik" },
  { t: "Jadwalkan pesan", d: "Ketuk plus, pilih Jadwalkan, tentukan waktu. Hanya pesan teks di chat pribadi. Selama masih menunggu, pesannya bisa dibatalkan.", s: 1, hs: "ketik" },
  { t: "Bintangi pesan penting", d: "Tahan pesan lalu pilih bintang. Semua pesan berbintang ada di Pengaturan, Pesan berbintang.", s: 1 },
  { t: "Cari ke semua chat", d: "Di daftar chat, ketuk chip Cari pesan. Pencarian di dalam satu chat ada di ikon kaca pembesar pada header.", s: 0, hs: "cari" },
  { t: "Pasang musik di status", d: "Buat status, pilih lagu bawaan atau file dari HP, lalu geser potongan 15 detik yang kamu mau.", s: 2, hs: "musik" },
  { t: "Nyalakan kunci aplikasi", d: "Pengaturan, Kunci aplikasi. Butuh Android 10 ke atas dan sidik jari atau PIN yang sudah terdaftar di HP.", s: 4, hs: "sidik" },
  { t: "Nyalakan pesan hilang sendiri", d: "Ketuk ikon jam di header chat pribadi dan pilih batas waktunya.", s: 1, hs: "timer" },
  { t: "Ganti tema chat", d: "Satu pilihan tema mengatur warna bubble, aksen, dan wallpaper sekaligus, termasuk mode Terang.", s: 0 },
];
const MATRIX: [string, string[]][] = [
  ["Chat, status, panggilan, siaran", ["ya", "ya", "ya", "ya"]],
  ["Kunci aplikasi", ["tidak", "ya", "ya", "ya"]],
  ["Blur kaca", ["tidak", "tidak", "ya", "ya"]],
  ["Pembiasan kaca penuh", ["tidak", "tidak", "tidak", "ya"]],
];

export default function Panduan() {
  useDockSections();
  return (
    <div className="page">
      <PageHero k="panduan" title="Panduan" lead="Cara memasang ChatVerse, lalu sepuluh hal yang bisa kamu coba pertama kali. Layar HP di samping berganti mengikuti bagian yang sedang kamu baca." />
      <div className="split">
        <div className="split-main">
          <Sec id="syarat" toc="Syarat" n="01" title="Syarat perangkat" screen={0}>
            <p>ChatVerse butuh Android 8.0 ke atas dan sekitar 76 MB ruang. Panggilan, siaran, dan musik status butuh internet. Beberapa fitur bergantung versi Android:</p>
            <div className="tablewrap"><table className="mx">
              <thead><tr><th /><th>8–9</th><th>10–11</th><th>12</th><th>13+</th></tr></thead>
              <tbody>{MATRIX.map(([n, r]) => <tr key={n}><th>{n}</th>{r.map((c, i) => <td key={i} className={c === "ya" ? "y" : "n"}>{c === "ya" ? "ya" : "—"}</td>)}</tr>)}</tbody>
            </table></div>
            <p className="side-note">Di Android 12 ke bawah tombol dan bar memakai permukaan solid. Tampilannya tetap rapi, hanya tanpa efek kaca penuh.</p>
          </Sec>
          <Sec id="pasang" toc="Cara pasang" n="02" title="Cara memasang" screen={0}>
            <ol className="vsteps">{STEPS.map((s) => <li key={s.t}><b>{s.t}</b><span>{s.d}</span></li>)}</ol>
            <p><Link to="/unduh" className="link">Ke halaman unduh</Link></p>
          </Sec>
          <Sec id="coba" toc="Hal pertama" n="03" title="Sepuluh hal untuk dicoba">
            <ol className="tasks">
              {TASKS.map((t, i) => (
                <li key={t.t} data-screen={t.s} data-hs={t.hs}>
                  <span className="mono n">{String(i + 1).padStart(2, "0")}</span>
                  <div><h3>{t.t}</h3><p>{t.d}</p></div>
                </li>
              ))}
            </ol>
          </Sec>
          <Sec id="masalah" toc="Masalah umum" n="04" title="Kalau ada yang tidak jalan">
            <ul className="plain">
              <li><b>Android memblokir pemasangan.</b> Izinkan pemasangan dari sumber ini untuk browser atau pengelola file yang kamu pakai, lalu buka file APK lagi.</li>
              <li><b>Tidak ada efek kaca.</b> Cek tabel di atas. Di Android 12 ke bawah memang tampil solid.</li>
              <li><b>Kunci aplikasi tidak bisa dinyalakan.</b> Pastikan HP-mu Android 10 ke atas dan sudah punya sidik jari atau PIN.</li>
              <li><b>Tombol unduh masih terkunci.</b> Ia terbuka otomatis pada 20 Desember 2026 pukul 09.00 WIB.</li>
            </ul>
            <p><Link to="/bantuan" className="link">Pertanyaan lain di Bantuan</Link></p>
          </Sec>
        </div>
        <Dock />
      </div>
    </div>
  );
}
