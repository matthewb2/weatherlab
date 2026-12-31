"use client";

import Image from "next/image";
import Link from "next/link";
import { useEffect, useState } from "react";
import { usePathname, useRouter } from "next/navigation";
import { LogIn, LogOut } from "lucide-react";
import { clearAuth } from "@/lib/auth";
import LocationPicker from "./LocationPicker";

type StoredUser = {
  _id: number;
  email: string;
  name: string;
};

function readUser(): StoredUser | null {
  if (typeof window === "undefined") return null;
  try {
    const raw = window.localStorage.getItem("weatherlab_user");
    if (!raw) return null;
    return JSON.parse(raw) as StoredUser;
  } catch {
    return null;
  }
}

export default function Header() {
  const router = useRouter();
  const pathname = usePathname();
  const [user, setUser] = useState<StoredUser | null>(null);
  const [ready, setReady] = useState(false);

  useEffect(() => {
    // eslint-disable-next-line react-hooks/set-state-in-effect -- sync auth state from localStorage
    setUser(readUser());
    setReady(true);

    const onStorage = () => setUser(readUser());
    window.addEventListener("storage", onStorage);
    return () => window.removeEventListener("storage", onStorage);
  }, [pathname]);

  const handleLogout = () => {
    clearAuth();
    setUser(null);
    router.push("/");
    router.refresh();
  };

  return (
    <header className="border-b border-slate-200 bg-white/95 backdrop-blur">
      <div className="mx-auto flex h-16 max-w-5xl items-center justify-between gap-3 px-4">
        <Link href="/" className="flex min-w-0 items-center gap-3">
          <Image
            src="/logo.svg"
            alt="WeatherLab 로고"
            width={36}
            height={36}
            priority
          />
          <div className="flex min-w-0 flex-col leading-tight">
            <span className="text-base font-extrabold tracking-tight text-slate-900">
              WeatherLab
            </span>
            <span className="hidden text-[11px] font-medium text-slate-500 sm:block">
              기상청 예보 현장 검증 게시판
            </span>
          </div>
        </Link>

        <div className="flex items-center gap-2 sm:gap-3">
          <LocationPicker />
          {!ready ? (
            <div className="h-9 w-20 rounded-lg bg-slate-100" />
          ) : user ? (
            <>
              <div className="hidden text-right md:block">
                <p className="text-sm font-semibold text-slate-900">{user.name}</p>
                <p className="text-[11px] text-slate-500">{user.email}</p>
              </div>
              <button
                type="button"
                onClick={handleLogout}
                className="inline-flex items-center gap-1.5 rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm font-semibold text-slate-700 transition hover:bg-slate-50 sm:px-4"
              >
                <LogOut className="h-4 w-4" />
                로그아웃
              </button>
            </>
          ) : (
            <Link
              href="/login"
              className="inline-flex items-center gap-1.5 rounded-lg bg-sky-600 px-3 py-2 text-sm font-semibold text-white transition hover:bg-sky-700 sm:px-4"
            >
              <LogIn className="h-4 w-4" />
              로그인
            </Link>
          )}
        </div>
      </div>
    </header>
  );
}
