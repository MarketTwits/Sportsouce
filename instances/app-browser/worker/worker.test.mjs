import test from 'node:test';
import assert from 'node:assert/strict';
import worker from './src/index.mjs';

const origin = 'https://markettwits.github.io';
const src = 'https://cdn.sportsauce.ru/live/photo.jpg?v=2&name=a%20b';
const image = '/images/480?src=' + encodeURIComponent(src);
const pending = [];
function send(path, method = 'GET', headers = {}, body) {
  return worker.fetch(new Request('https://worker.example' + path, {
    method, headers: { Origin: origin, ...headers }, body,
  }), { ALLOWED_ORIGINS: origin }, { waitUntil: promise => pending.push(promise) });
}

test('rejects unknown origins, routes, methods, non-CDN and private URLs before fetching', async t => {
  const upstream = t.mock.method(globalThis, 'fetch', () => { throw Error('unexpected request'); });
  const denied = await send('/api/start', 'GET', { Origin: 'https://other.example' });
  assert.equal(denied.status, 403);
  assert.equal(denied.headers.get('Access-Control-Allow-Origin'), null);
  for (const [path, method] of [
    ['/api/admin'], ['/api//evil.example'], ['/api/start', 'DELETE'], [image, 'POST'],
    ['/images/481?src=' + encodeURIComponent(src)], [image + '&url=x'],
    ...['https://other.example/a.jpg', 'https://cdn.sportsauce.ru@other.example/a.jpg',
        'https://cdn.sportsauce.ru.evil.example/a.jpg', src + '&token=private', 'file:///photo.jpg']
      .map(value => ['/images/480?src=' + encodeURIComponent(value)]),
  ]) assert.equal((await send(path, method)).status, 404, path);
  assert.equal(upstream.mock.callCount(), 0);
});

test('preflight permits bearer and JSON on the requested route only', async () => {
  for (const [method, path] of [['GET','news'], ['GET','start/183'], ['GET','photo-archive/starts'],
    ['POST','authentication/log-in'], ['PUT','user/1'], ['PATCH','notifications/read-all'],
    ['DELETE','favorites'], ['POST','file/upload'], ['GET','product/01230254-b608-11ef-0a80-0c2c00324e2a']]) {
    const response = await send('/api/' + path, 'OPTIONS', { 'Access-Control-Request-Method': method });
    assert.equal(response.status, 204, path);
    assert.equal(response.headers.get('Access-Control-Allow-Origin'), origin);
    assert.equal(response.headers.get('Access-Control-Allow-Methods'), method);
    assert.match(response.headers.get('Access-Control-Allow-Headers'), /Authorization/);
  }
  assert.equal((await send('/api/start', 'OPTIONS', { 'Access-Control-Request-Method': 'PUT' })).status, 404);
});

test('API preserves body, query and errors, never caches or forwards cookies or redirects', async t => {
  const calls = [];
  t.mock.method(globalThis, 'fetch', async (url, init) => {
    calls.push([url, init]);
    return new Response('{"message":"test"}', { status: 401, headers: {
      'Set-Cookie': 'example=1', 'Content-Type': 'application/json', 'Cache-Control': 'public',
    } });
  });
  const response = await send('/api/favorites?x=a%20b&x=2', 'DELETE', {
    Cookie: 'private=1', Authorization: 'Bearer test', 'Content-Type': 'application/json',
  }, '{"start":1}');
  const [[url, init]] = calls;
  assert.equal(url, 'https://api.sportsauce.ru/favorites?x=a%20b&x=2');
  assert.equal(init.redirect, 'manual');
  assert.equal(init.cache, 'no-store');
  assert.equal(init.headers.get('Cookie'), null);
  assert.equal(init.headers.get('Authorization'), 'Bearer test');
  assert.equal(await new Response(init.body).text(), '{"start":1}');
  assert.equal(response.status, 401);
  assert.equal(response.headers.get('Cache-Control'), 'no-store');
  assert.equal(response.headers.get('Set-Cookie'), null);
  assert.deepEqual(await response.json(), { message: 'test' });
});

test('only public WebP variants are cached and no authorization reaches imgproxy', async t => {
  const entries = new Map();
  globalThis.caches = { default: {
    match: async key => entries.get(key.url)?.clone(),
    put: async (key, value) => entries.set(key.url, value),
  }};
  t.after(() => { delete globalThis.caches; });
  const upstream = t.mock.method(globalThis, 'fetch', async () =>
    new Response('photo', { headers: { 'Content-Type': 'image/webp' } }));
  for (let i = 0; i < 2; i++) {
    const result = await send(image, 'GET', { Authorization: 'Bearer test' });
    await Promise.all(pending);
    assert.equal(await result.text(), 'photo');
    assert.equal(result.headers.get('Access-Control-Allow-Origin'), origin);
  }
  assert.equal(upstream.mock.callCount(), 1);
  const [url, init] = upstream.mock.calls[0].arguments;
  assert.equal(url, 'https://img.sportsauce.ru/insecure/rs:fit:480:480/q:72/plain/https://cdn.sportsauce.ru/live/photo.jpg%3Fv%3D2%26name%3Da%2520b@webp');
  assert.equal(init.headers.get('Authorization'), null);
  upstream.mock.mockImplementation(async () => new Response('html'));
  assert.equal((await send(image.replace('/480', '/960'))).status, 502);
  assert.equal(entries.size, 1);
});
