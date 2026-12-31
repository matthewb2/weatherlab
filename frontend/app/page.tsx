"use client";

import { FormEvent, useCallback, useEffect, useMemo, useState } from "react";
import {
  Check,
  CloudSun,
  Download,
  Droplets,
  MapPin,
  MessageSquare,
  Plus,
  RefreshCw,
  Send,
  Wind,
} from "lucide-react";
import {
  FeedbackComment,
  FeedbackVerdict,
  ForecastThread,
  createFeedback,
  fetchFeedbacks,
  fetchForecasts,
  formatKst,
} from "@/lib/api";

const VERDICT_LABEL: Record<FeedbackVerdict, string> = {
  MATCHED: "예보 일치",
  MISMATCHED: "예보와 다름",
  PARTIAL: "부분 일치",
};

type HourlyForecast = {
  fcstDate: string;
  fcstTime: string;
  tmp: string;
  sky: string;
  pty: string;
  pop: string;
  wsd: string;
  skyLabel: string;
  ptyLabel: string;
};

type HourlyForecastResponse = {
  regionCode: string;
  regionName: string;
  gridNx: number;
  gridNy: number;
  baseDate: string;
  baseTime: string;
  issuedAtUtc: string;
  items: HourlyForecast[];
};

function skyIcon(sky: string, pty: string) {
  if (pty && pty !== "0") {
    if (pty === "3") return "❄️";
    if (pty === "2" || pty === "4") return "🌧️";
    return "🌧️";
  }
  if (sky === "1") return "☀️";
  if (sky === "3") return "⛅";
  if (sky === "4") return "☁️";
  return "🌤️";
}

function formatHour(fcstTime: string) {
  if (!fcstTime || fcstTime.length < 2) return fcstTime;
  return `${fcstTime.slice(0, 2)}시`;
}

function formatDateLabel(fcstDate: string) {
  if (!fcstDate || fcstDate.length !== 8) return fcstDate;
  return `${fcstDate.slice(4, 6)}/${fcstDate.slice(6, 8)}`;
}

