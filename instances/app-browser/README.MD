# Sportsauce Web

Use `-Psportsauce.env=dev` for the Dev API and `-Psportsauce.env=prod` for the production API. The development server opens on port 8081 for Dev and port 8080 for Prod.

```sh
./gradlew :instances:app-browser:jsBrowserDevelopmentRun -Psportsauce.env=dev
```

From the repository root, build and measure the production distribution, then open it in headless Chrome under the same `/Sportsouce/` path as GitHub Pages.

```sh
python3 .github/scripts/measure_web_build.py --build
node .github/scripts/verify_web_distribution.mjs
```

The check requires Node.js 22+ and Chrome. Set `CHROME_BIN` if Chrome is installed at a different path. The probe uses a fresh browser profile and local fixtures for public API responses. The reports include total Gradle and Webpack time, raw and gzip-compressed JS/Wasm sizes, time until the overview controls and news content are available, and time until typed text appears in the accessibility tree. An up-to-date Webpack task has no compilation time in the report.

To check a Dev distribution, build with `jsBrowserDistribution -Psportsauce.env=dev` and pass `--environment dev` to the browser check. Both environments use the same output directory. You can compare existing packages with `--distribution` and reuse a plain-console Gradle build log with `measure_web_build.py --build-log`. For a repeatable font-loading comparison, pass the same `--extra-font-delay-ms` value to both browser runs.
