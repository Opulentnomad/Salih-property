/**
 * YAWMAK v3 feature tests (Playwright, headless Chromium).
 * Usage:  python3 -m http.server 8765   (from the repo root)
 *         node tests/features.js
 */
const { chromium } = require('playwright');
const fs = require('fs'); const os = require('os'); const path = require('path');
const OUT = (process.env.OUT_DIR || path.join(os.tmpdir(), 'yawmak-test')) + path.sep; fs.mkdirSync(OUT, { recursive: true });
const BASE = process.env.BASE_URL || 'http://localhost:8765'; const URL = BASE + '/index.html';
const results = [];
const check = (name, ok, info = '') => { results.push({ name, ok: !!ok, info }); console.log((ok ? 'PASS ' : 'FAIL ') + name + (info ? '  — ' + info : '')); };
const settle = (p, ms = 200) => p.waitForTimeout(ms);
const ev = (p, fn, a) => p.evaluate(fn, a);

async function fresh(browser, opts = {}) {
  const ctx = await browser.newContext({ viewport: { width: 1360, height: 900 }, acceptDownloads: true, timezoneId: 'Asia/Riyadh', ...opts });
  await ctx.route(/^https?:\/\/(?!localhost)/, (r) => r.abort());
  const page = await ctx.newPage(); page._errors = [];
  page.on('pageerror', (e) => page._errors.push(e.message));
  page.on('console', (m) => { if (m.type() === 'error' && !/net::|Failed to load resource/.test(m.text())) page._errors.push(m.text()); });
  page.on('dialog', (d) => d.accept());
  await page.goto(URL); await page.waitForSelector('#app:not([hidden])');
  return { ctx, page };
}

