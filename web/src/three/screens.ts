export const SW = 600;
export const SH = 1240;

const BG = "#0A0C12", SURF = "#121620", HIGH = "#1A2030", TEXT = "#EAF0FA", MUTED = "#8A94AD", CYAN = "#22E5F0", MINT = "#35F0B0";
const F = (w: number, s: number, fam = "Inter") => `${w} ${s}px ${fam}, system-ui, sans-serif`;
const D = "Space Grotesk";

type C = CanvasRenderingContext2D;

function rr(c: C, x: number, y: number, w: number, h: number, r: number) {
  c.beginPath();
  c.roundRect(x, y, w, h, r);
}
function fillRR(c: C, x: number, y: number, w: number, h: number, r: number, fill: string) {
  rr(c, x, y, w, h, r); c.fillStyle = fill; c.fill();
}
function txt(c: C, s: string, x: number, y: number, font: string, color: string, align: CanvasTextAlign = "left") {
  c.font = font; c.fillStyle = color; c.textAlign = align; c.textBaseline = "alphabetic"; c.fillText(s, x, y);
}
function circle(c: C, x: number, y: number, r: number, fill: string) {
  c.beginPath(); c.arc(x, y, r, 0, Math.PI * 2); c.fillStyle = fill; c.fill();
}
function statusBar(c: C) {
  txt(c, "9:41", 44, 62, F(600, 26), TEXT);
  txt(c, "5G", 480, 62, F(500, 20), TEXT);
  fillRR(c, 512, 44, 44, 20, 6, TEXT);
}
function glassBar(c: C, active = 3) {
  const x = 36, w = SW - 72, h = 128, y = SH - h - 34;
  rr(c, x, y, w, h, 64); c.fillStyle = "rgba(34,34,38,0.86)"; c.fill();
  c.strokeStyle = "rgba(255,255,255,0.22)"; c.lineWidth = 2; c.stroke();
  const names = ["Pembaruan", "Panggilan", "Komunitas", "Chat", "Pengaturan"];
  const tw = (w - 24) / 5;
  names.forEach((n, i) => {
    const cx = x + 12 + tw * i + tw / 2;
    if (i === active) { fillRR(c, cx - tw / 2 + 4, y + 12, tw - 8, h - 24, 50, "rgba(255,255,255,0.15)"); }
    const col = i === active ? CYAN : "#C9D0E0";
    c.strokeStyle = col; c.lineWidth = 4; c.beginPath(); c.arc(cx, y + 54, 15, 0, Math.PI * 2); c.stroke();
    txt(c, n, cx, y + 104, F(500, 18), col, "center");
  });
}
function avatar(c: C, x: number, y: number, r: number, color: string, ch: string) {
  circle(c, x, y, r, color); txt(c, ch, x, y + r * 0.34, F(600, r * 0.95, D), "#fff", "center");
}

const ROWS: [string, string, string, number, string][] = [
  ["Rani Putri", "Sampai rumah ya, kabari kalau sudah", "09:12", 2, "#E85D9C"],
  ["Dimas", "Foto", "08:47", 0, "#4D8BFF"],
  ["Keluarga Besar", "Ibu: jangan lupa Minggu kumpul", "Kemarin", 5, "#FFB020"],
  ["Bang Zaki", "Oke siap, nanti aku kirim filenya", "Kemarin", 0, "#8E6BFF"],
  ["Nadia", "Terima kasih banyak", "Sen", 0, "#1FBF8F"],
  ["Tim Kampus", "Rapat dipindah jam 3", "Sen", 12, "#FF6B5A"],
  ["Kak Ayu", "Nanti malam jadi?", "Min", 0, "#3AB7D9"],
];

