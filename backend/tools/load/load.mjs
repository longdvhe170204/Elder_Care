// Load test for PER-01..PER-06: 60 concurrent signed-in virtual users on the isolated NFR stack.
// Each user loops over its workflow with 1-3 s think time for DURATION seconds.
import { randomUUID } from 'node:crypto';
import { writeFileSync } from 'node:fs';
import { login, call } from './api.mjs';

const DURATION = Number(process.argv[2] || 300) * 1000;
const USERS = 60;
const day = new Date().toISOString().slice(0, 10);
const dayRange = `from=${day}T00:00:00Z&to=${day}T23:59:59Z`;
const stats = {};
const errors = {};

async function timed(name, session, method, path, body, headers) {
  const t = performance.now();
  let status = 0;
  let code = '';
  try {
    const r = await call(session, method, path, body, headers);
    status = r.status;
    code = r.body?.errorCode || '';
  } catch (e) {
    code = e.cause?.code || e.message;
  }
  (stats[name] ||= []).push(performance.now() - t);
  if (status < 200 || status >= 300) {
    const k = `${name} ${status} ${code}`;
    errors[k] = (errors[k] || 0) + 1;
  }
}

const sessions = async (username, n) => {
  const out = [];
  for (let i = 0; i < n; i++) {
    const s = await login(username);
    if (!s.token) throw new Error(`login ${username} ${s.status}`);
    out.push(s);
  }
  return out;
};
const pick = (a) => a[Math.floor(Math.random() * a.length)];
const planned = [9001, 9002, 9003, 9004, 9005, 9006, 9007, 9008, 9009, 9010, 9021, 9022, 9101, 9102, 9103, 9104, 9105, 9106, 9107, 9108];

// The demo has fewer than 60 accounts, so each account holds several sessions on different devices.
const office = await sessions('demo.hanhchinh', 20);
const doctor = await sessions('demo.bacsi', 15);
const nurse = await sessions('demo.dieuduong', 25);

const assigned = [];
for (const id of planned) {
  if ((await call(nurse[0], 'GET', `/residents/${id}/vital-signs`)).status === 200) assigned.push(id);
}
if (!assigned.length) throw new Error('nurse has no assigned resident');

const flows = [
  ...office.map((s) => async () => {
    await timed('PER-02 resident search', s, 'GET', `/residents?q=${encodeURIComponent(pick(['Kiểm', 'Thị', 'Văn', 'NCT-2026', 'Thử 1']))}`);
  }),
  ...doctor.map((s) => async () => {
    await timed('PER-03 care plan retrieval', s, 'GET', `/residents/${pick(planned)}/care-plans`);
  }),
  ...nurse.map((s) => async () => {
    const id = pick(assigned);
    await timed('PER-04 medication schedule', s, 'GET', `/residents/${id}/medication-schedule?${dayRange}`);
    await timed('PER-05 vital sign submission', s, 'POST', `/residents/${id}/vital-signs`,
      { indicatorId: 75, values: { VALUE: 70 + Math.floor(Math.random() * 15) } }, { 'Idempotency-Key': randomUUID() });
    await timed('PER-06 work handover load', s, 'GET', '/personal-handovers');
    await timed('PER-06 work handover shifts', s, 'GET', '/me/shifts');
  }),
];

const end = Date.now() + DURATION;
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
await Promise.all(flows.slice(0, USERS).map(async (flow) => {
  await sleep(Math.random() * 3000);
  while (Date.now() < end) {
    await flow();
    await sleep(1000 + Math.random() * 2000);
  }
}));

const pct = (a, p) => a[Math.min(a.length - 1, Math.ceil((p / 100) * a.length) - 1)];
const summary = Object.fromEntries(Object.entries(stats).sort().map(([k, a]) => {
  a.sort((x, y) => x - y);
  return [k, { requests: a.length, p50: Math.round(pct(a, 50)), p95: Math.round(pct(a, 95)), p99: Math.round(pct(a, 99)), max: Math.round(a[a.length - 1]) }];
}));
const total = Object.values(stats).reduce((n, a) => n + a.length, 0);
const result = { users: flows.length, durationSeconds: DURATION / 1000, assignedResidents: assigned.length, total, errors, summary };
writeFileSync(new URL('./load-result.json', import.meta.url), JSON.stringify(result, null, 2));
console.log(JSON.stringify(result, null, 2));
