"use client";

import { FormEvent, useCallback, useEffect, useState } from "react";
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
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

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

  const current = forecasts.find((f) => f.id === selectedId) ?? null;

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
      <div className="mx-auto max-w-4xl space-y-6">
        <header className="space-y-3">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <span className="text-xs font-bold text-sky-700">WEATHERLAB</span>
              <h1 className="text-2xl font-extrabold tracking-tight text-slate-900">
                기상청 예보 현장 검증 게시판
              </h1>
            </div>
            <button
              type="button"
              onClick={() => loadForecasts(current?.id)}
              className="rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-100"
            >
              새로고침
            </button>
          </div>

          {errorMsg && (
            <div className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-2.5 text-xs font-semibold text-rose-700">
              {errorMsg}
            </div>
          )}

          {loadingForecasts ? (
            <div className="text-xs text-slate-500">자동 수집된 예보를 불러오는 중입니다...</div>
          ) : forecasts.length === 0 ? (
            <div className="rounded-xl border border-slate-200 bg-white p-4 text-sm text-slate-600">
              아직 수집된 예보 스레드가 없습니다.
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
                    className={`rounded-full px-3.5 py-1.5 text-xs font-semibold transition ${
                      active
                        ? "bg-sky-600 text-white"
                        : "border border-slate-200 bg-white text-slate-700 hover:bg-slate-100"
                    }`}
                  >
                    {item.regionName} · {formatKst(item.issuedAtUtc, "short")}
                  </button>
                );
              })}
            </div>
          )}
        </header>

        {current && (
          <>
            <article className="space-y-4 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
              <div className="flex flex-col gap-2 rounded-xl border border-slate-200 bg-slate-50 p-4 sm:flex-row sm:items-start sm:justify-between">
                <div>
                  <div className="text-xs font-semibold text-slate-500">
                    {current.regionName} · 발표 {formatKst(current.issuedAtUtc, "full")}
                  </div>
                  <h2 className="mt-1 text-lg font-extrabold text-slate-900">
                    {current.forecastSummary}
                  </h2>
                  {current.forecastDetail && (
                    <p className="mt-1 text-xs text-slate-600">{current.forecastDetail}</p>
                  )}
                </div>
                <span className="w-fit shrink-0 rounded-lg border border-slate-200 bg-white px-3 py-1 text-xs font-semibold text-slate-700">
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
              <h2 className="text-sm font-bold text-slate-900">현장 피드백 댓글 남기기</h2>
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
                    className="shrink-0 rounded-xl bg-sky-600 px-4 py-2 text-sm font-bold text-white hover:bg-sky-700 disabled:opacity-50"
                  >
                    {submitting ? "등록 중..." : "댓글 등록"}
                  </button>
                </div>
              </form>
            </section>

            <section className="space-y-3">
              <div className="flex flex-wrap items-center justify-between gap-2 px-1">
                <h2 className="text-sm font-bold text-slate-900">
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