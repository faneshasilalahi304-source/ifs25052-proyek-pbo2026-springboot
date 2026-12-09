import fs from 'node:fs';
import path from 'node:path';
import { chromium } from 'playwright';
import AxeBuilder from '@axe-core/playwright';
import lighthouse, { desktopConfig, defaultConfig } from 'lighthouse';

const PUBLIC_ROUTES = ['/login', '/register', '/guide'];
const PROTECTED_ROUTES = ['/', '/scan', '/history', '/dictionary', '/profile', '/admin', '/admin/dictionary', '/users'];

const args = parseArgs(process.argv.slice(2));
const baseUrl = (args['base-url'] || 'http://localhost:8080').replace(/\/$/, '');
const runs = Math.max(1, Number.parseInt(args.runs || '3', 10));
const takeScreenshots = Boolean(args.screenshots);
const username = args.user || process.env.QA_ADMIN_USER || 'admin';
const password = args.pass || process.env.QA_ADMIN_PASS || 'admin';
const requestedRoutes = args.routes
    ? args.routes.split(',').map(r => r.trim()).filter(Boolean)
    : [...PUBLIC_ROUTES, ...PROTECTED_ROUTES];

const reportsDir = path.resolve('reports');
const screenshotsDir = path.join(reportsDir, 'screenshots');
fs.mkdirSync(reportsDir, { recursive: true });
if (takeScreenshots) {
    fs.mkdirSync(screenshotsDir, { recursive: true });
}

const debugPort = 9229;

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

function slug(route) {
    return route === '/' ? 'home' : route.replace(/^\/+/, '').replace(/[^a-zA-Z0-9]+/g, '-');
}

function median(values) {
    const sorted = [...values].sort((a, b) => a - b);
    const mid = Math.floor(sorted.length / 2);
    return sorted.length % 2 !== 0 ? sorted[mid] : Math.round((sorted[mid - 1] + sorted[mid]) / 2);
}

function medianFloat(values) {
    const sorted = [...values].sort((a, b) => a - b);
    const mid = Math.floor(sorted.length / 2);
    return sorted.length % 2 !== 0 ? sorted[mid] : Number(((sorted[mid - 1] + sorted[mid]) / 2).toFixed(3));
}

function extractMetrics(lhr) {
    const c = lhr.categories;
    return {
        performance: Math.round((c.performance?.score ?? 0) * 100),
        accessibility: Math.round((c.accessibility?.score ?? 0) * 100),
        bestPractices: Math.round((c['best-practices']?.score ?? 0) * 100),
        seo: Math.round((c.seo?.score ?? 0) * 100),
        lcpMs: Math.round(lhr.audits['largest-contentful-paint']?.numericValue ?? 0),
        cls: Number((lhr.audits['cumulative-layout-shift']?.numericValue ?? 0).toFixed(3)),
        tbtMs: Math.round(lhr.audits['total-blocking-time']?.numericValue ?? 0),
        opportunities: Object.values(lhr.audits)
            .filter(a => a.details?.type === 'opportunity' && a.score !== null && a.score < 0.9)
            .map(a => ({ id: a.id, title: a.title, savingsMs: Math.round(a.details?.overallSavingsMs ?? 0) }))
            .sort((a, b) => b.savingsMs - a.savingsMs)
            .slice(0, 5)
    };
}

async function waitForVaadinReady(page) {
    await page.waitForLoadState('networkidle');
    await page.waitForFunction(() => {
        const outlet = document.getElementById('outlet');
        return outlet && outlet.querySelector('h1') !== null;
    }, { timeout: 20000 });
    await page.waitForTimeout(300);
}

async function login(page) {
    await page.goto(`${baseUrl}/login`, { waitUntil: 'networkidle' });
    await page.waitForSelector('#login-username', { timeout: 15000 });
    await page.fill('#login-username', username);
    await page.fill('#login-password', password);
    await page.click('#login-submit');
    await page.waitForFunction(() => !window.location.pathname.endsWith('/login'), { timeout: 15000 });
    await waitForVaadinReady(page);
}

