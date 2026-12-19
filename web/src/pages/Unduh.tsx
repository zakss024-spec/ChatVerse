import { useMemo } from "react";
import { STEPS, APP_VERSION } from "../content";
import { Countdown, DownloadButton } from "../sections/Hero";
import { Link } from "../router";
import { PageHero, Sec } from "./common";

function useDevice() {
  return useMemo(() => {
    const ua = navigator.userAgent;
    const m = ua.match(/Android (\d+)/);
    if (!/Android/i.test(ua)) return { kind: "other" as const };
    const v = m ? +m[1] : 0;
    return { kind: "android" as const, v };
  }, []);
}

export default function Unduh() {
  const d = useDevice();
  const rows = d.kind === "android" && d.v ? [
    ["Chat, status, panggilan", d.v >= 8], ["Kunci aplikasi", d.v >= 10], ["Blur kaca", d.v >= 12], ["Pembiasan penuh", d.v >= 13],
  ] as [string, boolean][] : null;
  return (
    <div className="page">
      <PageHero k="unduh" title="Unduh" lead="ChatVerse dibagikan sebagai APK lewat situs ini. Tombol unduh terbuka sendiri saat hitung mundur selesai." />
      <section className="psec wide center" id="hitung" data-toc="Hitung mundur">
        <p className="mono">Rilis 20 Desember 2026, 09.00 WIB</p>
        <Countdown big />
        <DownloadButton />
        <p className="mono spec">Android 8.0+ · sekitar 76 MB · versi {APP_VERSION}</p>
      </section>
      <Sec id="cek" toc="Cek perangkat" n="01" title="Cek perangkat">
        {d.kind === "other" && <p>Kamu membuka situs ini bukan dari HP Android, jadi tidak ada yang bisa dicek. Buka halaman ini dari HP yang akan dipakai, atau lihat tabel di <Link to="/panduan#syarat" className="link">Panduan</Link>.</p>}
        {d.kind === "android" && !rows && <p>Ini HP Android, tapi browsermu tidak menyebut versinya. Lihat tabel di <Link to="/panduan#syarat" className="link">Panduan</Link>.</p>}
        {rows && (
          <>
            <p>Browsermu melaporkan Android {d.kind === "android" ? d.v : ""}. Angka ini bisa meleset di beberapa browser.</p>
            <ul className="checks">{rows.map(([n, ok]) => <li key={n} className={ok ? "y" : "n"}><span>{n}</span><b className="mono">{ok ? "didukung" : "tidak tersedia"}</b></li>)}</ul>
          </>
        )}
      </Sec>
      <Sec id="langkah" toc="Cara pasang" n="02" title="Cara memasang">
        <ol className="vsteps">{STEPS.map((s) => <li key={s.t}><b>{s.t}</b><span>{s.d}</span></li>)}</ol>
      </Sec>
    </div>
  );
}
