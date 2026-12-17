import { useEffect, useState } from "react";
import { RELEASE_AT, REPO } from "./content";

export function useCountdown() {
  const [left, setLeft] = useState(() => RELEASE_AT.getTime() - Date.now());
  useEffect(() => {
    const id = setInterval(() => setLeft(RELEASE_AT.getTime() - Date.now()), 1000);
    return () => clearInterval(id);
  }, []);
  const s = Math.max(0, Math.floor(left / 1000));
  return {
    done: left <= 0,
    d: Math.floor(s / 86400), h: Math.floor((s % 86400) / 3600), m: Math.floor((s % 3600) / 60), s: s % 60,
  };
}

export type Apk = { state: "idle" | "loading" | "ready" | "error"; url?: string; tag?: string; size?: string };

export function useApk(enabled: boolean): Apk {
  const [apk, setApk] = useState<Apk>({ state: "idle" });
  useEffect(() => {
    if (!enabled) return;
    let dead = false;
    setApk({ state: "loading" });
    fetch(`https://api.github.com/repos/${REPO}/releases/latest`)
      .then((r) => { if (!r.ok) throw new Error(String(r.status)); return r.json(); })
      .then((rel) => {
        const a = (rel.assets || []).find((x: { name: string }) => x.name.endsWith(".apk"));
        if (!a) throw new Error("no apk");
        if (!dead) setApk({ state: "ready", url: a.browser_download_url, tag: rel.tag_name, size: `${Math.round(a.size / 1048576)} MB` });
      })
      .catch(() => { if (!dead) setApk({ state: "error" }); });
    return () => { dead = true; };
  }, [enabled]);
  return apk;
}
