# SauceIcons

Run `python3 tools/icons/generate.py` from the repository root after changing the local SVG sprites. Commit the sprite and the generated Kotlin together. Generation needs only Python 3 and runs outside Gradle. The app builds and caches each ImageVector on first use.

The source of tabler.svg is [Tabler Icons v3.59.0](https://github.com/tabler/tabler-icons/tree/v3.59.0) by Paweł Kuna, from the normalized paths in [Iconify JSON 2.2.570](https://www.npmjs.com/package/@iconify/json/v/2.2.570). The [MIT notice](../../components/core/ui/src/commonMain/composeResources/files/licenses/tabler_icons_mit.txt) ships in Compose resources. Each symbol records the original identifier in data-source. Adaptations include the 1.8-unit stroke, logical direction, a rounded nose and shorter fold on Send, and filled states sharing a single outline.

Each symbol has a 24 × 24 viewBox and contains only paths. Flatten groups and transforms before importing. Use a solid monochrome fill or the round outline in the existing samples. Mark directional symbols with data-mirror. Use data-filled to create a second state with the same silhouette. Check the result in the component catalog at small sizes, in both layout directions and in all three themes.

sportsauce.svg contains the project's sport pictograms and active states for profile and timeline. The latter two follow the geometry of the Tabler user-circle and timeline signs. Direction follows the logical reading order only where the feature uses a directional icon.
