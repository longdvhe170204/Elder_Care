// Đo thời gian nhà cung cấp phản hồi (TC-PERF-008, PER-08): gửi đúng loại yêu cầu mà backend gửi, đo từ lúc gửi tới lúc nhận phản hồi.
// Dùng: node perf08.mjs fcm|sms [số lần]. Khóa lấy từ biến môi trường, không in ra.
import crypto from 'node:crypto';
import fs from 'node:fs';

const mode = process.argv[2];
const N = Number(process.argv[3] || 20);

function p95(a) {
  const s = [...a].sort((x, y) => x - y);
  return s[Math.ceil(0.95 * s.length) - 1];
}
function summary(label, times, codes) {
  const avg = times.reduce((x, y) => x + y, 0) / times.length;
  console.log(JSON.stringify({
    label, n: times.length, min_ms: Math.round(Math.min(...times)), avg_ms: Math.round(avg),
    p95_ms: Math.round(p95(times)), max_ms: Math.round(Math.max(...times)), codes,
    all_ms: times.map(Math.round),
  }));
}

async function fcm() {
  const sa = JSON.parse(fs.readFileSync(process.env.FIREBASE_CREDENTIALS, 'utf8'));
  const token = process.env.FCM_TOKEN;
  const b64 = (o) => Buffer.from(JSON.stringify(o)).toString('base64url');
  const now = Math.floor(Date.now() / 1000);
  const head = b64({ alg: 'RS256', typ: 'JWT' });
  const claim = b64({
    iss: sa.client_email, scope: 'https://www.googleapis.com/auth/firebase.messaging',
    aud: 'https://oauth2.googleapis.com/token', iat: now, exp: now + 3000,
  });
  const sig = crypto.sign('RSA-SHA256', Buffer.from(`${head}.${claim}`), sa.private_key).toString('base64url');
  const tr = await fetch('https://oauth2.googleapis.com/token', {
    method: 'POST', headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body: new URLSearchParams({ grant_type: 'urn:ietf:params:oauth:grant-type:jwt-bearer', assertion: `${head}.${claim}.${sig}` }),
  });
  const access = (await tr.json()).access_token;
  if (!access) throw new Error('không lấy được access token');
  const times = [], codes = {};
  for (let i = 1; i <= N; i++) {
    const body = {
      message: {
        token,
        notification: { title: process.env.TITLE || 'Do PER-08', body: process.env.BODY || `Thu nghiem ${i}/${N}` },
        data: { test: 'per08' },
        android: { priority: 'HIGH', notification: { channel_id: 'urgent' } },
        apns: { headers: { 'apns-priority': '10' }, payload: { aps: {} } },
      },
    };
    const t0 = performance.now();
    const r = await fetch(`https://fcm.googleapis.com/v1/projects/${sa.project_id}/messages:send`, {
      method: 'POST', headers: { Authorization: `Bearer ${access}`, 'Content-Type': 'application/json' },
      body: JSON.stringify(body),
    });
    await r.text();
    times.push(performance.now() - t0);
    codes[r.status] = (codes[r.status] || 0) + 1;
  }
  summary('FCM', times, codes);
}

async function sms() {
  const url = `${process.env.ESMS_BASE_URL || 'https://rest.esms.vn'}/MainService.svc/json/SendMultipleMessage_V4_post_json/`;
  const times = [], codes = {};
  for (let i = 1; i <= N; i++) {
    const body = {
      ApiKey: process.env.ESMS_API_KEY, SecretKey: process.env.ESMS_SECRET_KEY, Phone: process.env.PHONE,
      Content: `Do PER-08 lan ${i}`, Brandname: process.env.ESMS_BRANDNAME, SmsType: '2', IsUnicode: '0',
      Sandbox: process.env.ESMS_SANDBOX === 'true' ? '1' : '0',
    };
    const t0 = performance.now();
    const r = await fetch(url, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) });
    const txt = await r.text();
    times.push(performance.now() - t0);
    let code = `HTTP_${r.status}`;
    try { code = `${r.status}/CodeResult=${JSON.parse(txt).CodeResult}`; } catch { /* giữ HTTP */ }
    codes[code] = (codes[code] || 0) + 1;
  }
  summary('eSMS', times, codes);
}

if (mode === 'fcm') await fcm();
else if (mode === 'sms') await sms();
else console.log('dùng: fcm | sms');
