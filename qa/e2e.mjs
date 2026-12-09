import { chromium } from 'playwright';

const args = parseArgs(process.argv.slice(2));
const baseUrl = (args['base-url'] || 'http://localhost:8080').replace(/\/$/, '');
const phase = args.phase || 'phase1';
const e2eUser = args.user || `e2e_${Date.now()}`;
const e2ePass = args.pass || 'Rahasia123!';
const adminUser = args['admin-user'] || process.env.QA_ADMIN_USER || 'admin';
const adminPass = args['admin-pass'] || process.env.QA_ADMIN_PASS || 'admin';

function parseArgs(argv) {
    const out = {};
    for (const arg of argv) {
        if (!arg.startsWith('--')) continue;
        const eq = arg.indexOf('=');
        if (eq === -1) {
            out[arg.slice(2)] = true;
        } else {
            out[arg.slice(2, eq)] = arg.slice(eq + 1);
        }
    }
    return out;
}

function assert(cond, msg) {
    if (!cond) {
        throw new Error(`E2E Assertion Failed: ${msg}`);
    }
}

async function waitForVaadinReady(page) {
    await page.waitForLoadState('networkidle');
    await page.waitForFunction(() => {
        const outlet = document.getElementById('outlet');
        return outlet && outlet.querySelector('h1') !== null;
    }, { timeout: 20000 });
    await page.waitForTimeout(250);
}

async function login(page, username, password) {
    await page.goto(`${baseUrl}/login`, { waitUntil: 'networkidle' });
    await page.waitForSelector('#login-username', { timeout: 15000 });
    await page.fill('#login-username', username);
    await page.fill('#login-password', password);
    await page.click('#login-submit');
    await page.waitForFunction(() => !window.location.pathname.endsWith('/login'), { timeout: 15000 });
    await waitForVaadinReady(page);
}

async function logout(page) {
    const menuBtn = page.locator('vaadin-menu-bar[aria-label="Menu akun"] vaadin-menu-bar-button').first();
    await menuBtn.waitFor({ state: 'visible', timeout: 10000 });
    await menuBtn.click();
    const logoutItem = page.locator('vaadin-menu-bar-item:has-text("Keluar")').last();
    await logoutItem.waitFor({ state: 'visible', timeout: 5000 });
    await logoutItem.click();
    await page.waitForFunction(() => window.location.pathname.endsWith('/login'), { timeout: 15000 });
    await waitForVaadinReady(page);
}

async function runPhase1(page, errors) {
    // 1. Register user baru -> masuk otomatis -> logout -> login ulang
    await page.goto(`${baseUrl}/register`, { waitUntil: 'networkidle' });
    await page.waitForSelector('#register-fullname', { timeout: 15000 });
    await page.fill('#register-fullname', 'Pengguna Uji E2E');
    await page.fill('#register-username', e2eUser);
    await page.fill('#register-password', e2ePass);
    await page.click('#register-submit');
    await page.waitForFunction(() => window.location.pathname === '/', { timeout: 15000 });
    await waitForVaadinReady(page);

    await logout(page);
    await login(page, e2eUser, e2ePass);
    assert(new URL(page.url()).pathname === '/', `Expected / after login, got ${page.url()}`);

    // 2. Pindai teks via kamus + beri umpan balik benar
    await page.goto(`${baseUrl}/scan`, { waitUntil: 'networkidle' });
    await waitForVaadinReady(page);
    await page.click('[role="tab"]:has-text("Ketik nama benda")');
    await page.fill('#scan-text', 'botol plastik');
    await page.click('#scan-text-submit');
    await page.waitForSelector('#scan-result', { timeout: 10000 });
    await page.waitForSelector('#feedback-correct', { timeout: 5000 });
    await page.click('#feedback-correct');
    await page.locator('#scan-result').getByText('Terima kasih! Kamu menandai hasil ini sudah benar.').waitFor({ timeout: 5000 });

    // 3. Cek riwayat & persistensi sesi setelah reload
    await page.goto(`${baseUrl}/history`, { waitUntil: 'networkidle' });
    await waitForVaadinReady(page);
    await page.waitForSelector('#history-list', { timeout: 10000 });
    const historyText = (await page.locator('#history-list').innerText()).toLowerCase();
    assert(historyText.includes('botol plastik'), `Expected botol plastik in #history-list, got: ${historyText}`);

    await page.click('.pp-history-open-btn');
    await page.waitForSelector('vaadin-dialog-overlay', { timeout: 5000 });
    const dialogText = await page.locator('vaadin-dialog[opened]').innerText();
    assert(dialogText.includes('Terima kasih! Kamu menandai hasil ini sudah benar.'),
        `Expected confirmed feedback in detail dialog, got: ${dialogText}`);
    await page.locator('vaadin-dialog[opened] vaadin-button:has-text("Tutup")').last().click();
    await page.waitForFunction(() => document.querySelectorAll('vaadin-dialog[opened]').length === 0, { timeout: 5000 });

    await page.reload({ waitUntil: 'networkidle' });
    await waitForVaadinReady(page);
    assert(new URL(page.url()).pathname === '/history', 'Session should survive page reload on /history');
    const reloadedHistory = (await page.locator('#history-list').innerText()).toLowerCase();
    assert(reloadedHistory.includes('botol plastik'), 'History item missing after reload');

    // 4. Guard RBAC USER tidak bisa akses halaman admin (forwardTo DashboardView di server)
    for (const adminRoute of ['/admin', '/admin/dictionary', '/users']) {
        await page.goto(`${baseUrl}${adminRoute}`, { waitUntil: 'networkidle' });
        await waitForVaadinReady(page);
        const h1Text = await page.locator('#outlet h1').first().innerText();
        const bodyText = await page.locator('#outlet').innerText();
        assert(h1Text.startsWith('Halo,') && !h1Text.includes('Dashboard Admin')
                && !h1Text.includes('Kelola Kamus') && !h1Text.includes('Daftar Pengguna'),
            `USER should see DashboardView instead of ${adminRoute}, got h1="${h1Text}"`);
        assert(bodyText.includes('Pindai Sampah Sekarang'),
            `Expected DashboardView CTA when USER visits ${adminRoute}`);
    }

    // 5. Cek responsivitas 360 / 768 / 1280 px pada halaman inti user & publik
    for (const route of ['/', '/scan', '/history', '/guide']) {
        await page.goto(`${baseUrl}${route}`, { waitUntil: 'networkidle' });
        await waitForVaadinReady(page);
        for (const vp of [
            { width: 360, height: 780 },
            { width: 768, height: 1024 },
            { width: 1280, height: 800 }
        ]) {
            await page.setViewportSize(vp);
            await page.waitForTimeout(200);
            const overflow = await page.evaluate(() => document.documentElement.scrollWidth > document.documentElement.clientWidth);
            assert(!overflow, `Horizontal overflow on ${route} at ${vp.width}px`);
        }
    }
    await page.setViewportSize({ width: 1280, height: 800 });

    // 6. Logout harus menghalangi rute terproteksi (forwardTo LoginView di server)
    await page.goto(`${baseUrl}/`, { waitUntil: 'networkidle' });
    await waitForVaadinReady(page);
    await logout(page);
    await page.goto(`${baseUrl}/history`, { waitUntil: 'networkidle' });
    await waitForVaadinReady(page);
    await page.waitForSelector('#login-username', { timeout: 10000 });
    assert(await page.locator('#login-submit').isVisible(),
        'Expected LoginView submit button after visiting /history while logged out');
    assert(await page.locator('#history-list').count() === 0,
        'Protected #history-list must not render when logged out');

    assert(errors.length === 0, `Console/Page errors in phase1: ${JSON.stringify(errors)}`);
    console.log(JSON.stringify({ phase: 'phase1', status: 'PASS', user: e2eUser, consoleErrors: 0 }));
}

