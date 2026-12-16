export type FeedbackVerdict = "MATCHED" | "MISMATCHED" | "PARTIAL";

export interface FeedbackSummary {
  total: number;
  matched: number;
  mismatched: number;
  partial: number;
  matchRatePct: number;
  mismatchRatePct: number;
}

export interface ForecastThread {
  id: number;
  regionCode: string;
  regionName: string;
  forecastSummary: string;
  forecastDetail: string | null;
  issuedAtUtc: string;
  verificationStatus: string;
  summary: FeedbackSummary;
}

export interface FeedbackComment {
  id: number;
  forecastId: number;
  authorName: string;
  spotLabel: string;
  verdict: FeedbackVerdict;
  note: string;
  recordedAtUtc: string;
}

const API_BASE =
  process.env.NEXT_PUBLIC_API_BASE_URL?.replace(/\/+$/, "") || "http://localhost:8080";

export function formatKst(isoUtc: string, mode: "short" | "full" = "full"): string {
  const date = new Date(isoUtc);
  if (Number.isNaN(date.getTime())) return isoUtc;

  if (mode === "short") {
    const parts = new Intl.DateTimeFormat("ko-KR", {
      timeZone: "Asia/Seoul",
      month: "2-digit",
      day: "2-digit",
    }).formatToParts(date);
    const mm = parts.find((p) => p.type === "month")?.value ?? "";
    const dd = parts.find((p) => p.type === "day")?.value ?? "";
    return `${mm}/${dd}`;
  }

  const formatted = new Intl.DateTimeFormat("ko-KR", {
    timeZone: "Asia/Seoul",
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit",
    hour12: false,
  }).format(date);

  return `${formatted.replace(/\. /g, ".").replace(/\.$/, "")} KST`;
}

export async function fetchForecasts(regionCode?: string): Promise<ForecastThread[]> {
  const query = regionCode ? `?regionCode=${encodeURIComponent(regionCode)}` : "";
  const res = await fetch(`${API_BASE}/api/forecasts${query}`, { cache: "no-store" });
  if (!res.ok) {
    throw new Error(`예보 스레드 조회 실패 (${res.status})`);
  }
  return res.json();
}

export async function fetchFeedbacks(
  forecastId: number,
  verdict: "ALL" | FeedbackVerdict = "ALL"
): Promise<FeedbackComment[]> {
  const query = `?verdict=${encodeURIComponent(verdict)}`;
  const res = await fetch(`${API_BASE}/api/forecasts/${forecastId}/feedbacks${query}`, {
    cache: "no-store",
  });
  if (!res.ok) {
    throw new Error(`현장 피드백 조회 실패 (${res.status})`);
  }
  return res.json();
}

export async function createFeedback(
  forecastId: number,
  payload: {
    authorName?: string;
    spotLabel?: string;
    verdict: FeedbackVerdict;
    note: string;
  }
): Promise<FeedbackComment> {
  const res = await fetch(`${API_BASE}/api/forecasts/${forecastId}/feedbacks`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload),
  });
  if (!res.ok) {
    throw new Error(`현장 피드백 등록 실패 (${res.status})`);
  }
  return res.json();
}