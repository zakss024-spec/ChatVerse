import { useEffect, useMemo, useRef } from "react";
import { Canvas, useFrame, useThree } from "@react-three/fiber";
import { ContactShadows, Environment, Lightformer, RoundedBox } from "@react-three/drei";
import * as THREE from "three";
import { store } from "../store";
import { audio } from "../audio";
import { HOTSPOTS } from "../content";
import { hotspotEls } from "../hotspots";
import { drawScreen, SH, SW } from "./screens";



const PW = 1.0, PH = PW * (SH / SW); // layar
const BODY_W = PW + 0.1, BODY_H = PH + 0.1;

function roundedShape(w: number, h: number, r: number) {
  const s = new THREE.Shape();
  const x = -w / 2, y = -h / 2;
  s.moveTo(x + r, y);
  s.lineTo(x + w - r, y); s.quadraticCurveTo(x + w, y, x + w, y + r);
  s.lineTo(x + w, y + h - r); s.quadraticCurveTo(x + w, y + h, x + w - r, y + h);
  s.lineTo(x + r, y + h); s.quadraticCurveTo(x, y + h, x, y + h - r);
  s.lineTo(x, y + r); s.quadraticCurveTo(x, y, x + r, y);
  return s;
}

function useScreenTexture() {
  return useMemo(() => {
    const mk = () => { const c = document.createElement("canvas"); c.width = SW; c.height = SH; return c; };
    const sources = [0, 1, 2, 3, 4].map(() => mk());
    const view = mk();
    const vctx = view.getContext("2d")!;
    const tex = new THREE.CanvasTexture(view);
    tex.colorSpace = THREE.SRGBColorSpace;
    tex.anisotropy = 8;
    const paintAll = () => sources.forEach((c, i) => drawScreen(i, c.getContext("2d")!));
    paintAll();
    document.fonts?.ready.then(() => { paintAll(); vctx.drawImage(sources[shown.cur], 0, 0); tex.needsUpdate = true; });
    const shown = { cur: 0, from: 0, t: 1 };
    vctx.drawImage(sources[0], 0, 0);
    tex.needsUpdate = true;
    return {
      tex,
      update(target: number, dt: number) {
        if (target !== shown.cur) { shown.from = shown.cur; shown.cur = target; shown.t = 0; }
        if (shown.t < 1) {
          shown.t = Math.min(1, shown.t + dt / 0.35);
          vctx.globalAlpha = 1; vctx.drawImage(sources[shown.from], 0, 0);
          vctx.globalAlpha = shown.t; vctx.drawImage(sources[shown.cur], 0, 0);
          vctx.globalAlpha = 1;
          tex.needsUpdate = true;
        }
      },
    };
  }, []);
}

const ease = (t: number) => t * t * (3 - 2 * t);
const clamp01 = (v: number) => Math.max(0, Math.min(1, v));

