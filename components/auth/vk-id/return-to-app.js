// Run on the official homepage before the router and analytics handle the URL.
(() => {
    const site = new URL(location.href);
    const packages = new Map([
        ["https://sportsauce.ru", "com.markettwits.sportsouce"],
        ["https://dev.sportsauce.ru", "com.markettwits.sportsouce.dev"],
    ]);
    if (!packages.has(site.origin) || site.pathname !== "/") return;

    const fragment = new URLSearchParams(site.hash.slice(1));
    const query = site.searchParams.has("state") ? site.searchParams : fragment;
    const state = query.get("state") ?? "";
    const desktop = /^d_(\d{4,5})_[A-Za-z0-9_-]{43}$/.exec(state);
    const android = /^a_[A-Za-z0-9_-]{43}$/.test(state);
    if (!desktop && !android) return;
    if (query.getAll("state").length !== 1 || (site.searchParams.has("state") && fragment.has("state"))) return;

    if (query.has("error") && (query.has("code") || query.has("device_id"))) return;

    const result = new URLSearchParams({ state });
    const fields = query.has("error") ? ["error"] : ["code", "device_id"];
    for (const field of fields) {
        if (query.getAll(field).length !== 1 || !query.get(field)) return;
        result.set(field, query.get(field));
    }

    if (desktop) {
        const port = Number(desktop[1]);
        if (port < 1024 || port > 65535) return;
        history.replaceState(null, "", "/");
        location.replace("http://127.0.0.1:" + port + "/oauth/vk?" + result);
        return;
    }

    // Android browsers require a user gesture to open an app after a redirect.
    history.replaceState(null, "", "/");
    const showReturnLink = () => {
        const link = document.createElement("a");
        link.textContent = "Вернуться в приложение СпортСоюза";
        link.href = "intent://" + site.host + "/blank.html?" + result +
            "#Intent;scheme=https;package=" + packages.get(site.origin) + ";end";
        link.rel = "noreferrer";
        document.body.prepend(link);
    };
    if (document.body) showReturnLink();
    else document.addEventListener("DOMContentLoaded", showReturnLink, { once: true });
})();
