/**
 * YAWMAK acceptance tests (Playwright, headless Chromium).
 * Usage:  python3 -m http.server 8765   (from the repo root)
 *         node tests/acceptance.js       (BASE_URL defaults to http://localhost:8765)
 * External CDN requests are blocked to verify the app works offline.
 */
const { chromium } = require('playwright');
const fs = require('fs');
const os = require('os'); const path = require('path');
const OUT = (process.env.OUT_DIR || path.join(os.tmpdir(), 'yawmak-test')) + path.sep;
fs.mkdirSync(OUT, { recursive: true });
const results = [];
const check = (name, ok, info = '') => { results.push({ name, ok: !!ok, info }); console.log((ok ? 'PASS ' : 'FAIL ') + name + (info ? '  — ' + info : '')); };
const BASE = process.env.BASE_URL || 'http://localhost:8765';
const URL = BASE + '/index.html';

async function fresh(browser, opts = {}) {
  const ctx = await browser.newContext({ viewport: { width: 1360, height: 900 }, acceptDownloads: true, ...opts });
  await ctx.route(/^https?:\/\/(?!localhost)/, r => r.abort());
  const page = await ctx.newPage();
  page._errors = [];
  page.on('pageerror', e => page._errors.push(e.message));
  page.on('console', m => { if (m.type() === 'error' && !/net::|Failed to load resource/.test(m.text())) page._errors.push(m.text()); });
  page.on('dialog', d => d.accept());
  await page.goto(URL);
  await page.waitForSelector('#app:not([hidden])');
  return { ctx, page };
}
const ev = (page, fn, arg) => page.evaluate(fn, arg);
const settle = (page, ms = 150) => page.waitForTimeout(ms);
async function skipOnboarding(page) { await page.click('[data-close-all]'); await settle(page, 300); }