function daftar(c: C) {
  statusBar(c);
  txt(c, "Chat", 40, 150, F(700, 64, D), TEXT);
  [[460, "cam"], [528, "pen"]].forEach(([x]) => { circle(c, x as number, 122, 30, "rgba(255,255,255,0.10)"); });
  fillRR(c, 32, 186, SW - 64, 64, 20, HIGH);
  txt(c, "Cari nama atau pesan", 100, 228, F(400, 26), MUTED);
  const chips = ["Semua", "Belum dibaca", "Cari pesan", "Grup"];
  let x = 32;
  chips.forEach((t, i) => {
    c.font = F(600, 22);
    const w = c.measureText(t).width + 44;
    if (i === 0) { fillRR(c, x, 270, w, 52, 26, "rgba(34,229,240,0.18)"); rr(c, x, 270, w, 52, 26); c.strokeStyle = "rgba(34,229,240,0.7)"; c.lineWidth = 2; c.stroke(); }
    else fillRR(c, x, 270, w, 52, 26, HIGH);
    txt(c, t, x + 22, 305, F(600, 22), i === 0 ? CYAN : MUTED);
    x += w + 14;
  });
  ROWS.forEach(([n, p, t, u, col], i) => {
    const y = 360 + i * 120;
    avatar(c, 74, y + 48, 38, col, n[0]);
    txt(c, n, 134, y + 40, F(600, 29), TEXT);
    txt(c, p, 134, y + 78, F(400, 24), MUTED);
    txt(c, t, SW - 36, y + 38, F(500, 21), u ? CYAN : MUTED, "right");
    if (u) { fillRR(c, SW - 36 - 44, y + 52, 44, 36, 18, CYAN); txt(c, String(u), SW - 36 - 22, y + 79, F(700, 21), "#04130D", "center"); }
  });
  glassBar(c, 3);
}

function bubble(c: C, text: string, mine: boolean, y: number, time: string, last: boolean) {
  c.font = F(400, 27);
  const w = Math.min(420, c.measureText(text).width + 52);
  const h = 78;
  const x = mine ? SW - 36 - w : 36;
  rr(c, x, y, w, h, 28);
  c.fillStyle = mine ? "#1B7F8A" : HIGH; c.fill();
  if (last) {
    c.beginPath();
    if (mine) { c.moveTo(x + w - 14, y + h - 22); c.lineTo(x + w + 12, y + h); c.lineTo(x + w - 30, y + h - 4); }
    else { c.moveTo(x + 14, y + h - 22); c.lineTo(x - 12, y + h); c.lineTo(x + 30, y + h - 4); }
    c.fillStyle = mine ? "#1B7F8A" : HIGH; c.fill();
  }
  txt(c, text, x + 26, y + 44, F(400, 27), TEXT);
  txt(c, time, x + w - 24 - (mine ? 36 : 0), y + h - 10, F(400, 16), "rgba(234,240,250,0.6)", "right");
  if (mine) { txt(c, "✓✓", x + w - 20, y + h - 9, F(700, 17), "#53BDEB", "right"); }
}

function chat(c: C) {
  statusBar(c);
  circle(c, 66, 128, 32, "rgba(255,255,255,0.10)");
  c.strokeStyle = TEXT; c.lineWidth = 5; c.lineCap = "round"; c.beginPath(); c.moveTo(72, 112); c.lineTo(58, 128); c.lineTo(72, 144); c.stroke();
  avatar(c, 140, 128, 34, "#E85D9C", "R");
  txt(c, "Rani Putri", 192, 126, F(600, 30), TEXT);
  txt(c, "online", 192, 158, F(500, 21), MINT);
  fillRR(c, 340, 92, 224, 68, 34, "rgba(255,255,255,0.10)");
  [372, 424, 476, 528].forEach((x, i) => {
    c.strokeStyle = i === 1 ? MINT : TEXT; c.lineWidth = 4; c.beginPath(); c.arc(x, 126, 11, 0, Math.PI * 2); c.stroke();
  });
  fillRR(c, SW / 2 - 60, 214, 120, 38, 19, HIGH); txt(c, "Hari ini", SW / 2, 241, F(500, 20), MUTED, "center");
  bubble(c, "Hai Zak, udah sampai mana?", false, 290, "09:02", true);
  bubble(c, "Baru keluar tol, 15 menit lagi", true, 396, "09:03", false);
  bubble(c, "Sip, bawa yang kemarin?", true, 478, "09:05", true);
  bubble(c, "Sudah. Sampai rumah ya, kabari", false, 590, "09:12", false);
  bubble(c, "kalau sudah", false, 672, "09:12", true);
  rr(c, 32, SH - 140, SW - 64, 88, 44); c.fillStyle = "rgba(34,34,38,0.9)"; c.fill(); c.strokeStyle = "rgba(255,255,255,0.2)"; c.lineWidth = 2; c.stroke();
  circle(c, 82, SH - 96, 30, "rgba(255,255,255,0.1)"); txt(c, "+", 82, SH - 84, F(500, 44), CYAN, "center");
  txt(c, "Pesan", 134, SH - 86, F(400, 28), MUTED);
  circle(c, SW - 80, SH - 96, 30, CYAN); txt(c, "↑", SW - 80, SH - 84, F(700, 38), "#04130D", "center");
}

