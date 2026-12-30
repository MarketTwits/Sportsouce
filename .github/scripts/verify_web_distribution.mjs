import assert from 'node:assert/strict';
import { spawn } from 'node:child_process';
import fs from 'node:fs/promises';
import http from 'node:http';
import os from 'node:os';
import path from 'node:path';
import { setTimeout as wait } from 'node:timers/promises';
import { parseArgs } from 'node:util';
import { gzipSync } from 'node:zlib';

const { values } = parseArgs({
    options: {
        distribution: { type: 'string', default: 'instances/app-browser/build/dist/js/productionExecutable' },
        environment: { type: 'string', default: 'prod' },
        'extra-font-delay-ms': { type: 'string', default: '0' },
        output: { type: 'string' },
    },
});
assert.ok(['prod', 'dev'].includes(values.environment));
const extraFontDelay = Number(values['extra-font-delay-ms']);
assert.ok(Number.isInteger(extraFontDelay) && extraFontDelay >= 0);
const prefix = '/Sportsouce/';
const apiHost = values.environment === 'prod' ? 'api.sportsauce.ru' : 'api-dev.sportsauce.ru';
const dist = path.resolve(values.distribution);
const html = await fs.readFile(path.join(dist, 'index.html'), 'utf8');
const worker = html.match(/<meta name="sportsauce-proxy" content="([^"]*)"/)?.[1];
if (values.environment === 'dev') assert.ok(!worker, 'Dev must not use the production Worker');
const apiOrigin = worker || 'https://' + apiHost;
const apiPrefix = worker ? '/api/' : '/';
const mime = {
    '.html': 'text/html; charset=utf-8', '.js': 'text/javascript', '.mjs': 'text/javascript',
    '.wasm': 'application/wasm', '.json': 'application/json', '.ttf': 'font/ttf',
    '.png': 'image/png', '.svg': 'image/svg+xml', '.css': 'text/css',
};
const compressed = new Map();
const compressible = new Set(['.js', '.mjs', '.wasm', '.ttf']);
for (const relative of await fs.readdir(dist, { recursive: true })) {
    if (!compressible.has(path.extname(relative))) continue;
    const file = path.join(dist, relative);
    compressed.set(file, gzipSync(await fs.readFile(file), { level: 6 }));
}
const userData = await fs.mkdtemp(path.join(os.tmpdir(), 'sportsauce-web-'));
const server = http.createServer(async (request, response) => {
    try {
        const url = new URL(request.url, 'http://127.0.0.1');
        if (!url.pathname.startsWith(prefix)) return response.writeHead(404).end();
        const file = path.resolve(dist, decodeURIComponent(url.pathname.slice(prefix.length)) || 'index.html');
        if (!file.startsWith(dist + path.sep)) return response.writeHead(404).end();
        const extension = path.extname(file);
        const useGzip = compressed.has(file) &&
            (request.headers['accept-encoding'] ?? '').includes('gzip');
        const headers = { 'Content-Type': mime[extension] ?? 'application/octet-stream' };
        const content = useGzip ? compressed.get(file) : await fs.readFile(file);
        if (useGzip) headers['Content-Encoding'] = 'gzip';
        // Exercise the first-render dependency on font weights without changing CDN or API timing.
        if (extraFontDelay && extension === '.ttf' && !file.endsWith('roboto_regular.ttf')) {
            await wait(extraFontDelay);
        }
        response.writeHead(200, headers).end(content);
    } catch (error) {
        response.writeHead(error.code === 'ENOENT' ? 404 : 500).end();
    }
});

const encode = value => Buffer.from(JSON.stringify(value)).toString('base64');
const emptyPage = encode({ count: 0, rows: [] });
const news = {
    id: 42, title: 'Пробный старт сезона', shortDescription: 'Новости Спорт Союза',
    createdAt: '2026-12-01T10:00:00Z',
};
const fixtures = new Map([
    '/news', '/news-category', '/hash-tag', '/start', '/start/deep-search',
    '/product', '/product/deep-search', '/photo-archive/starts',
].map(route => [route, emptyPage]));
fixtures.set('/news', encode({ count: 1, rows: [news] }));
const nodes = `const nodes = root => Array.from(root.querySelectorAll('*')).flatMap(
    node => [node, ...(node.shadowRoot ? nodes(node.shadowRoot) : [])]);`;

