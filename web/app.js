// Waktu rilis (WIB, UTC+7). Ubah di sini kalau jamnya berubah.
const RELEASE_AT = new Date("2026-12-20T09:00:00+07:00");
const REPO = "zakss024-spec/ChatVerse"; // dipakai hanya untuk mengambil file APK terbaru

const $ = (id) => document.getElementById(id);
const pad = (n) => String(n).padStart(2, "0");
let unlocked = false;

async function unlock() {
  unlocked = true;
  $("countdown").classList.add("done");
  $("cd-label").textContent = "ChatVerse sudah rilis";
  const btn = $("dl"), note = $("dl-note");
  note.textContent = "Menyiapkan tautan unduhan…";
  try {
    const res = await fetch(`https://api.github.com/repos/${REPO}/releases/latest`);
    if (!res.ok) throw new Error(res.status);
    const rel = await res.json();
    const apk = (rel.assets || []).find((a) => a.name.endsWith(".apk"));
    if (!apk) throw new Error("tidak ada apk");
    btn.href = apk.browser_download_url;
    btn.removeAttribute("aria-disabled");
    btn.removeAttribute("tabindex");
    btn.textContent = "Unduh APK " + rel.tag_name;
    note.textContent = "Setelah selesai, buka file-nya dan ikuti langkah di bagian Cara memasang.";
  } catch {
    note.textContent = "Tautan unduhan belum siap. Muat ulang halaman ini beberapa saat lagi.";
  }
}

function tick() {
  const left = RELEASE_AT - Date.now();
  if (left <= 0) { if (!unlocked) unlock(); return false; }
  const s = Math.floor(left / 1000);
  $("cd-d").textContent = pad(Math.floor(s / 86400));
  $("cd-h").textContent = pad(Math.floor((s % 86400) / 3600));
  $("cd-m").textContent = pad(Math.floor((s % 3600) / 60));
  $("cd-s").textContent = pad(s % 60);
  return true;
}
if (tick()) {
  const timer = setInterval(() => { if (!tick()) clearInterval(timer); }, 1000);
}