async function runAxeAndConsoleCheck(context, route, isProtected) {
    const page = await context.newPage();
    const consoleErrors = [];
    page.on('console', msg => {
        if (msg.type() === 'error') {
            consoleErrors.push(msg.text());
        }
    });
    page.on('pageerror', err => consoleErrors.push(String(err)));

    try {
        if (isProtected) {
            await login(page);
        }
        await page.goto(`${baseUrl}${route}`, { waitUntil: 'networkidle' });
        await waitForVaadinReady(page);

        const axe = await new AxeBuilder({ page }).analyze();
        if (takeScreenshots) {
            for (const width of [360, 768, 1280]) {
                await page.setViewportSize({ width, height: 800 });
                await page.waitForTimeout(200);
                const overflow = await page.evaluate(() => document.documentElement.scrollWidth > document.documentElement.clientWidth);
                if (overflow) {
                    consoleErrors.push(`Horizontal overflow detected at ${width}px on ${route}`);
                }
                await page.screenshot({ path: path.join(screenshotsDir, `${slug(route)}-${width}.png`), fullPage: true });
            }
            await page.setViewportSize({ width: 1280, height: 800 });
        }
        return {
            violations: axe.violations.map(v => ({
                id: v.id,
                impact: v.impact,
                description: v.description,
                nodes: v.nodes.map(n => n.target.join(' '))
            })),
            consoleErrors
        };
    } finally {
        await page.close();
    }
}

async function getAuthCookieHeader(browser) {
    const context = await browser.newContext();
    const page = await context.newPage();
    try {
        await login(page);
        const cookies = await context.cookies(baseUrl);
        return cookies.map(c => `${c.name}=${c.value}`).join('; ');
    } finally {
        await context.close();
    }
}

async function runLighthouseRoute(route, preset, cookieHeader) {
    const config = preset === 'desktop' ? desktopConfig : defaultConfig;
    const samples = [];
    for (let i = 0; i < runs; i++) {
        const flags = {
            port: debugPort,
            logLevel: 'error',
            onlyCategories: ['performance', 'accessibility', 'best-practices', 'seo'],
            output: i === runs - 1 ? ['json', 'html'] : 'json'
        };
        if (cookieHeader) {
            flags.extraHeaders = { Cookie: cookieHeader };
            flags.disableStorageReset = true;
        }
        const res = await lighthouse(`${baseUrl}${route}`, flags, config);
        if (cookieHeader && res.lhr.finalDisplayedUrl && res.lhr.finalDisplayedUrl.endsWith('/login')) {
            throw new Error(`Authenticated Lighthouse for ${route} redirected to /login`);
        }
        samples.push(extractMetrics(res.lhr));
        if (i === runs - 1 && Array.isArray(res.report)) {
            fs.writeFileSync(path.join(reportsDir, `${slug(route)}-${preset}.json`), res.report[0]);
            fs.writeFileSync(path.join(reportsDir, `${slug(route)}-${preset}.html`), res.report[1]);
        }
    }
    return summarizeSamples(samples);
}

function summarizeSamples(samples) {
    return {
        performance: median(samples.map(s => s.performance)),
        accessibility: median(samples.map(s => s.accessibility)),
        bestPractices: median(samples.map(s => s.bestPractices)),
        seo: median(samples.map(s => s.seo)),
        lcpMs: median(samples.map(s => s.lcpMs)),
        cls: medianFloat(samples.map(s => s.cls)),
        tbtMs: median(samples.map(s => s.tbtMs)),
        opportunities: samples[samples.length - 1].opportunities
    };
}

