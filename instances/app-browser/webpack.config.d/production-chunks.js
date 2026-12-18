if (config.mode === "production") {
    // Keep composeApp.js at the same URL for the HTML and the web updater.
    const [appEntry] = config.entry.main;
    config.resolve.alias = { ...config.resolve.alias, "sportsauce-app$": appEntry };
    const bootstrap = 'import(/* webpackChunkName: "sportsauce" */ "sportsauce-app");';
    config.entry.main = [`data:text/javascript,${encodeURIComponent(bootstrap)}`];
    config.output.chunkFilename = "[name].[contenthash].js";

    // Skiko uses direct eval. A separate chunk lets Terser shorten app bindings
    // without renaming any bindings visible to the Skiko loader.
    config.optimization = {
        ...config.optimization,
        splitChunks: {
            cacheGroups: {
                skiko: {
                    test: /[\\/]skiko\.mjs$/,
                    name: "skiko",
                    chunks: "async",
                    enforce: true,
                },
            },
        },
    };
}