function status(c: C) {
  const g = c.createLinearGradient(0, 0, SW, SH);
  g.addColorStop(0, "#0E2F45"); g.addColorStop(0.55, "#0B1A2A"); g.addColorStop(1, "#05080F");
  c.fillStyle = g; c.fillRect(0, 0, SW, SH);
  // horizon + headlight glow, a nod to the video
  const r = c.createRadialGradient(SW * 0.3, 520, 10, SW * 0.3, 520, 260);
  r.addColorStop(0, "rgba(240,248,255,0.9)"); r.addColorStop(1, "rgba(240,248,255,0)");
  c.fillStyle = r; c.fillRect(0, 260, SW, 520);
  const r2 = c.createRadialGradient(SW * 0.7, 520, 10, SW * 0.7, 520, 260);
  r2.addColorStop(0, "rgba(240,248,255,0.9)"); r2.addColorStop(1, "rgba(240,248,255,0)");
  c.fillStyle = r2; c.fillRect(0, 260, SW, 520);
  statusBar(c);
  fillRR(c, 32, 92, SW - 64, 6, 3, "rgba(255,255,255,0.3)"); fillRR(c, 32, 92, (SW - 64) * 0.45, 6, 3, "#fff");
  avatar(c, 72, 150, 28, "#4D8BFF", "D"); txt(c, "Dimas", 116, 148, F(600, 26), TEXT); txt(c, "2 jam lalu", 116, 178, F(400, 20), "rgba(255,255,255,0.7)");
  fillRR(c, 60, 940, SW - 120, 96, 48, "rgba(20,22,28,0.72)");
  rr(c, 60, 940, SW - 120, 96, 48); c.strokeStyle = "rgba(255,255,255,0.22)"; c.lineWidth = 2; c.stroke();
  circle(c, 112, 988, 30, CYAN); txt(c, "♪", 112, 1000, F(700, 34), "#04130D", "center");
  txt(c, "Malam", 164, 982, F(600, 26), TEXT); txt(c, "Potongan 15 detik", 164, 1014, F(400, 20), MUTED);
  [0, 1, 2, 3, 4].forEach((i) => fillRR(c, 440 + i * 20, 988 - [14, 28, 20, 34, 16][i] / 2, 8, [14, 28, 20, 34, 16][i], 4, CYAN));
  fillRR(c, 60, 1090, SW - 120, 64, 32, "rgba(255,255,255,0.12)"); txt(c, "Balas status…", 100, 1131, F(400, 24), "rgba(255,255,255,0.75)");
}