async function main() {
    const dialogsOnly = Boolean(args['dialogs-only']);
    if (dialogsOnly) {
        const summaryPath = path.join(reportsDir, 'summary.json');
        const summary = fs.existsSync(summaryPath)
            ? JSON.parse(fs.readFileSync(summaryPath, 'utf8'))
            : { generatedAt: new Date().toISOString(), baseUrl, runs, routes: [] };
        const dialogResults = await runOpenDialogsAxe(baseUrl);
        summary.dialogs = dialogResults;
        let failed = false;
        for (const d of dialogResults) {
            console.log(`| dialog:${d.name} | axe | - | - | - | - | - | - | - | ${d.violations.length} | - |`);
            if (d.violations.length > 0) {
                console.log(`  Axe violations on dialog ${d.name}:`, JSON.stringify(d.violations));
                failed = true;
            }
        }
        fs.writeFileSync(summaryPath, JSON.stringify(summary, null, 2));
        if (failed) {
            process.exitCode = 1;
        }
        return;
    }

    const browser = await chromium.launch({
        channel: 'chrome',
        headless: true,
        args: [`--remote-debugging-port=${debugPort}`, '--no-sandbox', '--disable-gpu']
    });

    const summary = {
        generatedAt: new Date().toISOString(),
        baseUrl,
        runs,
        routes: []
    };

    let failed = false;

    try {
        let authCookieHeader = null;
        if (requestedRoutes.some(r => !PUBLIC_ROUTES.includes(r))) {
            authCookieHeader = await getAuthCookieHeader(browser);
        }

        for (const route of requestedRoutes) {
            const isProtected = !PUBLIC_ROUTES.includes(route);
            const axeContext = await browser.newContext();
            const a11y = await runAxeAndConsoleCheck(axeContext, route, isProtected);
            await axeContext.close();

            const cookieHeader = isProtected ? authCookieHeader : null;
            const desktop = await runLighthouseRoute(route, 'desktop', cookieHeader);
            const mobile = await runLighthouseRoute(route, 'mobile', cookieHeader);

            const entry = { route, isProtected, desktop, mobile, axeViolations: a11y.violations, consoleErrors: a11y.consoleErrors };
            summary.routes.push(entry);

            const desktopPass = desktop.performance >= 90 && desktop.accessibility === 100 && desktop.bestPractices >= 95 && desktop.seo === 100;
            const mobilePass = mobile.performance >= 80 && mobile.accessibility === 100 && mobile.bestPractices >= 95 && mobile.seo === 100;
            const cleanPass = a11y.violations.length === 0 && a11y.consoleErrors.length === 0;
            if (!desktopPass || !mobilePass || !cleanPass) {
                failed = true;
            }
        }
    } finally {
        await browser.close();
    }

    fs.writeFileSync(path.join(reportsDir, 'summary.json'), JSON.stringify(summary, null, 2));

    console.log('\n| Route | Preset | Perf | A11y | BP | SEO | LCP (ms) | CLS | TBT (ms) | Axe | ConsoleErr |');
    console.log('|---|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|');
    for (const r of summary.routes) {
        console.log(`| ${r.route} | desktop | ${r.desktop.performance} | ${r.desktop.accessibility} | ${r.desktop.bestPractices} | ${r.desktop.seo} | ${r.desktop.lcpMs} | ${r.desktop.cls} | ${r.desktop.tbtMs} | ${r.axeViolations.length} | ${r.consoleErrors.length} |`);
        console.log(`| ${r.route} | mobile | ${r.mobile.performance} | ${r.mobile.accessibility} | ${r.mobile.bestPractices} | ${r.mobile.seo} | ${r.mobile.lcpMs} | ${r.mobile.cls} | ${r.mobile.tbtMs} | ${r.axeViolations.length} | ${r.consoleErrors.length} |`);
        if (r.axeViolations.length > 0) {
            console.log(`  Axe violations on ${r.route}:`, JSON.stringify(r.axeViolations));
        }
        if (r.consoleErrors.length > 0) {
            console.log(`  Console errors on ${r.route}:`, JSON.stringify(r.consoleErrors));
        }
    }

    if (args.dialogs) {
        const dialogResults = await runOpenDialogsAxe(baseUrl);
        summary.dialogs = dialogResults;
        for (const d of dialogResults) {
            console.log(`| dialog:${d.name} | axe | - | - | - | - | - | - | - | ${d.violations.length} | - |`);
            if (d.violations.length > 0) {
                console.log(`  Axe violations on dialog ${d.name}:`, JSON.stringify(d.violations));
                failed = true;
            }
        }
        fs.writeFileSync(path.join(reportsDir, 'summary.json'), JSON.stringify(summary, null, 2));
    }

    if (failed) {
        process.exitCode = 1;
    }
}

