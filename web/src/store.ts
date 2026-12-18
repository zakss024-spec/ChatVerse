/** Mutable state shared between DOM sections and the WebGL scene (read every frame, no re-render). */
export const store = {
  screen: 0,           // layar yang tampil di HP
  focus: null as string | null, // id hotspot yang dipilih
  mode: "hero" as "hero" | "stage" | "dock" | "off",
  stageProgress: 0,
  dragY: 0,            // rotasi tambahan dari geseran (rad)
  dragX: 0,
  velY: 0,
  velX: 0,
  dragging: false,
  level: 0,            // energi bass 0..1 dari lagu
  mobile: false,
  reduced: false,
};
export type Store = typeof store;
