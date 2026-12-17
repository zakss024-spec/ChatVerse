import Lenis from "lenis";
import gsap from "gsap";
import { ScrollTrigger } from "gsap/ScrollTrigger";
import { store } from "./store";

gsap.registerPlugin(ScrollTrigger);

export let lenis: Lenis | null = null;

export function initSmooth() {
  store.reduced = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
  if (store.reduced) return;
  lenis = new Lenis({ lerp: 0.09, wheelMultiplier: 0.95, smoothWheel: true });
  lenis.on("scroll", ScrollTrigger.update);
  gsap.ticker.add((t) => lenis!.raf(t * 1000));
  gsap.ticker.lagSmoothing(0);
}

export function scrollToY(y: number) {
  if (lenis) lenis.scrollTo(y, { duration: 1.1 });
  else window.scrollTo({ top: y, behavior: "smooth" });
}
export function scrollToEl(sel: string) {
  const el = document.querySelector(sel) as HTMLElement | null;
  if (!el) return;
  if (lenis) lenis.scrollTo(el, { offset: -10, duration: 1.2 });
  else el.scrollIntoView({ behavior: "smooth" });
}
export { gsap, ScrollTrigger };