main().catch(err => {
    console.error(err);
    process.exit(1);
});

async function runOpenDialogsAxe(baseUrlArg) {
    const browser = await chromium.launch({ channel: 'chrome', headless: true, args: ['--no-sandbox', '--disable-gpu'] });
    const context = await browser.newContext();
    const page = await context.newPage();
    const results = [];
    try {
        await page.goto(`${baseUrlArg}/login`, { waitUntil: 'networkidle' });
        await page.waitForSelector('#login-username', { timeout: 15000 });
        await page.fill('#login-username', username);
        await page.fill('#login-password', password);
        await page.click('#login-submit');
        await page.waitForFunction(() => !window.location.pathname.endsWith('/login'), { timeout: 15000 });
        await waitForVaadinReady(page);

        // Pastikan ada minimal 1 riwayat scan agar dialog detail & hapus bisa dibuka
        await page.goto(`${baseUrlArg}/scan`, { waitUntil: 'networkidle' });
        await waitForVaadinReady(page);
        await page.click('[role="tab"]:has-text("Ketik nama benda")');
        await page.fill('#scan-text', 'botol plastik');
        await page.click('#scan-text-submit');
        await page.waitForSelector('#scan-result', { timeout: 10000 });

        async function openAndCheckDialog(name, triggerFn, closeText) {
            await triggerFn();
            await page.waitForSelector('vaadin-dialog-overlay', { timeout: 5000 });
            results.push({ name, violations: (await new AxeBuilder({ page }).analyze()).violations });
            const closeBtn = page.locator(`vaadin-dialog[opened] vaadin-button:has-text("${closeText}")`).last();
            await closeBtn.waitFor({ state: 'visible', timeout: 5000 });
            await closeBtn.click();
            await page.waitForFunction(() => document.querySelectorAll('vaadin-dialog[opened]').length === 0, { timeout: 5000 });
        }

        // 1. Scan privacy dialog
        await page.click('[role="tab"]:has-text("Foto")');
        await openAndCheckDialog(
            'scan-privacy',
            () => page.click('vaadin-button:has-text("Lihat data yang dikirim ke AI")'),
            'Mengerti'
        );

        // 2. History detail & delete dialog
        await page.goto(`${baseUrlArg}/history`, { waitUntil: 'networkidle' });
        await waitForVaadinReady(page);
        await openAndCheckDialog(
            'history-detail',
            () => page.click('.pp-history-open-btn'),
            'Tutup'
        );
        await openAndCheckDialog(
            'history-delete',
            () => page.click('.pp-history-card-footer vaadin-button:has-text("Hapus")'),
            'Batal'
        );

        // 3. Dictionary detail dialog
        await page.goto(`${baseUrlArg}/dictionary`, { waitUntil: 'networkidle' });
        await waitForVaadinReady(page);
        await openAndCheckDialog(
            'dictionary-detail',
            () => page.click('vaadin-button:has-text("Lihat panduan")'),
            'Tutup'
        );

        // 4. DictionaryAdmin add form dialog
        await page.goto(`${baseUrlArg}/admin/dictionary`, { waitUntil: 'networkidle' });
        await waitForVaadinReady(page);
        await openAndCheckDialog(
            'admin-dictionary-form',
            () => page.click('vaadin-button:has-text("Tambah Entri")'),
            'Batal'
        );
    } finally {
        await browser.close();
    }
    return results;
}