function profil(c: C) {
  const g = c.createRadialGradient(SW / 2, 260, 20, SW / 2, 260, 700);
  g.addColorStop(0, "rgba(232,93,156,0.55)"); g.addColorStop(1, "rgba(10,12,18,1)");
  c.fillStyle = BG; c.fillRect(0, 0, SW, SH); c.fillStyle = g; c.fillRect(0, 0, SW, SH);
  statusBar(c);
  circle(c, 66, 128, 32, "rgba(255,255,255,0.12)");
  c.strokeStyle = TEXT; c.lineWidth = 4; c.beginPath(); c.moveTo(54, 116); c.lineTo(78, 140); c.moveTo(78, 116); c.lineTo(54, 140); c.stroke();
  const rg = c.createConicGradient(0, SW / 2, 340);
  rg.addColorStop(0, MINT); rg.addColorStop(0.5, "#E85D9C"); rg.addColorStop(1, MINT);
  c.beginPath(); c.arc(SW / 2, 340, 112, 0, Math.PI * 2); c.fillStyle = rg; c.fill();
  avatar(c, SW / 2, 340, 102, "#E85D9C", "R");
  txt(c, "Rani Putri", SW / 2, 540, F(700, 56, D), TEXT, "center");
  fillRR(c, SW / 2 - 190, 570, 190, 46, 23, "rgba(255,255,255,0.12)"); txt(c, "ID  62014", SW / 2 - 95, 602, F(500, 22), TEXT, "center");
  fillRR(c, SW / 2 + 12, 570, 170, 46, 23, "rgba(255,255,255,0.12)"); txt(c, "● Online", SW / 2 + 97, 602, F(500, 22), MINT, "center");
  ["Pesan", "Salin ID", "Simpan", "Hapus"].forEach((n, i) => {
    const cx = 88 + i * 141;
    circle(c, cx, 706, 46, "rgba(255,255,255,0.13)");
    c.strokeStyle = n === "Hapus" ? "#FF6B7A" : TEXT; c.lineWidth = 4; c.beginPath(); c.arc(cx, 706, 14, 0, Math.PI * 2); c.stroke();
    txt(c, n, cx, 784, F(500, 21), MUTED, "center");
  });
  fillRR(c, 32, 830, SW - 64, 130, 32, "rgba(18,22,32,0.86)");
  txt(c, "TENTANG", 64, 876, F(700, 19), MINT); txt(c, "Lagi di jalan, balas nanti ya", 64, 926, F(400, 27), TEXT);
  fillRR(c, 32, 982, SW - 64, 170, 32, "rgba(18,22,32,0.86)");
  txt(c, "INFO", 64, 1028, F(700, 19), MINT);
  txt(c, "Bergabung", 64, 1076, F(400, 24), MUTED); txt(c, "Mar 2026", SW - 64, 1076, F(500, 24), TEXT, "right");
  txt(c, "Chat bersama", 64, 1122, F(400, 24), MUTED); txt(c, "1.284 pesan", SW - 64, 1122, F(500, 24), TEXT, "right");
}

function kunci(c: C) {
  c.fillStyle = BG; c.fillRect(0, 0, SW, SH);
  const g = c.createRadialGradient(SW / 2, 380, 10, SW / 2, 380, 420);
  g.addColorStop(0, "rgba(34,229,240,0.28)"); g.addColorStop(1, "rgba(34,229,240,0)");
  c.fillStyle = g; c.fillRect(0, 0, SW, SH);
  statusBar(c);
  circle(c, SW / 2, 330, 78, "rgba(255,255,255,0.07)");
  c.strokeStyle = CYAN; c.lineWidth = 8; c.lineCap = "round";
  c.beginPath(); c.arc(SW / 2, 316, 26, Math.PI, 0); c.stroke();
  fillRR(c, SW / 2 - 40, 316, 80, 64, 14, CYAN);
  txt(c, "ChatVerse terkunci", SW / 2, 500, F(700, 44, D), TEXT, "center");
  txt(c, "Pakai sidik jari atau PIN perangkat", SW / 2, 548, F(400, 25), MUTED, "center");
  // fingerprint rings
  for (let i = 0; i < 5; i++) { c.strokeStyle = `rgba(34,229,240,${0.85 - i * 0.14})`; c.lineWidth = 5; c.beginPath(); c.arc(SW / 2, 800, 40 + i * 22, Math.PI * 1.1, Math.PI * 1.95); c.stroke(); }
  fillRR(c, SW / 2 - 160, 1000, 320, 70, 35, "rgba(255,255,255,0.1)"); txt(c, "Buka dengan sidik jari", SW / 2, 1045, F(600, 24), TEXT, "center");
}

const DRAW = [daftar, chat, status, profil, kunci];

export function drawScreen(i: number, c: C) {
  c.save();
  c.clearRect(0, 0, SW, SH);
  c.fillStyle = BG; c.fillRect(0, 0, SW, SH);
  DRAW[i](c);
  c.restore();
}
