import { useEffect, useState, type AnchorHTMLAttributes } from "react";

const subs = new Set<() => void>();
const read = () => ({ path: location.pathname.replace(/\/+$/, "") || "/", search: location.search, hash: location.hash });

export function navigate(to: string) {
  history.pushState(null, "", to);
  subs.forEach((f) => f());
}
export function useLocation() {
  const [loc, set] = useState(read);
  useEffect(() => {
    const f = () => set(read());
    window.addEventListener("popstate", f); subs.add(f);
    return () => { window.removeEventListener("popstate", f); subs.delete(f); };
  }, []);
  return loc;
}
export function Link({ to, onClick, ...p }: { to: string } & AnchorHTMLAttributes<HTMLAnchorElement>) {
  return (
    <a href={to} {...p} onClick={(e) => {
      onClick?.(e);
      if (e.defaultPrevented || e.metaKey || e.ctrlKey || e.shiftKey || e.button !== 0) return;
      e.preventDefault(); navigate(to);
    }} />
  );
}
