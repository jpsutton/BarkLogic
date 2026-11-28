# BarkLogic

A dog-themed logic puzzle for Android. Place one dog in every row, every column and every colored region of the
board, and keep dogs from touching, even diagonally. Every puzzle has one solution you can reach by deduction.

BarkLogic is a working title. The game is in development and has no release yet. It is built from the spec in
[spec/](spec/README.md); start there. No ads, accounts or network access.

## Build

Needs JDK 21 and Android SDK platform 37, or Docker:

```bash
./gradlew test lint assembleRelease
scripts/docker-gradle.sh test lint assembleRelease   # same, in a container; no SDK needed
```

## Layout

- `app/src/main/java/io/github/jpsutton/barklogic/game/`: the rules, with no Android dependencies (`Level`,
  `Board`, `Rules`, `LevelBank`). JVM unit tests are in `app/src/test`.
- `.../solver/`: the deduction solver (a port of `tools/levelgen/solver.py`) and the hints built on it.
- `.../ui/`: Jetpack Compose screens and the `GameViewModel`. `.../data/Store.kt`: the current level and settings.
- `data/levels/bank.json`: the level bank. Gradle packages it into the app as the asset `levels/bank.json`.
- `tools/levelgen/`: Python tools that generate and validate level banks (see [spec/tools.md](spec/tools.md)).
- `spec/`: the game spec.
- `packaging/fdroid/`: F-Droid metadata and icon. `scripts/ci/`: release scripts.

## Branches and releases

Changes go feature branch -> pull request into `staging` (static checks only, no build) -> pull request
`staging` -> `release`. The `release` pull request runs the tests, lint and release build (`build.yml`). Merge it with
"Create a merge commit" after bumping `VERSION_NAME` in `gradle.properties`; `release.yml` then signs that build's
APK without rebuilding, tags `v<version>`, creates a GitHub release and updates the F-Droid repository on the
`gh-pages` branch.

### Release keys

`release.yml` needs these repository secrets (base64 PKCS12 keystores and their passwords):

- `BARKLOGIC_APK_KEYSTORE`, `BARKLOGIC_APK_KEYSTORE_PASS`: signs the APK. Android refuses an update signed by a
  different key, so this key must never change or be lost.
- `BARKLOGIC_FDROID_KEYSTORE`, `BARKLOGIC_FDROID_KEYSTORE_PASS`: signs the F-Droid index; its fingerprint is what
  clients pin. Alias `barklogic-fdroid`.

## License

MIT, see [LICENSE](LICENSE).
