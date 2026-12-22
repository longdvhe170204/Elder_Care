// PER-05: care result submission under a 60-user mix, measured after the scheduler backlog has settled.
import { execSync } from 'node:child_process';
import { randomUUID } from 'node:crypto';
import { writeFileSync } from 'node:fs';
import { login, call } from './api.mjs';
const sql = (q) => execSync('bash q.sh', { input: q, cwd: new URL('.', import.meta.url) }).toString().trim().split('\n').slice(1).map((l) => l.split('\t'));
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const cpu = () => parseFloat(execSync('docker stats --no-stream --format "{{.CPUPerc}}" eldercare-nfr-mysql-1').toString());
const times = [], codes = {}, reads = [], slots = [];
const pct = (a, p) => a[Math.min(a.length - 1, Math.ceil((p / 100) * a.length) - 1)];
const stat = (a) => { const s = [...a].sort((x, y) => x - y); return { n: s.length, p50: Math.round(pct(s, 50)), p95: Math.round(pct(s, 95)), max: Math.round(s.at(-1)) }; };
const planned = [9001, 9002, 9003, 9004, 9005, 9101, 9102, 9105];
const key = () => ({ 'Idempotency-Key': randomUUID() });
const all = [];
for (let d = 3; d <= 12; d++) for (const h of ['07:00', '08:30', '11:00', '14:00', '15:00', '17:00']) all.push([`2027-01-${String(d).padStart(2, '0')}`, h]);
for (const [day, hm] of all) {
  if (times.length >= 120) break;
  const ql = await login('demo.quanly');
  await call(ql, 'POST', '/testing/clock', { setTo: new Date(`${day}T${hm}:00+07:00`).toISOString() }, key());
  await sleep(65000);
  let quiet = 0;
  for (let i = 0; i < 60 && quiet < 2; i++) { quiet = cpu() < 30 ? quiet + 1 : 0; await sleep(3000); }
  const rows = sql(`select t.id, a.username from care_task t join account a on a.staff_id=t.performer_id where t.planned_at='${day} ${hm}:00' and t.status='DUE';`);
  if (!rows.length) { codes.noDue = (codes.noDue || 0) + 1; continue; }
  const staff = [];
  for (const [id, u] of rows) staff.push([id, await login(u)]);
  const sessions = async (u, n) => { const o = []; for (let i = 0; i < n; i++) o.push(await login(u)); return o; };
  const office = await sessions('demo.quanly', 20), doctor = await sessions('demo.bacsi', 15), nurse = await sessions('demo.dieuduong', 25 - rows.length);
  let busy = true;
  const loop = (s, path) => (async () => {
    await sleep(Math.random() * 3000);
    while (busy) {
      const t = performance.now();
      const r = await call(s, 'GET', path());
      reads.push(performance.now() - t);
      if (r.status !== 200) codes[`read ${r.status}`] = (codes[`read ${r.status}`] || 0) + 1;
      await sleep(1000 + Math.random() * 2000);
    }
  })();
  const loops = [
    ...office.map((s) => loop(s, () => '/residents?q=Th')),
    ...doctor.map((s) => loop(s, () => `/residents/${planned[Math.floor(Math.random() * planned.length)]}/care-plans`)),
    ...nurse.map((s) => loop(s, () => '/me/shifts')),
  ];
  await sleep(5000);
  const batch = [];
  await Promise.all(staff.map(async ([id, s]) => {
    await sleep(Math.random() * 20000);
    const t = performance.now();
    const r = await call(s, 'POST', `/care-tasks/${id}/record`, {}, key());
    const k = `${r.status} ${r.status >= 300 ? r.body.errorCode : ''}`;
    codes[k] = (codes[k] || 0) + 1;
    if (r.status === 200) { times.push(performance.now() - t); batch.push(Math.round(performance.now() - t)); }
  }));
  busy = false;
  await Promise.all(loops);
  slots.push({ day, hm, batch });
  const out = { record: stat(times), reads: stat(reads), codes, slots };
  writeFileSync(new URL('./p5care.json', import.meta.url), JSON.stringify(out));
  console.log(day, hm, JSON.stringify(batch), JSON.stringify(out.record));
}
console.log('DONE', JSON.stringify({ record: stat(times), reads: stat(reads), codes }));