(async () => {
  const browser = await chromium.launch();

  /* ---------------- migration v1 -> v2 ---------------- */
  {
    const ctx = await browser.newContext(); const page = await ctx.newPage();
    await ctx.route(/^https?:\/\/(?!localhost)/, r => r.abort());
    await page.goto(BASE + '/README.md');
    await page.evaluate(() => new Promise((res, rej) => {
      const r = indexedDB.open('yawmak', 1);
      r.onupgradeneeded = () => { const db = r.result;
        for (const n of ['lifeAreas','visions','goals','projects','milestones','tasks','timeBlocks','focusSessions','energyLogs']) { const s = db.createObjectStore(n, { keyPath: 'id' }); if (n==='milestones') s.createIndex('projectId','projectId'); if (n==='tasks') s.createIndex('status','status'); }
        db.createObjectStore('dailyPlans', { keyPath: 'date' }); db.createObjectStore('weeklyPlans', { keyPath: 'weekKey' }); db.createObjectStore('dailyReviews', { keyPath: 'date' }); db.createObjectStore('weeklyReviews', { keyPath: 'weekKey' }); db.createObjectStore('monthlyReviews', { keyPath: 'monthKey' }); db.createObjectStore('settings', { keyPath: 'key' });
        r.transaction.objectStore('tasks').put({ id: 'legacy-1', title: 'مهمة قديمة من v1', status: 'backlog', createdAt: new Date().toISOString() });
        r.transaction.objectStore('settings').put({ key: 'onboarded', value: true });
      };
      r.onsuccess = () => { r.result.close(); res(); }; r.onerror = () => rej(r.error);
    }));
    await page.goto(URL); await page.waitForSelector('#app:not([hidden])');
    const info = await page.evaluate(() => new Promise(res => { const r = indexedDB.open('yawmak'); r.onsuccess = () => { const db = r.result; const tx = db.transaction(['milestones','tasks']); res({ v: db.version, msIdx: [...tx.objectStore('milestones').indexNames], tIdx: [...tx.objectStore('tasks').indexNames] }); db.close(); }; }));
    const legacy = await page.evaluate(() => YAWMAK.TaskService.get('legacy-1')?.title);
    check('DB migration v1→v3 keeps data and adds indexes/stores', info.v === 3 && info.msIdx.includes('goalId') && info.tIdx.includes('weekKey') && legacy === 'مهمة قديمة من v1', JSON.stringify(info));
    await ctx.close();
  }

  const { ctx, page } = await fresh(browser);

  /* ---------------- onboarding ---------------- */
  check('Onboarding shown on first run', await page.$('form[data-ob]'));
  await page.click('[data-next]'); await settle(page, 300); // areas
  await page.fill('textarea[name=vision]', 'حياة هادئة ومركزة'); await page.click('[data-next]'); await settle(page, 300);
  await page.fill('input[name=goal]', 'هدف سنوي تجريبي'); await page.click('[data-next]'); await settle(page, 300);
  await page.fill('input[name=project]', 'مشروع تجريبي'); await page.click('[data-next]'); await settle(page, 300);
  await page.fill('input[name=outcome0]', 'نتيجة ١'); await page.click('[data-next]'); await settle(page, 300);
  await page.fill('input[name=prio0]', 'أولوية أولى'); await page.fill('input[name=prio1]', 'أولوية ثانية'); await page.click('[data-next]'); await settle(page, 500);
  const ob = await ev(page, () => ({ areas: YAWMAK.AreaService.list().length, vision: YAWMAK.VisionService.life()?.direction, goal: YAWMAK.GoalService.list()[0]?.title, proj: YAWMAK.ProjectService.list()[0], prios: YAWMAK.PlanningService.priorities(YAWMAK.Dates.today()).filter(Boolean).length, outcomes: YAWMAK.PlanningService.week(YAWMAK.Dates.weekStart()).outcomes.length, onboarded: YAWMAK.Settings.get('onboarded') }));
  check('Onboarding creates areas, vision, goal, linked project, outcome, priorities', ob.areas === 8 && ob.vision && ob.goal && ob.proj?.goalId && ob.prios === 2 && ob.outcomes === 1 && ob.onboarded, JSON.stringify({ ...ob, proj: !!ob.proj }));

  /* ---------------- life areas ---------------- */
  await ev(page, () => location.hash = '#/settings'); await settle(page);
  await page.click('[data-act=area-new]'); await page.fill('#f-name', 'الهوايات'); await page.fill('#f-icon', '🎨'); await page.click('.modal-f .btn-primary'); await settle(page);
  let areaId = await ev(page, () => YAWMAK.AreaService.list().find(a => a.name === 'الهوايات')?.id);
  await page.click(`[data-act=area-edit][data-id="${areaId}"]`); await page.fill('#f-name', 'الهوايات والفنون'); await page.click('.modal-f .btn-primary'); await settle(page);
  check('Life areas can be created and edited', await ev(page, id => YAWMAK.AreaService.get(id)?.name === 'الهوايات والفنون', areaId));

  /* ---------------- tasks CRUD + persistence ---------------- */
  await ev(page, () => location.hash = '#/tasks'); await settle(page);
  await page.fill('#quickTask', 'مهمة سريعة ١'); await page.press('#quickTask', 'Enter'); await settle(page, 300);
  await page.fill('#quickTask', 'مهمة سريعة ٢'); await page.press('#quickTask', 'Enter'); await settle(page, 300);
  await page.click('h1'); await page.keyboard.press('n'); await settle(page, 200);
  const formOpen = await page.$('#f-title');
  check('Shortcut N opens new task form', !!formOpen);
  if (formOpen) { await page.fill('#f-title', 'مهمة كاملة'); await page.fill('#f-estimate', '90'); await page.selectOption('#f-energy', 'high'); await page.click('.modal-f .btn-primary'); await settle(page, 300); }
  // validation inside modal keeps typed data
  await page.click('h1'); await page.keyboard.press('n'); await settle(page, 200); await page.fill('#f-description', 'وصف بدون عنوان'); await page.click('.modal-f .btn-primary'); await settle(page, 200);
  const keep = await page.$eval('#f-description', e => e.value).catch(() => null);
  check('Failed validation keeps modal open with typed text', keep === 'وصف بدون عنوان' && await page.isVisible('[data-err]'));
  await page.keyboard.press('Escape'); await settle(page, 200); // dialog accepted (discard)
  await page.reload(); await page.waitForSelector('#app:not([hidden])'); await settle(page, 300);
  const persisted = await ev(page, () => YAWMAK.TaskService.all().map(t => t.title));
  check('Tasks persist after refresh', ['مهمة سريعة ١', 'مهمة سريعة ٢', 'مهمة كاملة'].every(t => persisted.includes(t)), persisted.join('|'));
  // search with arabic normalization
  await ev(page, () => location.hash = '#/tasks'); await settle(page);
  await page.fill('#taskSearch', 'مهمه كامله'); await settle(page, 400);
  const rows = await page.$$eval('#view .row .title', els => els.map(e => e.textContent.trim()));
  check('Task search is Arabic-normalized (ة/ه)', rows.length === 1 && rows[0].includes('مهمة كاملة'), rows.join('|'));
  check('Typing "n"/"t" in search does not trigger shortcuts', (await page.$('#f-title')) === null && (await ev(page, () => location.hash)) === '#/tasks');
  await page.fill('#taskSearch', ''); await settle(page, 300);
  // duplicate & delete via services through UI menu
  const t1 = await ev(page, () => YAWMAK.TaskService.all().find(t => t.title === 'مهمة سريعة ١').id);
  await page.click(`[data-act=task-menu][data-id="${t1}"]`); await settle(page);
  await page.click('.modal .row:has-text("تكرار")'); await settle(page, 300);
  check('Duplicate task', await ev(page, () => YAWMAK.TaskService.all().some(t => t.title === 'مهمة سريعة ١ (نسخة)')));

  /* ---------------- Rule of 3 ---------------- */
  const today = await ev(page, () => YAWMAK.Dates.today());
  const ruleOf3 = await ev(page, async (d) => {
    const P = YAWMAK.PlanningService, T = YAWMAK.TaskService;
    const t3 = await T.create({ title: 'ثالثة' }); await P.addPriority(d, t3.id);
    const t4 = await T.create({ title: 'رابعة' });
    let blocked = false; try { await P.addPriority(d, t4.id); } catch (e) { blocked = /ثلاث/.test(e.message); }
    let blocked2 = false; try { await P.setPriority(d, 3, t4.id); } catch (e) { blocked2 = true; }
    const before = P.priorities(d).filter(Boolean).length;
    const old = P.priorities(d)[0];
    await P.setPriority(d, 0, t4.id);
    return { blocked, blocked2, before, after: P.priorities(d).filter(Boolean).length, replacedStatus: T.get(old).status, newStatus: T.get(t4.id).status, backlogT4: t4.status };
  }, today);
  check('Daily priorities cannot exceed three', ruleOf3.blocked && ruleOf3.blocked2 && ruleOf3.before === 3 && ruleOf3.after === 3, JSON.stringify(ruleOf3));
  check('Replacing a priority returns old task to backlog; backlog task promoted', ruleOf3.replacedStatus === 'backlog' && ruleOf3.newStatus === 'planned');
  await ev(page, () => location.hash = '#/today'); await settle(page, 300);
  check('Today shows exactly three priority slots', (await page.$$('.prio-list > .prio')).length === 3);

  /* ---------------- undo / redo ---------------- */
  const ur = await ev(page, async () => {
    const T = YAWMAK.TaskService, H = YAWMAK.History;
    const t = await T.create({ title: 'للتراجع' });
    await T.update(t.id, { title: 'للتراجع - معدّلة' });
    await H.undo(); const a = T.get(t.id).title;
    await H.undo(); const b = T.get(t.id);
    await H.redo(); const c = T.get(t.id)?.title;
    await H.redo(); const d = T.get(t.id)?.title;
    return { a, b: b === undefined, c, d };
  });
  check('Undo/redo create + edit', ur.a === 'للتراجع' && ur.b && ur.c === 'للتراجع' && ur.d === 'للتراجع - معدّلة', JSON.stringify(ur));
  // keyboard ctrl+z on delete, persistence of undo in IDB
  const delId = await ev(page, () => YAWMAK.TaskService.all().find(t => t.title === 'مهمة سريعة ٢').id);
  await ev(page, id => YAWMAK.TaskService.remove(id), delId); await settle(page);
  await page.click('body'); await page.keyboard.press('Control+z'); await settle(page, 300);
  const restored = await ev(page, id => !!YAWMAK.TaskService.get(id), delId);
  await page.keyboard.press('Control+Shift+z'); await settle(page, 300);
  const reDeleted = await ev(page, id => !YAWMAK.TaskService.get(id), delId);
  await page.keyboard.press('Control+z'); await settle(page, 300);
  await page.reload(); await page.waitForSelector('#app:not([hidden])');
  check('Ctrl+Z restores deleted task, Ctrl+Shift+Z re-deletes; undone state persists after reload', restored && reDeleted && await ev(page, id => !!YAWMAK.TaskService.get(id), delId));
  // undo goal cascade delete
  const cascade = await ev(page, async () => {
    const G = YAWMAK.GoalService, P = YAWMAK.ProjectService, T = YAWMAK.TaskService, H = YAWMAK.History;
    const g = await G.create({ title: 'هدف للحذف' }); const p = await P.create({ name: 'مشروع تابع', goalId: g.id });
    const t = await T.create({ title: 'مهمة تابعة للاثنين', goalId: g.id, projectId: p.id });
    await H.run('حذف هدف', () => G.remove(g.id, { projects: 'delete', tasks: 'unlink' }));
    const after = { g: !!G.get(g.id), p: !!P.get(p.id), t: T.get(t.id) };
    await H.undo();
    return { gone: !after.g && !after.p, taskUnlinked: after.t && after.t.goalId === null && after.t.projectId === null, back: !!G.get(g.id) && !!P.get(p.id) && T.get(t.id).goalId === g.id && T.get(t.id).projectId === p.id };
  });
  check('Goal delete with options merges cascades; one undo restores all', cascade.gone && cascade.taskUnlinked && cascade.back, JSON.stringify(cascade));

  /* ---------------- goals / projects / milestones ---------------- */
  const gp = await ev(page, async () => {
    const G = YAWMAK.GoalService, P = YAWMAK.ProjectService, M = YAWMAK.MilestoneService;
    const parent = await G.create({ title: 'أب' }); const child = await G.create({ title: 'ابن', parentGoalId: parent.id, horizon: 'quarterly' });
    let cycle = false; try { await G.update(parent.id, { parentGoalId: child.id }); } catch { cycle = true; }
    const meas = await G.create({ title: 'ادخار', measurable: true, startValue: 0, targetValue: 1000, currentValue: 250 });
    const p = await P.create({ name: 'مشروع مراحل', goalId: parent.id });
    const none = P.progress(p).value;
    const m1 = await M.save({ projectId: p.id, title: 'م١' }); await M.save({ projectId: p.id, title: 'م٢' });
    await M.toggle(m1.id);
    return { cycle, meas: G.progress(meas).value, none, prog: P.progress(P.get(p.id)).value, linked: P.get(p.id).goalId === parent.id, child: G.related(parent.id).children.length };
  });
  check('Goals link to parents; cycles blocked', gp.cycle && gp.child === 1);
  check('Measurable goal progress = 25%', Math.round(gp.meas) === 25);
  check('Projects link to goals; milestone progress 50%; no invented progress', gp.linked && gp.prog === 50 && gp.none === null, JSON.stringify(gp));

  /* ---------------- weekly ---------------- */
  const wkr = await ev(page, async () => {
    const P = YAWMAK.PlanningService, T = YAWMAK.TaskService, D = YAWMAK.Dates; const wk = D.weekStart();
    await P.saveOutcome(wk, { title: 'نتيجة ٢' }); await P.saveOutcome(wk, { title: 'نتيجة ٣' });
    let blocked = false; try { await P.saveOutcome(wk, { title: 'نتيجة ٤' }); } catch { blocked = true; }
    const t = await T.create({ title: 'مهمة أسبوعية', estimate: 600 }); await P.assignToWeek(t.id, wk);
    await P.saveWeek(wk, { capacity: { total: 5 } });
    const wl = P.workload(wk);
    return { outcomes: P.week(wk).outcomes.length, blocked, inWeek: P.weekTasks(wk).some(x => x.id === t.id), over: wl.openMin > 5 * 60 };
  });
  check('Weekly outcomes (max 3), tasks assigned, capacity overload computed', wkr.outcomes === 3 && wkr.blocked && wkr.inWeek && wkr.over, JSON.stringify(wkr));
  await ev(page, () => location.hash = '#/week'); await settle(page, 300);
  check('Week view shows capacity warning', await page.isVisible('.callout.warn'));

  /* ---------------- time blocks: drag, resize, overlap ---------------- */
  await ev(page, async (d) => { const B = YAWMAK.BlockService; for (const b of B.forDay(d)) await B.remove(b.id); await B.save({ date: d, start: 8 * 60, end: 9 * 60, title: 'كتلة أ' }); await B.save({ date: d, start: 11 * 60, end: 12 * 60, title: 'كتلة ب', type: 'fixed' }); }, today);
  await ev(page, () => { location.hash = '#/today'; }); await ev(page, () => YAWMAK.Settings.set('todayView', 'timeline', { record: false })); await settle(page, 300);
  const blockA = await page.$('.tl-block:has-text("كتلة أ")');
  let bb = await blockA.boundingBox();
  await page.mouse.move(bb.x + bb.width / 2, bb.y + 10); await page.mouse.down();
  await page.mouse.move(bb.x + bb.width / 2, bb.y + 10 + 60, { steps: 8 }); await page.mouse.up(); await settle(page, 400); // +60px = +60min
  const moved = await ev(page, d => YAWMAK.BlockService.forDay(d).find(b => b.title === 'كتلة أ'), today);
  check('Time block can be moved by drag (08:00→09:00)', moved.start === 540 && moved.end === 600, `${moved.start}-${moved.end}`);
  const blockA2 = await page.$('.tl-block:has-text("كتلة أ") .tl-resize'); bb = await blockA2.boundingBox();
  await page.mouse.move(bb.x + bb.width / 2, bb.y + 4); await page.mouse.down(); await page.mouse.move(bb.x + bb.width / 2, bb.y + 4 + 30, { steps: 6 }); await page.mouse.up(); await settle(page, 400);
  const resized = await ev(page, d => YAWMAK.BlockService.forDay(d).find(b => b.title === 'كتلة أ'), today);
  check('Time block can be resized (end 10:00→10:30)', resized.end === 630, `${resized.start}-${resized.end}`);
  // drag into overlap: dialog -> cancel keeps original
  const blockB = await page.$('.tl-block:has-text("كتلة ب")'); bb = await blockB.boundingBox();
  await page.mouse.move(bb.x + bb.width / 2, bb.y + 10); await page.mouse.down(); await page.mouse.move(bb.x + bb.width / 2, bb.y + 10 - 60, { steps: 8 }); await page.mouse.up(); await settle(page, 300);
  const confirmShown = await page.isVisible('.modal:has-text("تعارض")');
  await page.click('.modal [data-close]'); await settle(page, 300);
  const bAfterCancel = await ev(page, d => YAWMAK.BlockService.forDay(d).find(b => b.title === 'كتلة ب').start, today);
  check('Overlap detected on drag; cancel keeps original', confirmShown && bAfterCancel === 660);
  const ov = await ev(page, d => YAWMAK.BlockService.overlaps(d, 600, 615).map(b => b.title), today);
  check('Overlapping blocks are detected', ov.includes('كتلة أ'));
  // override conflict intentionally
  const blockB2 = await page.$('.tl-block:has-text("كتلة ب")'); bb = await blockB2.boundingBox();
  await page.mouse.move(bb.x + bb.width / 2, bb.y + 10); await page.mouse.down(); await page.mouse.move(bb.x + bb.width / 2, bb.y + 10 - 60, { steps: 8 }); await page.mouse.up(); await settle(page, 300);
  await page.click('#modalRoot .overlay:last-child [data-ok]'); await settle(page, 400);
  check('Conflict can be intentionally overridden and is flagged', (await ev(page, d => YAWMAK.BlockService.forDay(d).find(b => b.title === 'كتلة ب').start, today)) === 600 && (await page.$$('.tl-block.conflict')).length === 2);
  check('Current-time indicator present', await page.$('#tlNow'));
  await page.screenshot({ path: OUT + 'timeline.png' });

  /* ---------------- focus ---------------- */
  const focusT = await ev(page, async () => (await YAWMAK.TaskService.create({ title: 'مهمة للتركيز' })).id);
  await ev(page, id => { YAWMAK.FocusService.start(1, id); }, focusT); await settle(page, 200);
  // simulate 30s elapsed in an inactive tab by shifting the wall-clock anchor
  await ev(page, () => { YAWMAK.FocusService.st.runningSince -= 30000; });
  const rem = await ev(page, () => YAWMAK.FocusService.remainingSec());
  check('Timer uses wall clock (accurate when tab inactive)', rem > 28 && rem <= 30.5, String(rem));
  await ev(page, () => YAWMAK.FocusService.pause()); const p1 = await ev(page, () => YAWMAK.FocusService.remainingSec()); await settle(page, 1200); const p2 = await ev(page, () => YAWMAK.FocusService.remainingSec());
  check('Pause freezes timer', Math.abs(p1 - p2) < 0.05);
  await page.reload(); await page.waitForSelector('#app:not([hidden])');
  check('Paused session survives reload', await ev(page, () => YAWMAK.FocusService.st?.status === 'paused'));
  await ev(page, () => { YAWMAK.FocusService.resume(); YAWMAK.FocusService.st.runningSince -= 40000; }); await page.waitForTimeout(800);
  const sess = await ev(page, id => ({ s: YAWMAK.DB.all('focusSessions').filter(s => s.taskId === id), actual: YAWMAK.TaskService.get(id).actual }), focusT);
  check('Focus session completes & is recorded with task, times, planned/actual, result', sess.s.length === 1 && sess.s[0].result === 'completed' && sess.s[0].plannedMin === 1 && sess.s[0].actualSec === 60 && sess.s[0].startTime && sess.s[0].endTime && sess.actual === 1, JSON.stringify(sess));
  // audio start/stop
  await ev(page, () => location.hash = '#/focus'); await settle(page, 300);
  await page.click('[data-act=audio][data-kind=brown]'); await settle(page, 300);
  const playing = await ev(page, () => YAWMAK.Sound.kind);
  await page.click('[data-act=audio][data-kind=off]'); await settle(page, 200);
  check('Ambient audio starts on click and can be stopped', playing === 'brown' && (await ev(page, () => YAWMAK.Sound.kind)) === null && (await ev(page, () => YAWMAK.Sound.nodes.length)) === 0);

  /* ---------------- daily review & rollover ---------------- */
  const roll = await ev(page, async (d) => {
    const P = YAWMAK.PlanningService, T = YAWMAK.TaskService, D = YAWMAK.Dates;
    const t = await T.create({ title: 'للنقل', status: 'planned', plannedDate: d });
    const n0 = T.all().length;
    await P.rollover(t.id, d, 'tomorrow');
    const a = T.get(t.id);
    const remainingAfter = YAWMAK.AnalyticsService.daySummary(d).remaining.some(x => x.id === t.id);
    await P.rollover(t.id, D.add(d, 1), 'backlog');
    return { sameCount: T.all().length === n0, planned: a.plannedDate === D.add(d, 1), postponed: T.get(t.id).postponed, status: T.get(t.id).status, remainingAfter, history: P.day(d).rolledOver.some(r => r.id === t.id) };
  }, today);
  check('Task rollover moves same task (no duplication), tracks postponement & history', roll.sameCount && roll.planned && roll.postponed === 2 && roll.status === 'backlog' && !roll.remainingAfter && roll.history, JSON.stringify(roll));
  await ev(page, d => location.hash = '#/review/day/' + d, today); await settle(page, 300);
  await page.fill('#rv-achievement', 'إنجاز كبير'); await page.fill('#rv-distraction', 'الهاتف'); await page.fill('#rv-improve', 'النوم مبكراً');
  // a background data change must not wipe unsaved reflections
  await ev(page, () => YAWMAK.TaskService.create({ title: 'تغيير في الخلفية' })); await settle(page, 300);
  const kept = await page.$eval('#rv-achievement', e => e.value);
  check('Background refresh preserves unsaved review text', kept === 'إنجاز كبير');
  await page.click('form[data-form=review-day] [type=submit]'); await settle(page, 300);
  await page.reload(); await page.waitForSelector('#app:not([hidden])');
  const rev = await ev(page, d => YAWMAK.DB.get('dailyReviews', d), today);
  check('Daily review saved permanently with snapshot', rev?.achievement === 'إنجاز كبير' && rev.snapshot?.priorities?.length >= 1);
  const wkKey = await ev(page, () => YAWMAK.Dates.weekStart());
  await ev(page, k => location.hash = '#/review/week/' + k, wkKey); await settle(page, 300);
  await page.fill('#rw-wentWell', 'جيد'); await page.fill('#rw-next0', 'أولوية الأسبوع القادم'); await page.click('form[data-form=review-week] [type=submit]'); await settle(page, 400);
  const nextOut = await ev(page, k => YAWMAK.PlanningService.week(YAWMAK.Dates.add(k, 7)).outcomes.map(o => o.title), wkKey);
  check('Weekly review saved; next week priorities added', (await ev(page, k => YAWMAK.DB.get('weeklyReviews', k)?.wentWell, wkKey)) === 'جيد' && nextOut.includes('أولوية الأسبوع القادم'));
  const mk = await ev(page, () => YAWMAK.Dates.monthKey());
  await ev(page, k => location.hash = '#/review/month/' + k, mk); await settle(page, 300);
  await page.selectOption('#rm-rating', '4'); await page.fill('#rm-nextFocus', 'التركيز'); await page.click('form[data-form=review-month] [type=submit]'); await settle(page, 300);
  check('Monthly review saved', (await ev(page, k => YAWMAK.DB.get('monthlyReviews', k)?.rating, mk)) === 4);

  /* ---------------- archive / history ---------------- */
  await ev(page, d => location.hash = '#/day/' + d, today); await settle(page, 300);
  check('Historical day view shows review snapshot & rolled-over history', await page.isVisible('text=لقطة المراجعة') && await page.isVisible('text=نُقلت'));
  await ev(page, () => location.hash = '#/archive'); await settle(page, 300);
  check('Calendar renders month grid with indicators', (await page.$$('.cal-d')).length >= 28 && (await page.$$('.cal-d .ind i')).length > 0);

  /* ---------------- analytics use stored data ---------------- */
  const an = await ev(page, () => { const a = YAWMAK.AnalyticsService; const w = a.focusByWeek(1)[0]; const real = YAWMAK.DB.all('focusSessions').filter(s => s.date >= w.wk).reduce((x, s) => x + s.actualSec / 60, 0); return { w: w.focusMin, real }; });
  check('Analytics computed from stored sessions', Math.abs(an.w - an.real) < 0.01, JSON.stringify(an));

  /* ---------------- command palette ---------------- */
  await ev(page, () => location.hash = '#/today'); await settle(page, 300);
  await page.keyboard.press('Control+k'); await settle(page, 200);
  check('Ctrl+K opens command palette', await page.isVisible('.palette'));
  await page.keyboard.type('اهداف'); await settle(page, 150);
  const firstItem = await page.textContent('.palette-item.sel');
  await page.keyboard.press('Enter'); await settle(page, 300);
  check('Palette fuzzy-finds "الأهداف" (alef-normalized) and navigates', (await ev(page, () => location.hash)) === '#/goals', firstItem.trim());
  await page.keyboard.press('Control+k'); await page.keyboard.type('مهمة من اللوحة'); await settle(page, 150);
  for (let i = 0; i < 60; i++) { const t = await page.textContent('.palette-item.sel'); if (t.includes('إنشاء مهمة')) break; await page.keyboard.press('ArrowDown'); }
  await page.keyboard.press('Enter'); await settle(page, 300);
  check('Palette quick-create task', await ev(page, () => YAWMAK.TaskService.all().some(t => t.title === 'مهمة من اللوحة')));
  await page.keyboard.press('Control+k'); await page.keyboard.type('تراجع'); await settle(page, 150); await page.keyboard.press('Enter'); await settle(page, 300);
  check('Palette "undo" command works', await ev(page, () => !YAWMAK.TaskService.all().some(t => t.title === 'مهمة من اللوحة')));
  // Ctrl+K inside an input still opens palette; Escape closes
  await ev(page, () => location.hash = '#/tasks'); await settle(page, 300); await page.click('#quickTask'); await page.keyboard.press('Control+k'); await settle(page, 150);
  const openFromInput = await page.isVisible('.palette'); await page.keyboard.press('Escape'); await settle(page, 150);
  check('Ctrl+K works while typing; Escape closes palette', openFromInput && !(await page.isVisible('.palette')));
  // Meta+K (mac)
  await page.click('h1'); await page.keyboard.press('Meta+k'); await settle(page, 150); check('⌘K (Meta) opens palette', await page.isVisible('.palette')); await page.keyboard.press('Escape');
  await page.screenshot({ path: OUT + 'tasks.png' });

  /* ---------------- shortcuts ---------------- */
  await page.click('h1');
  const nav = {};
  for (const [k, h] of [['t', '#/today'], ['w', '#/week'], ['g', '#/goals'], ['p', '#/projects'], ['a', '#/archive'], ['f', '#/focus'], ['h', '#/home']]) { await page.keyboard.press(k); await settle(page, 150); nav[k] = (await ev(page, () => location.hash)) === h; }
  await page.keyboard.press('e'); await settle(page, 150); nav.e = (await ev(page, () => location.hash)).startsWith('#/review/day');
  const th0 = await ev(page, () => document.documentElement.dataset.theme); await page.keyboard.press('d'); await settle(page, 200); const th1 = await ev(page, () => document.documentElement.dataset.theme);
  nav.d = th0 !== th1;
  await page.keyboard.press('?'); await settle(page, 150); nav['?'] = await page.isVisible('.modal:has-text("اختصارات")'); await page.keyboard.press('Escape'); await settle(page, 150);
  nav.esc = !(await page.isVisible('.modal'));
  check('Shortcuts T W G P A F H E D ? Esc', Object.values(nav).every(Boolean), JSON.stringify(nav));
  // Arabic keyboard layout (code-based)
  await page.keyboard.down('Shift'); await page.keyboard.up('Shift');
  await ev(page, () => document.dispatchEvent(new KeyboardEvent('keydown', { key: 'ف', code: 'KeyT', bubbles: true }))); await settle(page, 150);
  check('Shortcuts work with Arabic keyboard layout', (await ev(page, () => location.hash)) === '#/today');
  await page.screenshot({ path: OUT + 'dark.png' });
  await page.keyboard.press('d'); await settle(page, 150);

  /* ---------------- backup export / import ---------------- */
  await ev(page, () => location.hash = '#/settings'); await settle(page, 300);
  const [dl] = await Promise.all([page.waitForEvent('download'), page.click('[data-act=backup-export]')]);
  const bpath = OUT + 'backup.json'; await dl.saveAs(bpath);
  const bjson = JSON.parse(fs.readFileSync(bpath, 'utf8'));
  const nTasks = bjson.data.tasks.length;
  check('JSON export contains all stores + version metadata', bjson.format === 'yawmak-backup' && bjson.dbVersion === 3 && Object.keys(bjson.data).length === 19 && nTasks > 5);
  const [csv] = await Promise.all([page.waitForEvent('download'), page.click('[data-act=backup-csv]')]);
  const csvText = fs.readFileSync(await csv.path(), 'utf8');
  check('CSV export (UTF-8 BOM, header, rows)', csvText.charCodeAt(0) === 0xFEFF && csvText.split('\r\n').length === nTasks + 1);
  // invalid file
  fs.writeFileSync(OUT + 'bad.json', '{"hello":1}');
  await page.setInputFiles('#importFile', OUT + 'bad.json'); await settle(page, 300);
  check('Invalid backup rejected with explanation', await page.isVisible('.modal:has-text("لا يمكن استيراد")')); await page.keyboard.press('Escape');
  // newer version rejected
  fs.writeFileSync(OUT + 'newer.json', JSON.stringify({ ...bjson, dbVersion: 99 }));
  await page.setInputFiles('#importFile', OUT + 'newer.json'); await settle(page, 300);
  check('Backup from newer DB version rejected', await page.isVisible('.modal:has-text("أحدث")')); await page.keyboard.press('Escape'); await settle(page, 150);
  // wipe and restore (replace)
  await ev(page, async () => { await YAWMAK.DB.clearAll(); });
  check('Data cleared', (await ev(page, () => YAWMAK.TaskService.all().length)) === 0);
  await page.setInputFiles('#importFile', bpath); await settle(page, 300);
  const preview = await page.isVisible('.modal:has-text("معاينة")');
  await page.check('input[name=mode][value=replace]'); await page.click('#modalRoot .overlay:last-child [data-ok]'); await settle(page, 200);
  await page.click('#modalRoot .overlay:last-child [data-ok]'); await settle(page, 600);
  check('Backup preview + confirmed restore brings data back', preview && (await ev(page, () => YAWMAK.TaskService.all().length)) === nTasks);
  // merge-skip with duplicates adds nothing
  await page.setInputFiles('#importFile', bpath); await settle(page, 300);
  const dupText = await page.textContent('.modal');
  await page.click('#modalRoot .overlay:last-child [data-ok]'); await settle(page, 200); await page.click('#modalRoot .overlay:last-child [data-ok]'); await settle(page, 500);
  check('Duplicate detection: merge adds no duplicates', /مكرر: \D*\d+/.test(dupText) && (await ev(page, () => YAWMAK.TaskService.all().length)) === nTasks);

  /* ---------------- print ---------------- */
  await ev(page, () => location.hash = '#/today'); await settle(page, 300);
  await page.emulateMedia({ media: 'print' });
  const printState = await ev(page, () => ({ sidebar: getComputedStyle(document.querySelector('.sidebar')).display, btn: getComputedStyle(document.querySelector('.topbar-actions')).display, ta: getComputedStyle(document.querySelector('#dayNotes')).display, mirror: getComputedStyle(document.querySelector('#dayNotes + .print-only')).display, bg: getComputedStyle(document.body).backgroundColor }));
  check('Print stylesheet hides chrome, shows notes mirror, white bg', printState.sidebar === 'none' && printState.btn === 'none' && printState.ta === 'none' && printState.mirror === 'block' && printState.bg === 'rgb(255, 255, 255)', JSON.stringify(printState));
  await page.emulateMedia({ media: 'screen' });
  await page.fill('#dayNotes', 'ملاحظة للطباعة غير محفوظة بعد');
  await page.pdf({ path: OUT + 'today.pdf', format: 'A4' });
  const mirrorText = await page.$eval('#dayNotes + .print-only', e => e.textContent);
  check('Print includes unsaved notes (beforeprint sync) — PDF generated', mirrorText === 'ملاحظة للطباعة غير محفوظة بعد' && fs.statSync(OUT + 'today.pdf').size > 10000);
  await page.click('h1'); await settle(page, 300);
  check('Autosave on blur saves day notes', (await ev(page, d => YAWMAK.PlanningService.day(d).notes, today)) === 'ملاحظة للطباعة غير محفوظة بعد');

  /* ---------------- midnight & DST-safe dates ---------------- */
  const dates = await ev(page, () => { const D = YAWMAK.Dates; return { a: D.add('2026-03-28', 1), b: D.add('2026-10-25', 1), c: D.diff('2026-03-01', '2026-04-01'), d: D.add('2026-12-31', 1), e: D.add('2024-02-28', 1), wk: D.weekDays(D.weekStart('2026-12-22')).length }; });
  check('Date math DST-safe & month/year boundaries', dates.a === '2026-03-29' && dates.b === '2026-10-26' && dates.c === 31 && dates.d === '2027-01-01' && dates.e === '2024-02-29' && dates.wk === 7, JSON.stringify(dates));


  /* ---------------- regression tests from code review ---------------- */
  await ev(page, () => location.hash = '#/tasks'); await settle(page, 300);
  await page.fill('#quickTask', 'تحقق تفريغ الحقل'); await page.press('#quickTask', 'Enter'); await settle(page, 400);
  check('Quick-add input is empty after saving (no stale re-render)', (await page.$eval('#quickTask', e => e.value)) === '' && await ev(page, () => YAWMAK.TaskService.all().some(t => t.title === 'تحقق تفريغ الحقل')));
  await ev(page, () => location.hash = '#/today'); await settle(page, 300);
  await page.fill('#dayNotes', 'نص أول'); await page.click('h1'); await settle(page, 300);
  await page.fill('#dayNotes', 'نص ثانٍ'); await page.click('h1'); await settle(page, 300);
  await page.keyboard.press('Control+z'); await settle(page, 400);
  check('Undo of autosaved notes is reflected in the textarea', (await page.$eval('#dayNotes', e => e.value)) === 'نص أول');
  const evil = JSON.parse(JSON.stringify(bjson)); evil.data.tasks[0].id = '"><img src=x onerror=alert(1)>';
  fs.writeFileSync(OUT + 'evil.json', JSON.stringify(evil));
  await ev(page, () => location.hash = '#/settings'); await settle(page, 300);
  await page.setInputFiles('#importFile', OUT + 'evil.json'); await settle(page, 300);
  check('Backup with markup in IDs is rejected', await page.isVisible('.modal:has-text("معرّف غير صالح")')); await page.keyboard.press('Escape'); await settle(page, 150);
  const csvNeg = await ev(page, () => [YAWMAK.BackupService.csvCell(-5), YAWMAK.BackupService.csvCell('=1+1'), YAWMAK.BackupService.csvCell('a,b')]);
  check('CSV keeps negative numbers, neutralises formulas, quotes commas', csvNeg[0] === '-5' && csvNeg[1] === `"'=1+1"` && csvNeg[2] === '"a,b"', JSON.stringify(csvNeg));
  const before3 = await ev(page, d => YAWMAK.PlanningService.priorities(d).slice(), today);
  await ev(page, () => YAWMAK.History.run('s', () => window.YAWMAK_SAMPLE ? 0 : 0));
  await page.evaluate(() => document.querySelector('[data-act=sample-load]').click()); await settle(page, 200); await page.click('#modalRoot .overlay:last-child [data-ok]'); await settle(page, 1500);
  check('Sample data never replaces existing priorities', JSON.stringify(await ev(page, d => YAWMAK.PlanningService.priorities(d), today)) === JSON.stringify(before3));
  check('No JS errors during main run', page._errors.length === 0, page._errors.slice(0, 5).join(' | '));
  await ctx.close();

  /* ---------------- mobile ---------------- */
  {
    const { ctx: mctx, page: m } = await fresh(browser, { viewport: { width: 390, height: 844 }, isMobile: true, hasTouch: true, deviceScaleFactor: 2 });
    await m.click('[data-sample]'); await settle(m, 1500);
    await ev(m, () => location.hash = '#/today'); await settle(m, 300);
    const mob = await ev(m, () => ({ bottom: getComputedStyle(document.querySelector('.bottomnav')).display, side: getComputedStyle(document.querySelector('.sidebar')).display, overflow: document.documentElement.scrollWidth <= window.innerWidth + 1 }));
    check('Mobile: bottom nav shown, sidebar hidden, no horizontal overflow', mob.bottom === 'flex' && mob.side === 'none' && mob.overflow, JSON.stringify(mob));
    await m.screenshot({ path: OUT + 'mobile-today.png' });
    await m.click('.bottomnav [data-act=more-menu]'); await settle(m, 300);
    check('Mobile: "more" menu lists secondary sections', (await m.$$('.modal [data-to]')).length >= 6);
    await m.screenshot({ path: OUT + 'mobile-more.png' });
    await m.click('.modal [data-to=goals]'); await settle(m, 300);
    for (const v of ['week', 'goals', 'projects', 'analytics', 'settings', 'focus', 'archive']) { await ev(m, v => location.hash = '#/' + v, v); await settle(m, 200); const ok = await ev(m, () => document.documentElement.scrollWidth <= window.innerWidth + 1); if (!ok) check('Mobile no overflow: ' + v, false); }
    check('Mobile views fit width', true);
    check('No JS errors on mobile', m._errors.length === 0, m._errors.join(' | '));
    await mctx.close();
  }

  {
    const { ctx: c3, page: p3 } = await fresh(browser);
    await p3.keyboard.press('Escape'); await settle(p3, 600);
    const st = await ev(p3, () => ({ areas: YAWMAK.AreaService.list().length, ob: YAWMAK.Settings.get('onboarded'), modal: !!document.querySelector('#modalRoot .overlay') }));
    await p3.reload(); await p3.waitForSelector('#app:not([hidden])'); await settle(p3, 300);
    check('Escape on onboarding = skip: default areas created, not shown again', st.areas === 8 && st.ob && !st.modal && !(await p3.$('form[data-ob]')), JSON.stringify(st));
    await c3.close();
  }
  /* ---------------- multi-tab sync ---------------- */
  {
    const ctx2 = await browser.newContext(); await ctx2.route(/^https?:\/\/(?!localhost)/, r => r.abort());
    const a = await ctx2.newPage(), b = await ctx2.newPage();
    for (const p of [a, b]) { await p.goto(URL); await p.waitForSelector('#app:not([hidden])'); }
    await a.click('[data-close-all]'); await settle(a, 300);
    await ev(a, () => YAWMAK.TaskService.create({ title: 'من النافذة أ' })); await settle(b, 600);
    check('Cross-tab sync via BroadcastChannel', await ev(b, () => YAWMAK.TaskService.all().some(t => t.title === 'من النافذة أ')));
    await ctx2.close();
  }

  await browser.close();
  const failed = results.filter(r => !r.ok);
  console.log(`\n${results.length - failed.length}/${results.length} passed`);
  fs.writeFileSync(OUT + 'results.json', JSON.stringify(results, null, 2));
  process.exit(failed.length ? 1 : 0);
})().catch(e => { console.error('TEST CRASH', e); process.exit(1); });