(async () => {
  const browser = await chromium.launch();
  const { ctx, page } = await fresh(browser);
  await page.click('[data-close-all]'); await settle(page, 400);
  const today = await ev(page, () => YAWMAK.Dates.today());

  /* 6. Smart quick-add parsing */
  const qp = await ev(page, () => {
    const Q = QuickParse, D = YAWMAK.Dates, t = D.today();
    const a = Q.parse('اتصل بالمحاسب غداً ٣٠د #العمل !');
    const work = YAWMAK.AreaService.list().find((x) => x.name === 'العمل').id;
    return {
      a: a.title === 'اتصل بالمحاسب' && a.fields.plannedDate === D.add(t, 1) && a.fields.estimate === 30 && a.fields.areaId === work && a.fields.importance === 'high',
      keepsInnerWords: Q.parse('مراجعة اليوم مع الفريق').title === 'مراجعة اليوم مع الفريق',
      hour: Q.parse('قراءة ساعة').fields.estimate === 60 && Q.parse('قراءة ساعة').title === 'قراءة',
      half: Q.parse('مشي نص ساعة').fields.estimate === 30,
      due: Q.parse('تسليم التقرير قبل الخميس').fields.dueDate !== undefined && Q.parse('تسليم التقرير قبل الخميس').title === 'تسليم التقرير',
      arabicDigitsKept: Q.parse('مهمة رقم ٣').title === 'مهمة رقم ٣',
      twoHours: Q.parse('كتابة 2 ساعة').fields.estimate === 120,
      plain: Q.parse('شراء حليب').chips.length === 0,
    };
  });
  check('Quick-add parser: date, duration, #area, ! importance', qp.a);
  check('Quick-add parser keeps date words inside titles, Arabic digits intact', qp.keepsInnerWords && qp.arabicDigitsKept && qp.plain);
  check('Quick-add parser: ساعة / نص ساعة / 2 ساعة / قبل الخميس', qp.hour && qp.half && qp.twoHours && qp.due, JSON.stringify(qp));
  await ev(page, () => location.hash = '#/tasks'); await settle(page);
  await page.fill('#quickTask', 'تجهيز العرض غدا 45د !'); await settle(page, 150);
  const previewShown = await page.isVisible('.qa-preview');
  await page.press('#quickTask', 'Enter'); await settle(page, 400);
  const qt = await ev(page, () => YAWMAK.TaskService.all().find((t) => t.title === 'تجهيز العرض'));
  check('Quick-add UI shows live preview and creates parsed task', previewShown && qt && qt.estimate === 45 && qt.importance === 'high' && qt.status === 'planned' && !(await page.isVisible('.qa-preview')));

  /* 4. Recurring tasks */
  const rec = await ev(page, async () => {
    const R = RecurrenceService, D = YAWMAK.Dates, t = D.today();
    const m = (r, d) => R.matches(R.normalize(r), d);
    const rules = {
      daily2: m({ title: 'x', freq: 'daily', interval: 2, startDate: '2026-01-01' }, '2026-01-03') && !m({ title: 'x', freq: 'daily', interval: 2, startDate: '2026-01-01' }, '2026-01-04'),
      weekly: m({ title: 'x', freq: 'weekly', days: [0, 2], startDate: '2026-12-01' }, '2026-12-20') && !m({ title: 'x', freq: 'weekly', days: [0, 2], startDate: '2026-12-01' }, '2026-12-21'),
      monthEnd: m({ title: 'x', freq: 'monthly', monthDay: 31, startDate: '2026-01-31' }, '2026-02-28') && !m({ title: 'x', freq: 'monthly', monthDay: 31, startDate: '2026-01-31' }, '2026-02-27'),
      endDate: !m({ title: 'x', freq: 'daily', startDate: '2026-01-01', endDate: '2026-01-05' }, '2026-01-06'),
    };
    const r = await R.save({ title: 'مشي يومي', freq: 'daily', interval: 1, startDate: D.add(t, -10), estimate: 30 });
    const n1 = await R.generate(); const n2 = await R.generate();
    const inst = YAWMAK.TaskService.all().filter((x) => x.recurrenceId === r.id);
    await YAWMAK.TaskService.remove(inst[0].id);
    const n3 = await R.generate();
    return { rules, n1, n2, n3, count: inst.length, planned: inst[0]?.plannedDate === t, after: YAWMAK.TaskService.all().filter((x) => x.recurrenceId === r.id).length };
  });
  check('Recurrence rules: every 2 days, weekdays, month-end clamp, end date', Object.values(rec.rules).every(Boolean), JSON.stringify(rec.rules));
  check("Recurring: creates exactly one instance for today, no back-fill, idempotent", rec.n1 === 1 && rec.n2 === 0 && rec.count === 1 && rec.planned);
  check('Recurring: a deleted instance is not re-created the same day', rec.n3 === 0 && rec.after === 0);
  await page.click('[data-act=tasks-tab][data-tab=recurring]'); await settle(page, 300);
  check('Recurring tab lists rules with schedule description', await page.isVisible('text=مشي يومي') && await page.isVisible('text=التالي'));
  await page.click('[data-act=recur-new]'); await settle(page);
  await page.fill('#f-title', 'مراجعة الميزانية'); await page.selectOption('#f-freq', 'monthly'); await settle(page, 100);
  check('Recurring form shows month-day field only for monthly', await page.isVisible('#f-monthDay') && !(await page.isVisible('input[name=rdays]')));
  await page.click('.modal-f .btn-primary'); await settle(page, 300);
  check('Recurring rule saved from form', await ev(page, () => RecurrenceService.list().some((r) => r.title === 'مراجعة الميزانية' && r.freq === 'monthly')));
  await page.click('[data-act=tasks-tab][data-tab=active]'); await settle(page, 200);

  /* 5. Subtasks */
  await page.click('h1'); await page.keyboard.press('n'); await settle(page);
  await page.fill('#f-title', 'تحضير الرحلة');
  for (const s of ['حجز الفندق', 'تجهيز الحقيبة', 'شراء التذاكر']) { await page.fill('[data-subnew]', s); await page.press('[data-subnew]', 'Enter'); }
  await page.selectOption('#f-status', 'planned');
  await page.click('.modal-f .btn-primary'); await settle(page, 300);
  const st = await ev(page, () => YAWMAK.TaskService.all().find((t) => t.title === 'تحضير الرحلة'));
  check('Subtasks added in task form (Enter does not submit the form)', st && st.subtasks.length === 3 && st.subtasks.every((x) => !x.done));
  await ev(page, (id) => YAWMAK.PlanningService.addPriority(YAWMAK.Dates.today(), id), st.id);
  await ev(page, () => location.hash = '#/today'); await settle(page, 300);
  await page.click(`[data-act=subtask-toggle][data-id="${st.id}"] >> nth=0`); await settle(page, 300);
  const st2 = await ev(page, (id) => YAWMAK.TaskService.get(id).subtasks.filter((x) => x.done).length, st.id);
  check('Subtask toggled from Today priority card; progress chip shown', st2 === 1 && await page.isVisible('text=☑ 1/3'));
  await page.click('h1'); await page.keyboard.press('Control+z'); await settle(page, 300);
  check('Subtask toggle is undoable', (await ev(page, (id) => YAWMAK.TaskService.get(id).subtasks.filter((x) => x.done).length, st.id)) === 0);

  /* 7. Drag a task onto the timeline */
  await ev(page, async (d) => { for (const b of YAWMAK.BlockService.forDay(d)) await YAWMAK.BlockService.remove(b.id); await YAWMAK.Settings.set('todayView', 'timeline', { record: false }); }, today);
  await settle(page, 300);
  await page.dragAndDrop(`.prio[data-prio-task="${st.id}"]`, '.tl-slot[data-min="600"]'); await settle(page, 500);
  const dropped = await ev(page, (d) => YAWMAK.BlockService.forDay(d).map((b) => ({ s: b.start, t: b.taskId })), today);
  check('Drag a task from the list onto the timeline creates a linked block at that slot', dropped.length === 1 && dropped[0].s === 600 && dropped[0].t === st.id, JSON.stringify(dropped));

  /* 8. Habits */
  await ev(page, () => location.hash = '#/habits'); await settle(page);
  await page.click('[data-act=habit-new]'); await page.fill('#f-name', 'قراءة ١٠ صفحات'); await page.fill('#f-icon', '📖'); await page.click('.modal-f .btn-primary'); await settle(page, 300);
  const hid = await ev(page, () => HabitService.list()[0]?.id);
  await page.click(`.habit-cell[data-id="${hid}"][data-date="${today}"]`); await settle(page, 300);
  check('Habit created and checked in the 28-day grid', await ev(page, ([id, d]) => HabitService.done(id, d), [hid, today]));
  await ev(page, () => location.hash = '#/today'); await settle(page, 300);
  await page.click(`[data-act=habit-toggle][data-id="${hid}"]`); await settle(page, 300);
  check('Habit can be toggled from the Today card', !(await ev(page, ([id, d]) => HabitService.done(id, d), [hid, today])));
  check('Habit progress is a rate (x of last n), not a streak', await ev(page, (id) => { const r = HabitService.rate(HabitService.get(id)); return typeof r.done === 'number' && typeof r.sch === 'number'; }, hid));

  /* 9 + 10. Prayer times & Hijri */
  const pr = await ev(page, () => {
    const t = PrayerTimes.compute('2026-12-22', 21.4225, 39.8262, 'umm_al_qura', 1);
    const order = ['fajr', 'sunrise', 'dhuhr', 'asr', 'maghrib', 'isha'].every((k, i, a) => i === 0 || t[k] > t[a[i - 1]]);
    return { t, order, isha90: t.isha - t.maghrib === 90 };
  });
  const near = (v, hm, tol = 6) => { const [h, m] = hm.split(':').map(Number); return Math.abs(v - (h * 60 + m)) <= tol; };
  // reference (Umm al-Qura, Makkah, 22 Dec 2026 ≈ Fajr 05:38 · Sunrise 06:59 · Dhuhr 12:21 · Asr 15:25 · Maghrib 17:43)
  check('Prayer times (Makkah, Umm al-Qura) are in the right order and within minutes of reference', pr.order && pr.isha90 && near(pr.t.fajr, '05:38') && near(pr.t.sunrise, '06:59') && near(pr.t.dhuhr, '12:21') && near(pr.t.asr, '15:25') && near(pr.t.maghrib, '17:43'), JSON.stringify(pr.t));
  await ev(page, () => location.hash = '#/settings'); await settle(page, 300);
  await page.click('[data-act=prayer-city][data-lat="21.4225"]'); await settle(page, 300);
  await page.check('[data-setting=showHijri]'); await settle(page, 300);
  await ev(page, () => location.hash = '#/today'); await settle(page, 300);
  const hijri = await ev(page, () => Fmt.hijri('2026-12-22'));
  check('Prayer card + timeline markers shown on Today', await page.isVisible('text=مواقيت الصلاة') && (await page.$$('.tl-prayer')).length >= 4);
  check('Hijri date shown (Umm al-Qura calendar)', /1448/.test(hijri) && await page.isVisible(`text=${hijri.split(' ')[1] || hijri}`), hijri);

  /* 11. Journal + on this day */
  await ev(page, async (d) => { const ly = (Number(d.slice(0, 4)) - 1) + d.slice(4); await YAWMAK.PlanningService.saveDay(ly, { journal: 'يوم جميل قبل سنة' }); }, today);
  await settle(page, 300);
  await page.fill('#dayJournal', 'سطر اليوم للاختبار'); await page.click('h1'); await settle(page, 300);
  check('Journal line autosaves', (await ev(page, (d) => YAWMAK.PlanningService.day(d).journal, today)) === 'سطر اليوم للاختبار');
  check('"On this day" shows last year\'s line', await page.isVisible('text=يوم جميل قبل سنة'));

  /* 12. Templates */
  const tpl = await ev(page, async (d) => {
    const T = TemplateService, B = YAWMAK.BlockService;
    for (const b of B.forDay(d)) await B.remove(b.id);
    await B.save({ date: d, start: 540, end: 600, title: 'موجود' });
    const r = await T.applyRoutine('builtin-routine-morning', d);
    const routineOk = r.added === 3 && r.conflicts.length === 1;
    const saved = await T.save('routine', 'روتيني', T.routineFromDay(d));
    const wk = YAWMAK.Dates.add(YAWMAK.Dates.weekStart(), 14);
    const addedW = await T.applyWeek('builtin-week-balanced', wk);
    const w = YAWMAK.PlanningService.week(wk);
    const p = await T.createProject('builtin-project-launch', 'موقعي الجديد', { startDate: '2027-01-01' });
    const ms = YAWMAK.ProjectService.milestones(p.id);
    const projT = await T.save('project', 'نسخة', T.projectFromProject(p.id));
    return { routineOk, saved: !!saved.id && saved.payload.blocks.length === 4, weekOk: addedW === 3 && w.outcomes.length === 3 && w.capacity.total === 35, projOk: ms.length === 3 && ms[0].targetDate === '2027-01-08' && YAWMAK.ProjectService.tasks(p.id).length === 6, roundTrip: projT.payload.milestones.length === 3 && projT.payload.milestones[0].offset === 7 };
  }, today);
  check('Routine template adds blocks and skips conflicting ones', tpl.routineOk && tpl.saved);
  check('Week template fills empty outcomes, commitments and capacity', tpl.weekOk);
  check('Project template creates milestones (dated from start) and tasks; project→template round trip', tpl.projOk && tpl.roundTrip, JSON.stringify(tpl));

  /* 13. Trash (survives reload) */
  const trashTask = await ev(page, async (d) => { const t = await YAWMAK.TaskService.create({ title: 'مهمة للمحذوفات', status: 'planned', plannedDate: d }); const P = YAWMAK.PlanningService; for (let i = 0; i < 3; i++) if (P.priorities(d)[i]) await P.clearPriority(d, i, { toBacklog: false }); await P.setPriority(d, 1, t.id); return t.id; }, today);
  await ev(page, (id) => YAWMAK.History.run('حذف مهمة', () => YAWMAK.TaskService.remove(id)), trashTask); await settle(page, 300);
  check('Deleting creates a trash entry', await ev(page, () => Trash.list().some((e) => e.title.includes('مهمة للمحذوفات'))));
  await ev(page, () => YAWMAK.History.undo()); await settle(page, 300);
  check('Undoing a delete removes its trash entry', !(await ev(page, () => Trash.list().some((e) => e.title.includes('مهمة للمحذوفات')))));
  await ev(page, (id) => YAWMAK.History.run('حذف مهمة', () => YAWMAK.TaskService.remove(id)), trashTask); await settle(page, 300);
  await page.reload(); await page.waitForSelector('#app:not([hidden])');
  await ev(page, () => location.hash = '#/trash'); await settle(page, 300);
  await page.click('[data-act=trash-restore] >> nth=0'); await settle(page, 500);
  const restored = await ev(page, ([id, d]) => ({ t: !!YAWMAK.TaskService.get(id), slot: YAWMAK.PlanningService.priorities(d)[1] === id }), [trashTask, today]);
  check('Restore from trash after reload brings the task back and re-links its priority slot', restored.t && restored.slot, JSON.stringify(restored));
  const purged = await ev(page, async () => { await YAWMAK.DB.put('trash', { id: 'old-entry', label: 'x', title: 'قديم', deletedAt: new Date(Date.now() - 31 * 864e5).toISOString(), records: [], relinks: [], counts: {} }, { record: false }); return Trash.purgeOld(); });
  check('Trash entries older than 30 days are purged', purged === 1 && !(await ev(page, () => !!YAWMAK.DB.get('trash', 'old-entry'))));
  check('Trash is excluded from JSON backups', await ev(page, () => !('trash' in YAWMAK.BackupService.snapshot().data)));

  /* 14. ICS export */
  const ics = await ev(page, async (d) => {
    await YAWMAK.BlockService.save({ date: d, start: 13 * 60, end: 14 * 60, title: 'اجتماع, مهم; جداً مع فريق التصميم والتطوير وإدارة المنتج لمناقشة خطة الربع القادم', type: 'fixed' });
    await YAWMAK.TaskService.create({ title: 'تسليم', dueDate: YAWMAK.Dates.add(d, 3) });
    return IcsExport.build({ days: 30 }).text;
  }, today);
  const lines = ics.split('\r\n');
  const okFold = lines.every((l) => Buffer.byteLength(l, 'utf8') <= 75);
  const unfolded = ics.replace(/\r\n /g, '');
  check('ICS: valid VCALENDAR with events, RFC escaping and 75-octet folding', ics.startsWith('BEGIN:VCALENDAR') && ics.trim().endsWith('END:VCALENDAR') && okFold && /DTSTART:\d{8}T130000/.test(unfolded) && unfolded.includes('اجتماع\\, مهم\\; جداً') && /DTSTART;VALUE=DATE:\d{8}/.test(unfolded));
  await ev(page, () => location.hash = '#/settings'); await settle(page, 300);
  await page.click('[data-act=ics-export]'); await settle(page);
  const [dl] = await Promise.all([page.waitForEvent('download'), page.click('.modal-f .btn-primary')]);
  check('ICS download from Settings', /\.ics$/.test(dl.suggestedFilename()));

  /* 3. Encrypted sync */
  const cr = await ev(page, async () => {
    const enc = await CryptoBackup.encrypt({ hello: 'عالم' }, 'secret-pass-1');
    const txt = JSON.stringify(enc);
    const ok = JSON.parse(await CryptoBackup.decrypt(txt, 'secret-pass-1')).hello === 'عالم';
    let wrong = false; try { await CryptoBackup.decrypt(txt, 'bad-password'); } catch (e) { wrong = /غير صحيحة/.test(e.message); }
    return { ok, wrong, noPlain: !txt.includes('عالم'), alg: enc.kdf === 'PBKDF2-SHA256' && enc.iterations >= 100000 };
  });
  check('Encrypted sync file: AES-GCM round trip, wrong password rejected, no plaintext', cr.ok && cr.wrong && cr.noPlain && cr.alg);
  // build a sync file where one task is newer and one is older than local
  const syncFile = await ev(page, async () => {
    const snap = JSON.parse(JSON.stringify(YAWMAK.BackupService.snapshot())); // real exports are serialised too
    const T = YAWMAK.TaskService.all();
    const a = snap.data.tasks.find((t) => t.id === T[0].id), b = snap.data.tasks.find((t) => t.id === T[1].id);
    a.title = 'أحدث من الجهاز الآخر'; a.updatedAt = new Date(Date.now() + 60000).toISOString();
    b.title = 'أقدم من الجهاز الآخر'; b.updatedAt = '2000-01-01T00:00:00.000Z';
    snap.data.tasks.push({ ...a, id: 'from-other-device', title: 'مهمة جديدة من الجهاز الآخر' });
    return { text: JSON.stringify(await CryptoBackup.encrypt(snap, 'sync-pass-123')), ids: [T[0].id, T[1].id], oldTitle: T[1].title };
  });
  fs.writeFileSync(OUT + 'sync.yawmak.json', syncFile.text);
  await page.setInputFiles('#importFile', OUT + 'sync.yawmak.json'); await settle(page, 300);
  check('Encrypted import asks for the password', await page.isVisible('.modal:has-text("ملف مشفّر")'));
  await page.fill('#f-pw', 'wrong-password'); await page.click('.modal-f .btn-primary'); await settle(page, 1200);
  check('Wrong password shows an error inside the dialog', await page.isVisible('[data-err]:has-text("غير صحيحة")'));
  await page.fill('#f-pw', 'sync-pass-123'); await page.click('.modal-f .btn-primary'); await settle(page, 1500);
  await page.check('input[name=mode][value=merge-newer]'); await page.click('#modalRoot .overlay:last-child [data-ok]'); await settle(page, 300);
  await page.click('#modalRoot .overlay:last-child [data-ok]'); await settle(page, 700);
  const merged = await ev(page, (ids) => ({ a: YAWMAK.TaskService.get(ids[0]).title, b: YAWMAK.TaskService.get(ids[1]).title, n: !!YAWMAK.TaskService.get('from-other-device') }), syncFile.ids);
  check('Sync "newer wins": newer record taken, older ignored, new record added', merged.a === 'أحدث من الجهاز الآخر' && merged.b === syncFile.oldTitle && merged.n, JSON.stringify(merged));

  /* 1. Auto backup to a folder (File System Access API, mocked directory handle) */
  const ab = await ev(page, async () => {
    const files = new Map(); for (let i = 1; i <= 16; i++) files.set(`yawmak-auto-2026-01-${String(i).padStart(2, '0')}.json`, '{}');
    files.set('other.txt', 'keep me');
    const handle = {
      async getFileHandle(name) { return { async createWritable() { let buf = ''; return { async write(d) { buf += d; }, async close() { files.set(name, buf); } }; } }; },
      async *entries() { for (const k of [...files.keys()]) yield [k, { kind: 'file' }]; },
      async removeEntry(n) { files.delete(n); },
      async queryPermission() { return 'granted'; },
    };
    AutoBackup.handle = handle; AutoBackup.status = 'ok';
    const ok = await AutoBackup.run();
    await new Promise((r) => setTimeout(r, 50));
    const todays = files.get(`yawmak-auto-${YAWMAK.Dates.today()}.json`);
    const autos = [...files.keys()].filter((k) => k.startsWith('yawmak-auto-'));
    await Meta.set('probe', { a: 1 }); const metaOk = (await Meta.get('probe')).a === 1; await Meta.del('probe');
    return { ok, wrote: !!todays && JSON.parse(todays).format === 'yawmak-backup', kept: autos.length, other: files.has('other.txt'), stamp: !!YAWMAK.Settings.get('autoBackupAt'), metaOk };
  });
  check('Auto-backup writes today\'s full JSON, keeps newest 14, leaves other files alone', ab.ok && ab.wrote && ab.kept === 14 && ab.other && ab.stamp, JSON.stringify(ab));
  check('Raw meta store (for the folder handle) works outside backups/undo', ab.metaOk);

  check('No JS errors (feature run)', page._errors.length === 0, page._errors.slice(0, 5).join(' | '));
  await page.screenshot({ path: OUT + 'features-today.png' });
  await ctx.close();

  /* 2. PWA: service worker + offline reload */
  {
    const ctx2 = await browser.newContext({ viewport: { width: 400, height: 800 } });
    await ctx2.route(/^https?:\/\/(?!localhost)/, (r) => r.abort());
    const p = await ctx2.newPage(); const errs = []; p.on('pageerror', (e) => errs.push(e.message));
    await p.goto(URL); await p.waitForSelector('#app:not([hidden])');
    await p.evaluate(() => navigator.serviceWorker.ready); await p.waitForTimeout(800);
    const swOk = await p.evaluate(async () => !!(await navigator.serviceWorker.getRegistration()) && (await caches.keys()).some((k) => k.startsWith('yawmak')));
    const manifest = await p.evaluate(async () => (await fetch('manifest.webmanifest')).json());
    await ctx2.setOffline(true);
    await p.reload(); await p.waitForSelector('#app:not([hidden])', { timeout: 10000 }).catch(() => {});
    const offlineOk = await p.evaluate(() => !!document.querySelector('#app:not([hidden])') && typeof YAWMAK === 'object');
    check('PWA: service worker registered and app shell cached', swOk);
    check('PWA: manifest valid (Arabic, RTL, standalone, icons)', manifest.dir === 'rtl' && manifest.display === 'standalone' && manifest.icons.some((i) => i.sizes === '512x512'));
    check('PWA: app loads with the network fully offline', offlineOk);
    check('No JS errors (PWA run)', errs.length === 0, errs.join(' | '));
    await ctx2.close();
  }

  /* migration of existing v2 data */
  {
    const ctx3 = await browser.newContext(); await ctx3.route(/^https?:\/\/(?!localhost)/, (r) => r.abort());
    const p = await ctx3.newPage(); await p.goto(BASE + '/README.md');
    await p.evaluate(() => new Promise((res, rej) => {
      const r = indexedDB.open('yawmak', 2);
      r.onupgradeneeded = () => { const db = r.result;
        for (const n of ['lifeAreas', 'visions', 'goals', 'projects', 'milestones', 'tasks', 'timeBlocks', 'focusSessions', 'energyLogs']) db.createObjectStore(n, { keyPath: 'id' });
        db.createObjectStore('dailyPlans', { keyPath: 'date' }); db.createObjectStore('weeklyPlans', { keyPath: 'weekKey' }); db.createObjectStore('dailyReviews', { keyPath: 'date' }); db.createObjectStore('weeklyReviews', { keyPath: 'weekKey' }); db.createObjectStore('monthlyReviews', { keyPath: 'monthKey' }); db.createObjectStore('settings', { keyPath: 'key' });
        r.transaction.objectStore('tasks').put({ id: 'v2-task', title: 'من الإصدار الثاني', status: 'backlog', createdAt: new Date().toISOString() });
        r.transaction.objectStore('settings').put({ key: 'onboarded', value: true });
      };
      r.onsuccess = () => { r.result.close(); res(); }; r.onerror = () => rej(r.error);
    }));
    await p.goto(URL); await p.waitForSelector('#app:not([hidden])');
    const m = await p.evaluate(() => ({ v: YAWMAK.DB.db.version, stores: [...YAWMAK.DB.db.objectStoreNames], t: YAWMAK.TaskService.get('v2-task')?.title }));
    check('Migration v2→v3 keeps data and adds the new stores', m.v === 3 && ['recurrences', 'habits', 'habitLogs', 'templates', 'trash', 'meta'].every((s) => m.stores.includes(s)) && m.t === 'من الإصدار الثاني', JSON.stringify(m));
    await ctx3.close();
  }

  await browser.close();
  const failed = results.filter((r) => !r.ok);
  console.log(`\n${results.length - failed.length}/${results.length} passed`);
  fs.writeFileSync(OUT + 'features-results.json', JSON.stringify(results, null, 2));
  process.exit(failed.length ? 1 : 0);
})().catch((e) => { console.error('TEST CRASH', e); process.exit(1); });
