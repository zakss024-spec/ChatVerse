// Waktu rilis (WIB, UTC+7). Ubah di sini kalau jamnya berubah.
const RELEASE_AT = new Date("2026-12-16T00:00:00+07:00");
const REPO = "zakss024-spec/ChatVerse";

const $ = (id) => document.getElementById(id);
const pad = (n) => String(n).padStart(2, "0");
let released = false;

function tick() {
  const left = RELEASE_AT - Date.now();
  if (left <= 0) {
    if (!released) {
      released = true;
      $("countdown").classList.add("done");
      $("cd-label").textContent = "ChatVerse sudah rilis";
    }
    return;
  }
  const s = Math.floor(left / 1000);
  $("cd-d").textContent = pad(Math.floor(s / 86400));
  $("cd-h").textContent = pad(Math.floor((s % 86400) / 3600));
  $("cd-m").textContent = pad(Math.floor((s % 3600) / 60));
  $("cd-s").textContent = pad(s % 60);
}
tick();
setInterval(tick, 1000);

const fmt = (iso) =>
  new Date(iso).toLocaleDateString("id-ID", { day: "numeric", month: "long", year: "numeric", timeZone: "Asia/Jakarta" });

async function loadReleases() {
  try {
    const res = await fetch(`https://api.github.com/repos/${REPO}/releases?per_page=6`, {
      headers: { Accept: "application/vnd.github+json" },
    });
    if (!res.ok) throw new Error(res.status);
    const list = (await res.json()).filter((r) => !r.draft);
    if (!list.length) throw new Error("kosong");

    const latest = list[0];
    const apk = (latest.assets || []).find((a) => a.name.endsWith(".apk"));
    if (apk) $("dl").href = apk.browser_download_url;
    $("latest").textContent = `Versi terbaru: ${latest.tag_name} · ${fmt(latest.published_at)}`;

    const ol = $("releases");
    ol.textContent = "";
    for (const r of list) {
      const li = document.createElement("li");
      const b = document.createElement("b");
      b.textContent = r.name || r.tag_name;
      const t = document.createElement("time");
      t.dateTime = r.published_at;
      t.textContent = fmt(r.published_at);
      li.append(b, t);
      const lines = (r.body || "")
        .split("\n")
        .map((l) => l.replace(/^[-*\s]+/, "").trim())
        .filter((l) => l && !l.startsWith("#") && !l.startsWith("**Full Changelog"))
        .slice(0, 5);
      if (lines.length) {
        const ul = document.createElement("ul");
        for (const l of lines) {
          const item = document.createElement("li");
          item.textContent = l;
          item.style.cssText = "background:none;border:0;padding:0;border-radius:0";
          ul.append(item);
        }
        li.append(ul);
      }
      ol.append(li);
    }
  } catch {
    $("latest").textContent = "Versi terbaru ada di halaman rilis GitHub.";
    $("releases").innerHTML = '<li class="muted">Belum bisa memuat riwayat. <a href="https://github.com/' + REPO + '/releases">Buka di GitHub</a>.</li>';
  }
}
loadReleases();