export default function WeatherLabBoardPage() {
  const [forecasts, setForecasts] = useState<ForecastThread[]>([]);
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [feedbacks, setFeedbacks] = useState<FeedbackComment[]>([]);
  const [verdictFilter, setVerdictFilter] = useState<"ALL" | FeedbackVerdict>("ALL");

  const [spotLabel, setSpotLabel] = useState<string>("");
  const [authorName, setAuthorName] = useState<string>("");
  const [verdict, setVerdict] = useState<FeedbackVerdict>("MISMATCHED");
  const [note, setNote] = useState<string>("");

  const [loadingForecasts, setLoadingForecasts] = useState<boolean>(true);
  const [loadingFeedbacks, setLoadingFeedbacks] = useState<boolean>(false);
  const [submitting, setSubmitting] = useState<boolean>(false);
  const [loadingHourly, setLoadingHourly] = useState<boolean>(false);
  const [hourlyData, setHourlyData] = useState<HourlyForecastResponse[]>([]);
  const [hourlyRegion, setHourlyRegion] = useState<string>("");
  const [addingKey, setAddingKey] = useState<string | null>(null);
  const [addedKeys, setAddedKeys] = useState<Record<string, boolean>>({});
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const apiBase = (process.env.NEXT_PUBLIC_API_BASE_URL?.replace(/\/+$/, "") || "http://localhost:8080");

  const loadForecasts = useCallback(async (keepId?: number | null) => {
    setLoadingForecasts(true);
    setErrorMsg(null);
    try {
      const list = await fetchForecasts();
      setForecasts(list);
      if (list.length > 0) {
        const nextId =
          keepId && list.some((item) => item.id === keepId) ? keepId : list[0].id;
        setSelectedId(nextId);
      } else {
        setSelectedId(null);
        setFeedbacks([]);
      }
    } catch (err) {
      setErrorMsg(err instanceof Error ? err.message : "예보 목록을 불러오지 못했습니다.");
    } finally {
      setLoadingForecasts(false);
    }
  }, []);

  const loadFeedbacks = useCallback(
    async (forecastId: number, filter: "ALL" | FeedbackVerdict) => {
      setLoadingFeedbacks(true);
      setErrorMsg(null);
      try {
        const list = await fetchFeedbacks(forecastId, filter);
        setFeedbacks(list);
      } catch (err) {
        setErrorMsg(err instanceof Error ? err.message : "현장 피드백을 불러오지 못했습니다.");
      } finally {
        setLoadingFeedbacks(false);
      }
    },
    []
  );

  useEffect(() => {
    // eslint-disable-next-line react-hooks/set-state-in-effect -- initial data fetch on mount
    void loadForecasts();
  }, [loadForecasts]);

  useEffect(() => {
    if (selectedId !== null) {
      // eslint-disable-next-line react-hooks/set-state-in-effect -- refetch when selection/filter changes
      void loadFeedbacks(selectedId, verdictFilter);
    }
  }, [selectedId, verdictFilter, loadFeedbacks]);

  const loadHourly = async () => {
    setLoadingHourly(true);
    setErrorMsg(null);
    try {
      const res = await fetch(`${apiBase}/api/forecasts/kma-hourly`, { cache: "no-store" });
      const data = await res.json().catch(() => null);
      if (!res.ok) throw new Error(data?.message || `시간대별 예보 조회 실패 (${res.status})`);
      const list = Array.isArray(data) ? (data as HourlyForecastResponse[]) : [];
      setHourlyData(list);
      if (list.length > 0 && !hourlyRegion) setHourlyRegion(list[0].regionCode);
      if (list.length === 0) setErrorMsg("가져온 시간대별 예보가 없습니다.");
    } catch (err) {
      setErrorMsg(err instanceof Error ? err.message : "시간대별 예보를 가져오지 못했습니다.");
    } finally {
      setLoadingHourly(false);
    }
  };

  useEffect(() => {
    void loadHourly();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const current = forecasts.find((f) => f.id === selectedId) ?? null;
  const activeHourly = useMemo(() => {
    if (hourlyData.length === 0) return null;
    return hourlyData.find((h) => h.regionCode === hourlyRegion) ?? hourlyData[0];
  }, [hourlyData, hourlyRegion]);

  const currentHourItem = activeHourly?.items?.[0] ?? null;

  const handleAddHourlyToBoard = async (region: HourlyForecastResponse, item: HourlyForecast) => {
    const key = `${region.regionCode}-${region.issuedAtUtc}-${item.fcstDate}-${item.fcstTime}`;
    setAddingKey(key);
    setErrorMsg(null);
    try {
      const ptyText = item.ptyLabel && item.ptyLabel !== "강수 없음" ? item.ptyLabel : item.skyLabel || "예보";
      const summary = `${formatDateLabel(item.fcstDate)} ${formatHour(item.fcstTime)} ${ptyText} · 기온 ${item.tmp}°C · 강수확률 ${item.pop}%`;
      const detail = `기상청 단기예보 (${region.baseDate} ${region.baseTime} KST 발표, ${formatDateLabel(item.fcstDate)} ${formatHour(item.fcstTime)} 예보, 격자 ${region.gridNx},${region.gridNy}) — 하늘:${item.skyLabel || "-"}, 강수형태:${item.ptyLabel || "-"}, 기온:${item.tmp}°C, 강수확률:${item.pop}%, 풍속:${item.wsd || "-"}m/s`;
      const y = Number(item.fcstDate.slice(0, 4));
      const mo = Number(item.fcstDate.slice(4, 6));
      const d = Number(item.fcstDate.slice(6, 8));
      const h = Number(item.fcstTime.slice(0, 2));
      const mi = Number(item.fcstTime.slice(2, 4));
      const targetUtc = new Date(Date.UTC(y, mo - 1, d, h - 9, mi)).toISOString();
      const res = await fetch(`${apiBase}/api/forecasts`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          regionCode: region.regionCode,
          regionName: region.regionName,
          gridNx: region.gridNx,
          gridNy: region.gridNy,
          forecastSummary: summary,
          forecastDetail: detail,
          issuedAtUtc: targetUtc,
        }),
      });
      const data = await res.json().catch(() => null);
      if (res.status === 409) {
        setAddedKeys((prev) => ({ ...prev, [key]: true }));
        await loadForecasts(current?.id ?? null);
        return;
      }
      if (!res.ok) throw new Error(data?.message || `검증게시판 추가 실패 (${res.status})`);
      setAddedKeys((prev) => ({ ...prev, [key]: true }));
      await loadForecasts(data?.id ?? current?.id ?? null);
    } catch (err) {
      setErrorMsg(err instanceof Error ? err.message : "검증게시판에 추가하지 못했습니다.");
    } finally {
      setAddingKey(null);
    }
  };

  const handleCommentSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (!current || !note.trim() || submitting) return;

    setSubmitting(true);
    setErrorMsg(null);
    try {
      await createFeedback(current.id, {
        spotLabel: spotLabel.trim() || undefined,
        authorName: authorName.trim() || undefined,
        verdict,
        note: note.trim(),
      });
      setNote("");
      await Promise.all([
        loadForecasts(current.id),
        loadFeedbacks(current.id, verdictFilter),
      ]);
    } catch (err) {
      setErrorMsg(err instanceof Error ? err.message : "피드백 등록 중 오류가 발생했습니다.");
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <main className="min-h-screen bg-slate-50 px-4 py-8 text-slate-900">
      <div className="mx-auto max-w-5xl space-y-6">
        <header className="space-y-3">
          <div className="flex flex-wrap items-center justify-end gap-2">
            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={loadHourly}
                disabled={loadingHourly}
                className="inline-flex items-center gap-1.5 rounded-lg bg-sky-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-sky-700 disabled:opacity-60"
              >
                <Download className="h-3.5 w-3.5" />
                {loadingHourly ? "가져오는 중..." : "기상청 예보 가져오기"}
              </button>
              <button
                type="button"
                onClick={() => loadForecasts(current?.id)}
                className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-100"
              >
                <RefreshCw className="h-3.5 w-3.5" />
                새로고침
              </button>
            </div>
          </div>
          {errorMsg && (
            <div className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-2.5 text-xs font-semibold text-rose-700">
              {errorMsg}
            </div>
          )}
        </header>

        <section className="rounded-3xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <p className="inline-flex items-center gap-1.5 text-xs font-bold text-sky-700">
                <CloudSun className="h-4 w-4" />
                현재 날씨 · 시간대별 예보
              </p>
              <p className="mt-1 text-xs text-slate-500">각 시간대의 + 버튼을 누르면 해당 예보를 검증게시판에 추가합니다.</p>
            </div>
            {hourlyData.length > 0 && (
              <div className="flex flex-wrap gap-2">
                {hourlyData.map((r) => (
                  <button
                    key={r.regionCode}
                    type="button"
                    onClick={() => setHourlyRegion(r.regionCode)}
                    className={`inline-flex items-center gap-1 rounded-full px-3 py-1.5 text-xs font-semibold ${activeHourly?.regionCode === r.regionCode ? "bg-slate-900 text-white" : "border border-slate-200 bg-white text-slate-700 hover:bg-slate-100"}`}
                  >
                    <MapPin className="h-3 w-3" />
                    {r.regionName}
                  </button>
                ))}
              </div>
            )}
          </div>

          {loadingHourly ? (
            <div className="mt-5 rounded-2xl border border-slate-200 bg-slate-50 p-6 text-sm text-slate-500">시간대별 예보를 불러오는 중입니다...</div>
          ) : !activeHourly || activeHourly.items.length === 0 ? (
            <div className="mt-5 rounded-2xl border border-dashed border-slate-300 bg-slate-50 p-6 text-sm text-slate-500">
              표시할 시간대별 예보가 없습니다. 상단의 <span className="font-semibold">기상청 예보 가져오기</span>를 눌러주세요.
            </div>
          ) : (
            <div className="mt-5 grid gap-4 lg:grid-cols-[280px_1fr]">
              <div className="rounded-2xl bg-gradient-to-br from-sky-500 to-blue-600 p-5 text-white shadow-sm">
                <div className="flex items-start justify-between gap-3">
                  <div>
                    <p className="inline-flex items-center gap-1 text-sm font-medium text-sky-100">
                      <MapPin className="h-3.5 w-3.5" />
                      {activeHourly.regionName}
                    </p>
                    <p className="mt-1 text-xs text-sky-100">발표 {formatKst(activeHourly.issuedAtUtc, "full")}</p>
                  </div>
                  <div className="text-4xl leading-none">{skyIcon(currentHourItem?.sky ?? "", currentHourItem?.pty ?? "0")}</div>
                </div>
                <div className="mt-5 flex items-end gap-2">
                  <p className="text-5xl font-bold tracking-tight">{currentHourItem?.tmp ?? "-"}°</p>
                  <p className="pb-1 text-sm text-sky-100">{currentHourItem?.pty && currentHourItem.pty !== "0" ? currentHourItem.ptyLabel : currentHourItem?.skyLabel || "예보"}</p>
                </div>
                <div className="mt-5 grid grid-cols-2 gap-3 text-sm">
                  <div className="rounded-xl bg-white/15 px-3 py-2">
                    <p className="inline-flex items-center gap-1 text-xs text-sky-100"><Droplets className="h-3 w-3" />강수확률</p>
                    <p className="mt-0.5 font-semibold">{currentHourItem?.pop ?? "-"}%</p>
                  </div>
                  <div className="rounded-xl bg-white/15 px-3 py-2">
                    <p className="inline-flex items-center gap-1 text-xs text-sky-100"><Wind className="h-3 w-3" />풍속</p>
                    <p className="mt-0.5 font-semibold">{currentHourItem?.wsd ?? "-"} m/s</p>
                  </div>
                </div>
                {currentHourItem && (
                  <button
                    type="button"
                    onClick={() => handleAddHourlyToBoard(activeHourly, currentHourItem)}
                    disabled={!!addingKey || !!addedKeys[`${activeHourly.regionCode}-${activeHourly.issuedAtUtc}-${currentHourItem.fcstDate}-${currentHourItem.fcstTime}`]}
                    className="mt-4 inline-flex w-full items-center justify-center gap-2 rounded-xl bg-white px-3 py-2.5 text-sm font-semibold text-sky-700 hover:bg-sky-50 disabled:opacity-60"
                  >
                    {addedKeys[`${activeHourly.regionCode}-${activeHourly.issuedAtUtc}-${currentHourItem.fcstDate}-${currentHourItem.fcstTime}`] ? (
                      <><Check className="h-4 w-4" />검증게시판에 추가됨</>
                    ) : (
                      <><Plus className="h-4 w-4" />현재 예보 검증게시판에 추가</>
                    )}
                  </button>
                )}
              </div>

              <div className="min-w-0">
                <div className="flex items-center justify-between gap-2">
                  <h3 className="inline-flex items-center gap-1.5 text-sm font-bold text-slate-900">
                    <CloudSun className="h-4 w-4 text-sky-600" />
                    시간대별 날씨
                  </h3>
                  <span className="text-xs text-slate-500">가로로 스크롤</span>
                </div>
                <div className="mt-3 overflow-x-auto pb-2">
                  <div className="flex min-w-max gap-3">
                    {activeHourly.items.slice(0, 24).map((item) => {
                      const key = `${activeHourly.regionCode}-${activeHourly.issuedAtUtc}-${item.fcstDate}-${item.fcstTime}`;
                      const isAdded = !!addedKeys[key];
                      const busy = addingKey === key;
                      return (
                        <div key={key} className="w-24 shrink-0 rounded-2xl border border-slate-200 bg-slate-50 p-3 text-center">
                          <p className="text-[11px] font-medium text-slate-500">{formatDateLabel(item.fcstDate)}</p>
                          <p className="mt-0.5 text-sm font-semibold text-slate-900">{formatHour(item.fcstTime)}</p>
                          <div className="mt-2 text-2xl">{skyIcon(item.sky, item.pty)}</div>
                          <p className="mt-2 text-lg font-bold text-slate-900">{item.tmp}°</p>
                          <p className="mt-1 text-[11px] text-slate-600">{item.pty && item.pty !== "0" ? item.ptyLabel : item.skyLabel}</p>
                          <p className="mt-1 inline-flex items-center gap-0.5 text-[11px] text-sky-700"><Droplets className="h-3 w-3" />{item.pop}%</p>
                          <button
                            type="button"
                            onClick={() => handleAddHourlyToBoard(activeHourly, item)}
                            disabled={busy || isAdded}
                            title="검증게시판에 추가"
                            className={`mt-3 inline-flex h-8 w-8 items-center justify-center rounded-full border text-sm font-bold transition ${isAdded ? "border-emerald-200 bg-emerald-50 text-emerald-700" : "border-slate-200 bg-white text-slate-700 hover:border-sky-300 hover:text-sky-700"} disabled:opacity-70`}
                          >
                            {busy ? "…" : isAdded ? <Check className="h-4 w-4" /> : <Plus className="h-4 w-4" />}
                          </button>
                        </div>
                      );
                    })}
                  </div>
                </div>
              </div>
            </div>
          )}
        </section>

        {loadingForecasts ? (
          <div className="text-xs text-slate-500">자동 수집된 예보를 불러오는 중입니다...</div>
        ) : forecasts.length === 0 ? (
          <div className="rounded-xl border border-slate-200 bg-white p-4 text-sm text-slate-600">
            아직 수집된 예보 스레드가 없습니다. 위에서 예보를 가져와 검증게시판에 추가해 보세요.
          </div>
        ) : (
          <div className="flex flex-wrap gap-2">
            {forecasts.map((item) => {
              const active = item.id === current?.id;
              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => {
                    setSelectedId(item.id);
                    setVerdictFilter("ALL");
                  }}
                  className={`inline-flex items-center gap-1.5 rounded-full px-3.5 py-1.5 text-xs font-semibold transition ${
                    active
                      ? "bg-sky-600 text-white"
                      : "border border-slate-200 bg-white text-slate-700 hover:bg-slate-100"
                  }`}
                >
                  <MapPin className="h-3 w-3" />
                  {item.regionName} · {formatKst(item.issuedAtUtc, "short")}
                </button>
              );
            })}
          </div>
        )}

        {current && (
          <>
            <article className="space-y-4 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
              <div className="flex flex-col gap-2 rounded-xl border border-slate-200 bg-slate-50 p-4 sm:flex-row sm:items-start sm:justify-between">
                <div>
                  <div className="inline-flex items-center gap-1.5 text-xs font-semibold text-slate-500">
                    <MapPin className="h-3.5 w-3.5" />
                    {current.regionName} · 발표 {formatKst(current.issuedAtUtc, "full")}
                  </div>
                  <h2 className="mt-1 text-lg font-extrabold text-slate-900">
                    {current.forecastSummary}
                  </h2>
                  {current.forecastDetail && (
                    <p className="mt-1 text-xs text-slate-600">{current.forecastDetail}</p>
                  )}
                </div>
                <span className="inline-flex w-fit shrink-0 items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3 py-1 text-xs font-semibold text-slate-700">
                  <MessageSquare className="h-3.5 w-3.5" />
                  현장 기록 {current.summary.total}건
                </span>
              </div>

              <div className="grid grid-cols-3 gap-3 text-center">
                <div className="rounded-xl border border-slate-200 p-3">
                  <div className="text-xs text-slate-500">예보 일치</div>
                  <div className="mt-1 text-lg font-extrabold text-slate-900">
                    {current.summary.matchRatePct}%
                  </div>
                  <div className="text-[11px] text-slate-400">{current.summary.matched}건</div>
                </div>
                <div className="rounded-xl border border-sky-100 bg-sky-50/50 p-3">
                  <div className="text-xs text-sky-700">예보와 다름</div>
                  <div className="mt-1 text-lg font-extrabold text-sky-700">
                    {current.summary.mismatchRatePct}%
                  </div>
                  <div className="text-[11px] text-sky-600">{current.summary.mismatched}건</div>
                </div>
                <div className="rounded-xl border border-slate-200 p-3">
                  <div className="text-xs text-slate-500">부분 일치</div>
                  <div className="mt-1 text-lg font-extrabold text-slate-800">
                    {current.summary.partial}
                  </div>
                  <div className="text-[11px] text-slate-400">건</div>
                </div>
              </div>
            </article>

            <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
              <h2 className="inline-flex items-center gap-2 text-sm font-bold text-slate-900">
                <MessageSquare className="h-4 w-4 text-sky-600" />
                현장 피드백 댓글 남기기
              </h2>
              <form onSubmit={handleCommentSubmit} className="mt-3 space-y-3">
                <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
                  <input
                    type="text"
                    value={spotLabel}
                    onChange={(e) => setSpotLabel(e.target.value)}
                    placeholder="상세 위치 (예: 산성대로)"
                    maxLength={60}
                    className="rounded-xl border border-slate-300 px-3.5 py-2 text-sm text-slate-900 placeholder:text-slate-400 focus:border-sky-500 focus:outline-none"
                  />
                  <input
                    type="text"
                    value={authorName}
                    onChange={(e) => setAuthorName(e.target.value)}
                    placeholder="닉네임 (미입력 시 동네 주민)"
                    maxLength={40}
                    className="rounded-xl border border-slate-300 px-3.5 py-2 text-sm text-slate-900 placeholder:text-slate-400 focus:border-sky-500 focus:outline-none"
                  />
                  <select
                    value={verdict}
                    onChange={(e) => setVerdict(e.target.value as FeedbackVerdict)}
                    className="rounded-xl border border-slate-300 bg-white px-3.5 py-2 text-sm text-slate-900 focus:border-sky-500 focus:outline-none"
                  >
                    <option value="MISMATCHED">판정: 예보와 다름</option>
                    <option value="MATCHED">판정: 예보 일치</option>
                    <option value="PARTIAL">판정: 부분 일치</option>
                  </select>
                </div>

                <div className="flex flex-col gap-2 sm:flex-row">
                  <input
                    type="text"
                    value={note}
                    onChange={(e) => setNote(e.target.value)}
                    placeholder="지금 이 동네 하늘·날씨 체감이나 관측 내용을 댓글로 남겨 주세요"
                    maxLength={300}
                    className="flex-1 rounded-xl border border-slate-300 px-3.5 py-2 text-sm text-slate-900 placeholder:text-slate-400 focus:border-sky-500 focus:outline-none"
                  />
                  <button
                    type="submit"
                    disabled={submitting}
                    className="inline-flex shrink-0 items-center justify-center gap-1.5 rounded-xl bg-sky-600 px-4 py-2 text-sm font-bold text-white hover:bg-sky-700 disabled:opacity-50"
                  >
                    <Send className="h-4 w-4" />
                    {submitting ? "등록 중..." : "댓글 등록"}
                  </button>
                </div>
              </form>
            </section>

            <section className="space-y-3">
              <div className="flex flex-wrap items-center justify-between gap-2 px-1">
                <h2 className="inline-flex items-center gap-2 text-sm font-bold text-slate-900">
                  <MessageSquare className="h-4 w-4 text-sky-600" />
                  현장 피드백 댓글 ({feedbacks.length})
                </h2>
                <div className="flex gap-1.5 text-xs">
                  {(["ALL", "MISMATCHED", "MATCHED", "PARTIAL"] as const).map((key) => (
                    <button
                      key={key}
                      type="button"
                      onClick={() => setVerdictFilter(key)}
                      className={`rounded-md px-2.5 py-1 font-medium ${
                        verdictFilter === key
                          ? "bg-slate-900 text-white"
                          : "border border-slate-200 bg-white text-slate-600 hover:bg-slate-100"
                      }`}
                    >
                      {key === "ALL" ? "전체" : VERDICT_LABEL[key]}
                    </button>
                  ))}
                </div>
              </div>

              {loadingFeedbacks ? (
                <div className="rounded-xl border border-slate-200 bg-white p-4 text-xs text-slate-500">
                  댓글을 불러오는 중입니다...
                </div>
              ) : feedbacks.length === 0 ? (
                <div className="rounded-xl border border-slate-200 bg-white p-4 text-sm text-slate-500">
                  표시할 현장 피드백 댓글이 없습니다.
                </div>
              ) : (
                <>
                  <ul className="space-y-2.5 md:hidden">
                    {feedbacks.map((fb) => (
                      <li
                        key={fb.id}
                        className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm"
                      >
                        <div className="flex items-center justify-between gap-2 text-xs">
                          <div className="flex items-center gap-2">
                            <span className="font-bold text-slate-900">{fb.spotLabel}</span>
                            <span className="rounded bg-slate-100 px-2 py-0.5 font-semibold text-slate-700">
                              {VERDICT_LABEL[fb.verdict]}
                            </span>
                          </div>
                          <span className="text-slate-400">
                            {formatKst(fb.recordedAtUtc, "short")}
                          </span>
                        </div>
                        <p className="mt-2 text-sm text-slate-800">{fb.note}</p>
                        <div className="mt-2 text-[11px] text-slate-400">
                          작성: {fb.authorName}
                        </div>
                      </li>
                    ))}
                  </ul>

                  <div className="hidden overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm md:block">
                    <table className="w-full border-collapse text-left text-sm">
                      <thead className="border-b border-slate-200 bg-slate-50 text-xs font-semibold text-slate-600">
                        <tr>
                          <th className="px-4 py-3">기록 시각 (KST)</th>
                          <th className="px-4 py-3">현장 위치</th>
                          <th className="px-4 py-3">판정</th>
                          <th className="px-4 py-3">현장 피드백</th>
                          <th className="px-4 py-3">작성자</th>
                        </tr>
                      </thead>
                      <tbody className="divide-y divide-slate-100">
                        {feedbacks.map((fb) => (
                          <tr key={fb.id} className="hover:bg-slate-50/70">
                            <td className="whitespace-nowrap px-4 py-3 text-xs text-slate-500">
                              {formatKst(fb.recordedAtUtc, "full")}
                            </td>
                            <td className="whitespace-nowrap px-4 py-3 font-semibold text-slate-800">
                              {fb.spotLabel}
                            </td>
                            <td className="whitespace-nowrap px-4 py-3 text-xs font-bold">
                              <span
                                className={`rounded px-2 py-0.5 ${
                                  fb.verdict === "MISMATCHED"
                                    ? "bg-sky-50 text-sky-700"
                                    : fb.verdict === "MATCHED"
                                    ? "bg-slate-100 text-slate-800"
                                    : "bg-amber-50 text-amber-700"
                                }`}
                              >
                                {VERDICT_LABEL[fb.verdict]}
                              </span>
                            </td>
                            <td className="px-4 py-3 text-slate-800">{fb.note}</td>
                            <td className="whitespace-nowrap px-4 py-3 text-xs text-slate-500">
                              {fb.authorName}
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                </>
              )}
            </section>
          </>
        )}
      </div>
    </main>
  );
}