let browser;
let socket;
try {
    await new Promise((resolve, reject) => {
        server.once('error', reject);
        server.listen(0, '127.0.0.1', resolve);
    });
    const origin = 'http://127.0.0.1:' + server.address().port;
    const chrome = process.env.CHROME_BIN || (process.platform === 'darwin'
        ? '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome'
        : 'google-chrome');
    browser = spawn(chrome, [
        '--headless', '--no-first-run', '--disable-background-networking',
        '--remote-debugging-port=0',
        '--user-data-dir=' + userData, 'about:blank',
    ], { stdio: 'ignore' });
    let browserError;
    browser.once('error', error => { browserError = error; });
    const remotePort = await until(async () => {
        if (browserError) throw browserError;
        if (browser.exitCode !== null) throw Error(`Chrome exited with ${browser.exitCode}`);
        const contents = await fs.readFile(path.join(userData, 'DevToolsActivePort'), 'utf8').catch(() => '');
        return contents.split('\n')[0];
    }, 'Chrome DevTools port');
    const pages = await (await fetch(`http://127.0.0.1:${remotePort}/json/list`)).json();

    const successfulAssets = new Set();
    const activeRequests = new Map();
    const apiRequests = new Set();
    const failures = [];
    const clients = new Map();
    let nextId = 0;
    socket = new WebSocket(pages.find(page => page.type === 'page').webSocketDebuggerUrl);
    await new Promise((resolve, reject) => { socket.onopen = resolve; socket.onerror = reject; });
    socket.onmessage = async ({ data }) => {
        const { id, result, error, method, params } = JSON.parse(data);
        if (id) {
            const client = clients.get(id);
            if (!client) return;
            clients.delete(id);
            clearTimeout(client.timeout);
            if (error) client.reject(Error(error.message)); else client.resolve(result);
        } else if (method === 'Network.requestWillBeSent') {
            activeRequests.set(params.requestId, new URL(params.request.url));
        } else if (method === 'Network.responseReceived') {
            const url = new URL(params.response.url);
            if (url.origin === origin) {
                if (params.response.status >= 400) failures.push(`${params.response.status} ${url.pathname}`);
                else if (params.response.status === 200) successfulAssets.add(url.pathname);
            }
        } else if (method === 'Network.loadingFailed') {
            const url = activeRequests.get(params.requestId);
            if (!params.canceled && url?.origin === origin) failures.push(`${url.pathname}: ${params.errorText}`);
            activeRequests.delete(params.requestId);
        } else if (method === 'Network.loadingFinished') {
            activeRequests.delete(params.requestId);
        } else if (method === 'Runtime.exceptionThrown') {
            failures.push(params.exceptionDetails.exception?.description || params.exceptionDetails.text);
        } else if (method === 'Fetch.requestPaused') {
            const url = new URL(params.request.url);
            const isPreflight = params.request.method === 'OPTIONS';
            const route = url.pathname.slice(apiPrefix.length - 1);
            const valid = url.origin === apiOrigin && url.pathname.startsWith(apiPrefix) && fixtures.has(route) &&
                (isPreflight || params.request.method === 'GET');
            if (!valid) failures.push(`Unexpected API request: ${params.request.method} ${url.host}${url.pathname}`);
            if (valid && !isPreflight) apiRequests.add(route);
            try {
                await send('Fetch.fulfillRequest', {
                    requestId: params.requestId,
                    responseCode: !valid ? 404 : isPreflight ? 204 : 200,
                    responseHeaders: [
                        { name: 'Content-Type', value: 'application/json' },
                        { name: 'Access-Control-Allow-Origin', value: origin },
                        { name: 'Access-Control-Allow-Headers', value: 'authorization,content-type' },
                        { name: 'Access-Control-Allow-Methods', value: 'GET,OPTIONS' },
                    ],
                    body: valid && !isPreflight ? fixtures.get(route) : '',
                });
            } catch (error) {
                failures.push(error.message);
            }
        }
    };
    function send(method, params = {}) {
        return new Promise((resolve, reject) => {
            const id = ++nextId;
            const timeout = setTimeout(() => {
                clients.delete(id);
                reject(Error(`Chrome did not reply to ${method}`));
            }, 10_000);
            clients.set(id, { resolve, reject, timeout });
            socket.send(JSON.stringify({ id, method, params }));
        });
    }
    async function evaluate(expression) {
        const result = await send('Runtime.evaluate', { expression, returnByValue: true });
        if (result.exceptionDetails) throw Error(result.exceptionDetails.text);
        return result.result.value;
    }
    const labelBounds = text => evaluate(`(() => {
        ${nodes}
        return nodes(document).filter(node => node.getAttribute('aria-label') === ${JSON.stringify(text)}
            || node.textContent.trim() === ${JSON.stringify(text)})
            .sort((a, b) => a.children.length - b.children.length)
            .map(node => node.getBoundingClientRect().toJSON())
            .find(bounds => bounds.width > 1 && bounds.height > 1);
    })()`);
    const findLabel = text => until(() => labelBounds(text), text);
    async function resize(width, height) {
        await send('Emulation.setDeviceMetricsOverride', { width, height, deviceScaleFactor: 1, mobile: false });
    }
    async function click(bounds) {
        const position = { x: bounds.x + bounds.width / 2, y: bounds.y + bounds.height / 2, button: 'left', clickCount: 1 };
        await send('Input.dispatchMouseEvent', { ...position, type: 'mousePressed' });
        await send('Input.dispatchMouseEvent', { ...position, type: 'mouseReleased' });
    }
    function hasSearchText(text) {
        return evaluate(`(() => {
            ${nodes}
            return nodes(document).filter(node => node.getAttribute('role') === 'textbox'
                || ['INPUT','TEXTAREA'].includes(node.tagName)).some(node =>
                [node.value, node.textContent, node.getAttribute('aria-valuetext')].includes(${JSON.stringify(text)}));
        })()`);
    }

    await send('Network.enable');
    await send('Runtime.enable');
    await send('Page.enable');
    await send('Fetch.enable', { patterns: [
        { urlPattern: 'https://api.sportsauce.ru/*' },
        { urlPattern: 'https://api-dev.sportsauce.ru/*' },
        ...(worker ? [{ urlPattern: worker + '/*' }] : []),
    ] });
    await resize(390, 844);
    const started = performance.now();
    const navigation = await send('Page.navigate', { url: origin + prefix });
    assert.equal(navigation.errorText, undefined);
    const versionResponse = await fetch(origin + prefix + 'version.json');
    assert.ok(versionResponse.ok, 'Version metadata did not load from the deployment path');
    const version = await versionResponse.json();
    assert.equal(version.schemaVersion, 1);
    assert.ok(Number.isInteger(version.buildNumber) && version.buildNumber > 0);
    const favicon = values.environment === 'dev' ? 'sportsauce-dev.svg' : 'favicon.png';
    assert.equal(await evaluate("new URL(document.querySelector('link[rel=icon]').href).pathname"), prefix + favicon);
    assert.equal(await evaluate('document.title'), values.environment === 'dev' ? 'Спорт Союз Дев' : 'Спорт Союз');

    // Check an actionable control rather than first paint, which may only contain a spinner.
    const bottom = await findLabel('Обзор');
    const navigationReadyMs = Math.round(performance.now() - started);
    await findLabel('Поиск старта');
    const overviewReadyMs = Math.round(performance.now() - started);
    await until(() => apiRequests.has('/news') && apiRequests.has('/start'), 'news and start requests');
    await findLabel(news.title);
    const newsReadyMs = Math.round(performance.now() - started);

    await resize(1280, 780);
    const rail = await until(async () => {
        const bounds = await labelBounds('Обзор');
        return bounds && bounds.x < bottom.x && bounds.y < bottom.y ? bounds : null;
    }, 'navigation rail on wide viewport');
    await resize(1000, 440);
    await until(async () => {
        const bounds = await labelBounds('Обзор');
        return bounds && bounds.x > rail.x;
    }, 'bottom navigation on short viewport');

    await click(await findLabel('Поиск старта'));
    await until(() => evaluate(`(() => { ${nodes} return nodes(document).some(node =>
        node.getAttribute('role') === 'textbox' || ['INPUT','TEXTAREA'].includes(node.tagName)); })()`), 'search field');
    // The destination exposes semantics before the screen transition can accept a pointer.
    await wait(900);
    await click(await findLabel('Поиск старта'));
    const searchStarted = performance.now();
    await send('Input.insertText', { text: 'test trail' });
    await until(() => hasSearchText('test trail'), 'search input');
    const searchTextObservedMs = Math.round(performance.now() - searchStarted);
    const arrow = { key: 'ArrowLeft', code: 'ArrowLeft', windowsVirtualKeyCode: 37 };
    await send('Input.dispatchKeyEvent', { ...arrow, type: 'keyDown' });
    await send('Input.dispatchKeyEvent', { ...arrow, type: 'keyUp' });
    await send('Input.insertText', { text: 'X' });
    await until(() => hasSearchText('test traiXl'), 'search caret insertion');
    await click(await findLabel('Очистить поиск'));
    await until(async () => !(await hasSearchText('test traiXl')), 'search clear');

    const assets = [...successfulAssets].sort();
    assert.ok(assets.includes(prefix + 'composeApp.js'), 'JavaScript entry point did not load');
    assert.ok(assets.some(name => name.endsWith('.wasm')), 'Skiko Wasm did not load');
    assert.ok(assets.some(name => name.endsWith('roboto_regular.ttf')), 'regular font did not load');
    assert.deepEqual(failures, [], 'Browser errors');

    const jsWasmAndFontRequests = assets.filter(name => /\.(m?js|wasm|ttf)$/.test(name));
    const jsWasmGzipBytes = jsWasmAndFontRequests
        .filter(name => !name.endsWith('.ttf'))
        .reduce((sum, name) => sum + compressed.get(path.join(dist, name.slice(prefix.length))).length, 0);
    const report = {
        environment: values.environment, prefix, extraFontDelayMs: extraFontDelay,
        navigationReadyMs, overviewReadyMs, newsReadyMs, searchTextObservedMs,
        apiRequests: [...apiRequests].sort(),
        jsWasmGzipBytes, jsWasmAndFontRequests,
    };
    const output = JSON.stringify(report, null, 2) + '\n';
    if (values.output) await fs.writeFile(values.output, output);
    process.stdout.write(output);
} finally {
    socket?.close();
    server.close();
    if (browser && browser.exitCode === null && browser.pid) {
        browser.kill();
        await new Promise(resolve => browser.once('exit', resolve));
    }
    await fs.rm(userData, { recursive: true, force: true, maxRetries: 3 });
}

async function until(check, label) {
    const deadline = performance.now() + 30_000;
    do {
        const value = await check();
        if (value) return value;
        await wait(50);
    } while (performance.now() < deadline);
    throw Error(`Timed out waiting for ${label}`);
}
