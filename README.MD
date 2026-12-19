![Kotlin 2.5.0](https://img.shields.io/badge/Kotlin-2.5.0-blue?logo=kotlin)
![Android](https://img.shields.io/badge/platform-Android-6EDB8D.svg?style=flat)
![Desktop](https://img.shields.io/badge/platform-Desktop-DB413D.svg?style=flat)
![Web](https://img.shields.io/badge/platform-Web-FDD835.svg?style=flat)

# SportSauce

Find a race on [sportsauce.ru](https://sportsauce.ru), choose a distance, and register with SportSauce. After the race, check your finish time and splits. Between events, browse club training sessions and shop for gear.

![SportSauce on a tablet and phone alongside photos of the ski team and coaches.](.github/images/sportsauce.webp)

## Download

<a href="https://play.google.com/store/apps/details?id=com.markettwits.sportsouce"><img alt="Get it on Google Play" src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" width="200"></a>
<a href="https://github.com/MarketTwits/Sportsouce/releases"><img alt="Get SportSauce on GitHub Releases" src=".github/images/github.svg" width="200"></a>

## Tech Stack 📚

SportSauce shares application logic and UI through [Kotlin Multiplatform](https://kotlinlang.org/multiplatform/) and [Compose Multiplatform](https://www.jetbrains.com/compose-multiplatform/).

- [Decompose](https://github.com/arkivanov/Decompose) handles navigation and component lifecycles.
- [Ktor](https://ktor.io/) and [Kotlin Coroutines](https://github.com/Kotlin/kotlinx.coroutines) power asynchronous API calls.
- [Coil](https://coil-kt.github.io/coil/) loads images, and [Koin](https://insert-koin.io/) provides dependency injection.

See the [version catalog](gradle/libs.versions.toml) for the current toolchain and library versions.
