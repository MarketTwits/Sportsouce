import { strict as assert } from "node:assert";
import { readFileSync } from "node:fs";
import { test } from "node:test";
import { runInNewContext } from "node:vm";

const script = readFileSync(new URL("./return-to-app.js", import.meta.url), "utf8");
const nonce = "x".repeat(43);

function visit(href) {
    const actions = [];
    runInNewContext(script, {
        URL, URLSearchParams,
        location: { href, replace: url => actions.push(url) },
        history: { replaceState: (_, __, url) => actions.push(url) },
        document: { createElement: () => ({}), body: { prepend: link => actions.push(link.href) } },
    });
    return actions;
}

test("desktop receives only the one-time code and device from the official site", () => {
    const params = `state=d_52345_${nonce}&code=a%2Bb&device_id=123`;
    assert.deepEqual(visit(`https://sportsauce.ru/?${params}&access_token=ignored`),
        ["/", `http://127.0.0.1:52345/oauth/vk?${params}`]);
});

test("Android return uses the package and HTTPS host of the selected environment", () => {
    for (const dev of [true, false]) {
        const host = dev ? "dev.sportsauce.ru" : "sportsauce.ru";
        const params = `state=a_${nonce}&error=access_denied`;
        const pkg = "com.markettwits.sportsouce" + (dev ? ".dev" : "");
        assert.deepEqual(visit(`https://${host}/#${params}`),
            ["/", `intent://${host}/blank.html?${params}#Intent;scheme=https;package=${pkg};end`]);
    }
});

test("ordinary site logins, invalid messages and other domains stay untouched", () => {
    const callback = `?state=d_52345_${nonce}&code=test&device_id=device`;
    for (const href of [
        "https://sportsauce.ru/?state=web&code=code&device_id=device",
        "https://other.example/" + callback,
        "https://sportsauce.ru/news" + callback,
        "https://sportsauce.ru/" + callback.replace("52345", "65536"),
        "https://sportsauce.ru/" + callback + "&code=second",
        "https://sportsauce.ru/" + callback + "&error=access_denied",
        "https://sportsauce.ru/" + callback + "#state=second",
        "https://sportsauce.ru/" + callback + "&state=second",
    ]) assert.deepEqual(visit(href), []);
});