function Phone() {
  const root = useRef<THREE.Group>(null!);
  const inner = useRef<THREE.Group>(null!);
  const lightL = useRef<THREE.SpotLight>(null!);
  const lightR = useRef<THREE.SpotLight>(null!);
  const glow = useRef<THREE.PointLight>(null!);
  const { camera, size, gl } = useThree();
  const screen = useScreenTexture();
  const screenGeo = useMemo(() => {
    const g = new THREE.ShapeGeometry(roundedShape(PW, PH, 0.085), 24);
    const p = g.attributes.position, uv = g.attributes.uv;
    for (let i = 0; i < p.count; i++) uv.setXY(i, p.getX(i) / PW + 0.5, p.getY(i) / PH + 0.5);
    return g;
  }, []);
  const idle = useRef({ t: 0, lastDrag: 0, y: 0, x: 0, scale: 0, px: 0, py: 0 });
  const tmp = useMemo(() => new THREE.Vector3(), []);
  const nrm = useMemo(() => new THREE.Vector3(), []);

  useFrame((_, dtRaw) => {
    const dt = Math.min(dtRaw, 0.05);
    const s = idle.current;
    s.t += dt;
    audio.tick();
    const lvl = store.level;

    // fase: hero / stage / off
    const mobile = size.width < 820;
    store.mobile = mobile;
    let targetScale = store.mode === "off" ? 0 : 1;
    const posed = store.mode === "stage" || store.mode === "dock";
    const baseY = posed ? [-0.35, 0.3, -0.2, 0.25, -0.3][store.screen] : -0.5;
    let tx = store.mode === "stage" ? (mobile ? 0 : 1.05) : mobile ? 0 : 1.3;
    let ty = mobile ? (store.mode === "stage" ? 0.72 : 0.85) : 0;
    let sc = (mobile ? (store.mode === "stage" ? 0.66 : 0.64) : (store.mode === "stage" ? 1.12 : 1.22)) * targetScale;
    if (store.mode === "dock") {
      const slot = document.querySelector(".dock-slot");
      if (slot) {
        const r = slot.getBoundingClientRect(), cr = gl.domElement.getBoundingClientRect();
        const upp = (2 * Math.tan((16 * Math.PI) / 180) * 6.2) / size.height;
        tx = (r.left + r.width / 2 - cr.left - size.width / 2) * upp;
        ty = -(r.top + r.height / 2 - cr.top - size.height / 2) * upp;
        sc = Math.min(1.3, (r.height * 0.9 * upp) / BODY_H, (r.width * 0.95 * upp) / BODY_W);
      } else sc = 0;
    }
    s.px += (tx - s.px) * Math.min(1, dt * 4);
    s.py += (ty - s.py) * Math.min(1, dt * 4);
    s.scale += (sc - s.scale) * Math.min(1, dt * 5);

    // geseran + inersia, lalu kembali pelan ke sudut dasar
    if (store.dragging) s.lastDrag = s.t;
    else {
      store.dragY += store.velY * dt * 60; store.dragX += store.velX * dt * 60;
      store.velY *= 0.94; store.velX *= 0.94;
      if (s.t - s.lastDrag > 3) { store.dragY *= 1 - Math.min(1, dt * 1.6); store.dragX *= 1 - Math.min(1, dt * 1.6); }
    }
    const sway = store.reduced ? 0 : Math.sin(s.t * 0.7) * 0.07;
    const targetY = baseY + store.dragY + sway;
    const targetX = Math.max(-0.7, Math.min(0.7, store.dragX)) + (store.reduced ? 0 : Math.sin(s.t * 0.5) * 0.03);
    s.y += (targetY - s.y) * Math.min(1, dt * 7);
    s.x += (targetX - s.x) * Math.min(1, dt * 7);

    const g = root.current;
    g.visible = s.scale > 0.01;
    g.position.set(s.px, s.py + Math.sin(s.t * 0.9) * (store.reduced ? 0 : 0.035), 0);
    const kick = 1 + lvl * 0.025;
    g.scale.setScalar(Math.max(0.0001, s.scale * kick));
    inner.current.rotation.set(s.x, s.y, 0);

    screen.update(store.screen, dt);

    const li = 70 + lvl * 260;
    lightL.current.intensity = li; lightR.current.intensity = li;
    glow.current.intensity = 1.2 + lvl * 5;

    // hotspot di layar HP
    const w = size.width, h = size.height;
    inner.current.updateWorldMatrix(true, false);
    const camDir = camera.getWorldDirection(new THREE.Vector3());
    for (const hs of HOTSPOTS) {
      const el = hotspotEls.get(hs.id);
      if (!el) continue;
      const active = posed && hs.screen === store.screen && g.visible;
      if (!active) { el.style.opacity = "0"; el.style.pointerEvents = "none"; continue; }
      tmp.set((hs.at[0] - 0.5) * PW, (0.5 - hs.at[1]) * PH, 0.075);
      inner.current.localToWorld(tmp);
      nrm.set(0, 0, 1).transformDirection(inner.current.matrixWorld);
      const facing = -nrm.dot(camDir);
      tmp.project(camera);
      const px = (tmp.x * 0.5 + 0.5) * w, py = (-tmp.y * 0.5 + 0.5) * h;
      el.style.transform = `translate3d(${px}px, ${py}px, 0) translate(-50%, -50%)`;
      const o = clamp01((facing - 0.25) / 0.35);
      el.style.opacity = String(o);
      el.style.pointerEvents = o > 0.5 ? "auto" : "none";
    }
  });

  useEffect(() => () => screen.tex.dispose(), [screen]);

  return (
    <group ref={root}>
      <group ref={inner}>
        <RoundedBox args={[BODY_W, BODY_H, 0.13]} radius={0.13} smoothness={6} castShadow>
          <meshPhysicalMaterial color="#12161d" metalness={0.92} roughness={0.28} clearcoat={0.6} clearcoatRoughness={0.25} envMapIntensity={1.4} />
        </RoundedBox>
        <mesh geometry={screenGeo} position={[0, 0, 0.0655]}>
          <meshBasicMaterial map={screen.tex} toneMapped={false} />
        </mesh>
        <mesh geometry={screenGeo} position={[0, 0, 0.0665]}>
          <meshPhysicalMaterial transparent opacity={0.07} roughness={0.04} metalness={0} clearcoat={1} color="#cfe9ff" depthWrite={false} envMapIntensity={2} />
        </mesh>
        {/* kamera depan */}
        <mesh position={[0, PH / 2 - 0.075, 0.068]}>
          <circleGeometry args={[0.022, 24]} /><meshBasicMaterial color="#05070b" />
        </mesh>
        {/* tombol samping */}
        <mesh position={[BODY_W / 2 + 0.008, 0.3, 0]}><boxGeometry args={[0.02, 0.28, 0.05]} /><meshStandardMaterial color="#1c222c" metalness={0.9} roughness={0.35} /></mesh>
        <mesh position={[-BODY_W / 2 - 0.008, 0.45, 0]}><boxGeometry args={[0.02, 0.14, 0.05]} /><meshStandardMaterial color="#1c222c" metalness={0.9} roughness={0.35} /></mesh>
        <mesh position={[-BODY_W / 2 - 0.008, 0.22, 0]}><boxGeometry args={[0.02, 0.14, 0.05]} /><meshStandardMaterial color="#1c222c" metalness={0.9} roughness={0.35} /></mesh>
      </group>
      {/* dua lampu depan dari belakang, seperti di videonya */}
      <spotLight ref={lightL} position={[-2.2, 0.2, -3]} angle={0.5} penumbra={1} distance={14} color="#e6f3ff" target-position={[0, 0, 0]} />
      <spotLight ref={lightR} position={[2.2, 0.2, -3]} angle={0.5} penumbra={1} distance={14} color="#e6f3ff" target-position={[0, 0, 0]} />
      <pointLight ref={glow} position={[0, 0, 1.8]} color="#22e5f0" distance={6} />
    </group>
  );
}