async function runPostRestart(page, errors) {
    // 1. Login kembali dengan user sebelum restart dan pastikan data bertahan di PostgreSQL
    await login(page, e2eUser, e2ePass);
    await page.goto(`${baseUrl}/history`, { waitUntil: 'networkidle' });
    await waitForVaadinReady(page);
    await page.waitForSelector('#history-list', { timeout: 10000 });
    const persistedText = (await page.locator('#history-list').innerText()).toLowerCase();
    assert(persistedText.includes('botol plastik'), `Persisted scan missing after restart for ${e2eUser}`);

    await page.click('.pp-history-open-btn');
    await page.waitForSelector('vaadin-dialog-overlay', { timeout: 5000 });
    const dialogText = await page.locator('vaadin-dialog[opened]').innerText();
    assert(dialogText.includes('Terima kasih! Kamu menandai hasil ini sudah benar.'),
        'Confirmed feedback did not persist across restart');
    await page.locator('vaadin-dialog[opened] vaadin-button:has-text("Tutup")').last().click();
    await page.waitForFunction(() => document.querySelectorAll('vaadin-dialog[opened]').length === 0, { timeout: 5000 });

    // 2. Login sebagai ADMIN dan verifikasi /admin dan /users + privasi foto scan
    await logout(page);
    await login(page, adminUser, adminPass);

    await page.goto(`${baseUrl}/admin`, { waitUntil: 'networkidle' });
    await waitForVaadinReady(page);
    const adminBody = await page.locator('#outlet').innerText();
    assert(adminBody.includes('Statistik') || adminBody.includes('Dashboard Admin') || adminBody.includes('Total Pindai'),
        'Admin dashboard did not render expected stats');
    const adminHtml = await page.locator('#outlet').innerHTML();
    assert(!adminHtml.includes('/uploads/scans/'), 'Admin dashboard must not expose user scan photo URLs');

    await page.goto(`${baseUrl}/users`, { waitUntil: 'networkidle' });
    await waitForVaadinReady(page);
    await page.waitForSelector('vaadin-grid-cell-content', { timeout: 10000 });
    const usersBody = await page.locator('#outlet').innerText();
    assert(usersBody.includes(e2eUser) && usersBody.includes(adminUser),
        `Expected both ${adminUser} and ${e2eUser} in /users summary`);
    const usersHtml = await page.locator('#outlet').innerHTML();
    assert(!usersHtml.includes('/uploads/scans/'), '/users must not expose user scan photo URLs');

    assert(errors.length === 0, `Console/Page errors in post-restart: ${JSON.stringify(errors)}`);
    console.log(JSON.stringify({ phase: 'post-restart', status: 'PASS', user: e2eUser, adminVerified: true, consoleErrors: 0 }));
}

async function main() {
    const browser = await chromium.launch({ channel: 'chrome', headless: true, args: ['--no-sandbox', '--disable-gpu'] });
    const context = await browser.newContext({ viewport: { width: 1280, height: 800 } });
    const page = await context.newPage();
    const errors = [];
    page.on('console', msg => {
        if (msg.type() === 'error') {
            errors.push(msg.text());
        }
    });
    page.on('pageerror', err => errors.push(String(err)));

    try {
        if (phase === 'phase1') {
            await runPhase1(page, errors);
        } else if (phase === 'post-restart') {
            await runPostRestart(page, errors);
        } else {
            throw new Error(`Unknown --phase=${phase}`);
        }
    } finally {
        await browser.close();
    }
}

main().catch(err => {
    console.error(err);
    process.exit(1);
});
