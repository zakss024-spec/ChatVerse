import { store } from "./store";

type State = "pending" | "playing" | "muted";
type Listener = (s: State) => void;

class Engine {
  private el = new Audio("/song.mp3");
  private ctx?: AudioContext;
  private analyser?: AnalyserNode;
  private data = new Uint8Array(64);
  private listeners = new Set<Listener>();
  private armed = false;
  state: State = "pending";
  private target = 0.85;

  constructor() {
    this.el.loop = true;
    this.el.preload = "auto";
    this.el.volume = 0;
  }

  subscribe(fn: Listener) { this.listeners.add(fn); fn(this.state); return () => { this.listeners.delete(fn); }; }
  private set(s: State) { this.state = s; this.listeners.forEach((l) => l(s)); }

  /** Coba putar sendiri. Browser menolak sebelum ada interaksi, jadi kalau gagal kita tunggu sentuhan pertama. */
  async autoplay() {
    try { await this.start(); }
    catch { this.arm(); }
  }

  private arm() {
    if (this.armed) return;
    this.armed = true;
    const go = () => {
      ["pointerdown", "keydown", "touchend", "click"].forEach((e) => window.removeEventListener(e, go, true));
      this.start().catch(() => { this.armed = false; this.arm(); });
    };
    ["pointerdown", "keydown", "touchend", "click"].forEach((e) => window.addEventListener(e, go, { capture: true, passive: true }));
  }

  private async start() {
    if (!this.ctx) {
      const AC = window.AudioContext || (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext;
      this.ctx = new AC();
      const src = this.ctx.createMediaElementSource(this.el);
      this.analyser = this.ctx.createAnalyser();
      this.analyser.fftSize = 128;
      this.analyser.smoothingTimeConstant = 0.82;
      src.connect(this.analyser);
      this.analyser.connect(this.ctx.destination);
    }
    if (this.ctx.state === "suspended") await this.ctx.resume();
    await this.el.play();
    if (this.ctx.state !== "running") throw new Error("audio context suspended");
    this.fade(this.target);
    this.set("playing");
  }

  private fade(to: number) {
    const from = this.el.volume;
    const t0 = performance.now();
    const step = () => {
      const k = Math.min(1, (performance.now() - t0) / 1800);
      this.el.volume = Math.max(0, Math.min(1, from + (to - from) * k));
      if (k < 1) requestAnimationFrame(step);
    };
    step();
  }

  toggle() {
    if (this.state === "pending") { this.start().catch(() => {}); return; }
    if (this.state === "playing") { this.fade(0); setTimeout(() => this.el.pause(), 400); this.set("muted"); }
    else { this.el.play().catch(() => {}); this.fade(this.target); this.set("playing"); }
  }

  /** Dipanggil tiap frame: isi store.level dengan energi bass. */
  tick() {
    if (!this.analyser || this.state !== "playing") { store.level += (0 - store.level) * 0.08; return; }
    this.analyser.getByteFrequencyData(this.data);
    let sum = 0;
    for (let i = 1; i < 7; i++) sum += this.data[i];
    const v = Math.min(1, Math.pow(sum / (6 * 255), 1.6) * 1.9);
    store.level += (v - store.level) * 0.35;
  }
}

export const audio = new Engine();