function Dust() {
  const ref = useRef<THREE.Points>(null!);
  const geo = useMemo(() => {
    const n = 220, p = new Float32Array(n * 3);
    for (let i = 0; i < n; i++) { p[i * 3] = (Math.random() - 0.5) * 9; p[i * 3 + 1] = (Math.random() - 0.5) * 5; p[i * 3 + 2] = (Math.random() - 0.5) * 6 - 0.5; }
    const g = new THREE.BufferGeometry(); g.setAttribute("position", new THREE.BufferAttribute(p, 3)); return g;
  }, []);
  useFrame((_, dt) => {
    if (store.reduced) return;
    ref.current.rotation.y += dt * 0.015;
    ref.current.position.y = Math.sin(performance.now() / 4000) * 0.1;
    (ref.current.material as THREE.PointsMaterial).opacity = 0.25 + store.level * 0.5;
  });
  return <points ref={ref} geometry={geo}><pointsMaterial size={0.018} color="#dff0ff" transparent opacity={0.3} depthWrite={false} sizeAttenuation /></points>;
}

export default function Scene() {
  return (
    <Canvas
      className="webgl"
      dpr={[1, 1.75]}
      camera={{ position: [0, 0, 6.2], fov: 32 }}
      gl={{ antialias: true, alpha: true, powerPreference: "high-performance" }}
      style={{ position: "fixed", top: 0, bottom: 0, right: 0, left: "var(--sbw)", width: "auto", height: "auto", pointerEvents: "none", zIndex: 1 }}
    >
      <ambientLight intensity={0.25} />
      <Environment resolution={256} frames={1}>
        <Lightformer form="rect" intensity={2.2} position={[-3, 2, 3]} scale={[4, 1.2, 1]} color="#cfe6ff" />
        <Lightformer form="rect" intensity={1.4} position={[3.5, -1, 2]} scale={[3, 0.8, 1]} color="#22e5f0" />
        <Lightformer form="ring" intensity={1.2} position={[0, 3, -3]} scale={3} color="#ffffff" />
      </Environment>
      <Phone />
      <Dust />
      <ContactShadows position={[0, -1.35, 0]} opacity={0.45} scale={7} blur={2.8} far={2.4} color="#000" />
    </Canvas>
  );
}
