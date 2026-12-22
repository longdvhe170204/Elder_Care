// Client for the isolated NFR demo stack only (localhost:8091).
import { randomUUID } from 'node:crypto';

export const BASE = process.env.NFR_BASE_URL || 'http://localhost:8091/api/v1';
const PASSWORD = process.env.DEMO_PASSWORD; // mat khau tai khoan demo (Report 5.0), dat qua bien moi truong
if (!PASSWORD) throw new Error('Dat bien moi truong DEMO_PASSWORD');

export async function login(username, password = PASSWORD, deviceId = randomUUID()) {
  const r = await fetch(`${BASE}/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'X-Device-Id': deviceId },
    body: JSON.stringify({ username, password, channel: 'MOBILE_APP' }),
  });
  const body = await r.json().catch(() => ({}));
  return { status: r.status, body, token: body.token, deviceId };
}

export async function call(session, method, path, body, headers = {}) {
  const h = { ...headers };
  if (session) {
    h.Authorization = `Bearer ${session.token}`;
    h['X-Device-Id'] = session.deviceId;
  }
  if (body !== undefined) h['Content-Type'] = 'application/json';
  const r = await fetch(`${BASE}${path}`, { method, headers: h, body: body === undefined ? undefined : JSON.stringify(body) });
  const text = await r.text();
  let json;
  try {
    json = JSON.parse(text);
  } catch {
    json = text;
  }
  return { status: r.status, body: json, text, headers: r.headers };
}
