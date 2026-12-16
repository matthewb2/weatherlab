"use client";

import { useEffect, useRef, useState } from "react";

type LocationResult = {
  name: string;
  address: string;
  roadAddress: string;
  x: number;
  y: number;
};

const STORAGE_KEY = "weatherlab_location";
const API_BASE =
  process.env.NEXT_PUBLIC_API_BASE_URL?.replace(/\/+$/, "") || "http://localhost:8080";

function readSaved(): LocationResult | null {
  if (typeof window === "undefined") return null;
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY);
    return raw ? (JSON.parse(raw) as LocationResult) : null;
  } catch {
    return null;
  }
}

export default function LocationPicker() {
  const [open, setOpen] = useState(false);
  const [query, setQuery] = useState("");
  const [results, setResults] = useState<LocationResult[]>([]);
  const [selected, setSelected] = useState<LocationResult | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const boxRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    setSelected(readSaved());
  }, []);

  useEffect(() => {
    const onDown = (e: MouseEvent) => {
      if (boxRef.current && !boxRef.current.contains(e.target as Node)) setOpen(false);
    };
    document.addEventListener("mousedown", onDown);
    return () => document.removeEventListener("mousedown", onDown);
  }, []);

  const save = (loc: LocationResult) => {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(loc));
    setSelected(loc);
    setOpen(false);
    setQuery("");
    setResults([]);
    setError(null);
  };

  const search = async () => {
    const q = query.trim();
    if (!q) return;
    setLoading(true);
    setError(null);
    try {
      const res = await fetch(`${API_BASE}/api/location/search?query=${encodeURIComponent(q)}`);
      const data = await res.json();
      if (!res.ok || !data?.ok) throw new Error(data?.message || "위치 검색에 실패했습니다.");
      setResults(data.items || []);
      if ((data.items || []).length === 0) setError("검색 결과가 없습니다.");
    } catch (e) {
      setError(e instanceof Error ? e.message : "위치 검색에 실패했습니다.");
    } finally {
      setLoading(false);
    }
  };

  const useCurrentLocation = () => {
    if (!navigator.geolocation) {
      setError("브라우저가 위치 정보를 지원하지 않습니다.");
      return;
    }
    setLoading(true);
    setError(null);
    navigator.geolocation.getCurrentPosition(
      async (pos) => {
        try {
          const x = pos.coords.longitude;
          const y = pos.coords.latitude;
          const res = await fetch(`${API_BASE}/api/location/reverse?x=${x}&y=${y}`);
          const data = await res.json();
          if (!res.ok || !data?.ok || !data?.item) throw new Error(data?.message || "현재 위치를 찾지 못했습니다.");
          save(data.item);
        } catch (e) {
          setError(e instanceof Error ? e.message : "현재 위치를 찾지 못했습니다.");
        } finally {
          setLoading(false);
        }
      },
      () => {
        setLoading(false);
        setError("위치 권한을 허용해 주세요.");
      },
      { enableHighAccuracy: true, timeout: 10000 }
    );
  };

  return (
    <div className="relative" ref={boxRef}>
      <button
        type="button"
        onClick={() => setOpen((v) => !v)}
        className="inline-flex max-w-[180px] items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3 py-2 text-xs font-medium text-slate-700 hover:bg-slate-50"
        title={selected ? `${selected.name} (${selected.address})` : "위치 설정"}
      >
        <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" className="h-4 w-4 shrink-0 text-sky-600">
          <path strokeLinecap="round" strokeLinejoin="round" d="M12 21s-6-5.33-6-10a6 6 0 1112 0c0 4.67-6 10-6 10z" />
          <circle cx="12" cy="11" r="2.5" />
        </svg>
        <span className="truncate">{selected?.name || "위치 설정"}</span>
      </button>

      {open && (
        <div className="absolute right-0 top-full z-50 mt-2 w-80 rounded-2xl border border-slate-200 bg-white p-3 shadow-lg">
          <p className="mb-2 text-sm font-semibold text-slate-900">내 위치 설정</p>

          <button
            type="button"
            onClick={useCurrentLocation}
            disabled={loading}
            className="mb-3 w-full rounded-xl border border-sky-200 bg-sky-50 px-3 py-2 text-sm font-medium text-sky-700 hover:bg-sky-100 disabled:opacity-60"
          >
            {loading ? "확인 중..." : "현재 위치 사용"}
          </button>

          <div className="flex gap-2">
            <input
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              onKeyDown={(e) => { if (e.key === "Enter") { e.preventDefault(); search(); } }}
              placeholder="동네/장소 검색 (예: 수정구)"
              className="min-w-0 flex-1 rounded-xl border border-slate-300 px-3 py-2 text-sm text-slate-900 placeholder:text-slate-400 focus:border-sky-500 focus:outline-none"
            />
            <button
              type="button"
              onClick={search}
              disabled={loading}
              className="rounded-xl bg-slate-900 px-3 py-2 text-sm font-semibold text-white hover:bg-slate-800 disabled:opacity-60"
            >
              검색
            </button>
          </div>

          {error && <p className="mt-2 text-xs text-rose-600">{error}</p>}

          {results.length > 0 && (
            <ul className="mt-3 max-h-56 overflow-auto rounded-xl border border-slate-200">
              {results.map((r, idx) => (
                <li key={`${r.name}-${r.x}-${r.y}-${idx}`}>
                  <button
                    type="button"
                    onClick={() => save(r)}
                    className="w-full border-b border-slate-100 px-3 py-2 text-left last:border-b-0 hover:bg-slate-50"
                  >
                    <p className="text-sm font-medium text-slate-900">{r.name}</p>
                    <p className="text-[11px] text-slate-500">{r.roadAddress || r.address}</p>
                  </button>
                </li>
              ))}
            </ul>
          )}

          {selected && (
            <p className="mt-3 text-[11px] text-slate-500">
              현재 선택: <span className="font-medium text-slate-700">{selected.name}</span>
            </p>
          )}
        </div>
      )}
    </div>
  );
}