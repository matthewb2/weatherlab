const API_BASE =
  process.env.NEXT_PUBLIC_API_BASE_URL?.replace(/\/+$/, "") || "http://localhost:8080";

type ApiUser = {
  _id: number;
  email: string;
  name: string;
  type?: string;
  loginType?: string;
  phone?: string;
  address?: string;
  image?: string;
  extra?: Record<string, unknown>;
  token?: { accessToken: string; refreshToken: string };
};

type UserItemResponse = { ok: number; item?: ApiUser; message?: string };

async function parseJson<T>(res: Response): Promise<T | null> {
  return (await res.json().catch(() => null)) as T | null;
}

function getMessage(data: any, fallback: string) {
  return data?.message || data?.error?.message || fallback;
}

export function saveAuth(data: UserItemResponse) {
  if (!data.item) return;
  localStorage.setItem("weatherlab_access_token", data.item.token?.accessToken ?? "");
  localStorage.setItem("weatherlab_refresh_token", data.item.token?.refreshToken ?? "");
  localStorage.setItem(
    "weatherlab_user",
    JSON.stringify({ _id: data.item._id, email: data.item.email, name: data.item.name })
  );
}

export function clearAuth() {
  localStorage.removeItem("weatherlab_access_token");
  localStorage.removeItem("weatherlab_refresh_token");
  localStorage.removeItem("weatherlab_user");
}

export async function login(email: string, password: string) {
  const res = await fetch(`${API_BASE}/users/login`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ email, password }),
  });
  const data = await parseJson<UserItemResponse>(res);
  if (!res.ok || !data || data.ok !== 1 || !data.item) {
    throw new Error(getMessage(data, "로그인에 실패했습니다."));
  }
  saveAuth(data);
  return data;
}

export async function signup(payload: {
  email: string;
  password: string;
  name: string;
  phone?: string;
  address?: string;
}) {
  const res = await fetch(`${API_BASE}/users`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload),
  });
  const data = await parseJson<UserItemResponse>(res);
  if (!res.ok || !data || data.ok !== 1) {
    throw new Error(getMessage(data, "회원가입에 실패했습니다."));
  }
  return data;
}

export async function sendPasswordResetCode(email: string) {
  const res = await fetch(`${API_BASE}/users/password/reset-code`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ email }),
  });
  const data = await parseJson<any>(res);
  if (!res.ok || !data || data.ok !== 1) {
    throw new Error(getMessage(data, "인증 코드 발송에 실패했습니다."));
  }
  return data;
}

export async function verifyPasswordResetCode(email: string, code: string) {
  const res = await fetch(`${API_BASE}/users/password/verify-code`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ email, code }),
  });
  const data = await parseJson<any>(res);
  if (!res.ok || !data || data.ok !== 1) {
    throw new Error(getMessage(data, "인증 코드 확인에 실패했습니다."));
  }
  return data as { ok: number; resetToken: string };
}

export async function resetPassword(email: string, resetToken: string, newPassword: string) {
  const res = await fetch(`${API_BASE}/users/password/reset`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ email, resetToken, newPassword }),
  });
  const data = await parseJson<any>(res);
  if (!res.ok || !data || data.ok !== 1) {
    throw new Error(getMessage(data, "비밀번호 재설정에 실패했습니다."));
  }
  return data;
}

export async function loginWithGoogle(credential: string) {
  const res = await fetch(`${API_BASE}/users/login/google`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ credential }),
  });
  const data = await parseJson<UserItemResponse>(res);
  if (!res.ok || !data || data.ok !== 1 || !data.item) {
    throw new Error(getMessage(data, "Google 로그인에 실패했습니다."));
  }
  saveAuth(data);
  return data;
}