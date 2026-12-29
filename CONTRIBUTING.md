# Contributing to MetaLens

Thanks for checking out **MetaLens** (`com.sanchit.metalens`)! Device reports, EXIF/XMP metadata improvements, UI fixes, and pull requests are welcome.

## Ways to Help

- **Questions & device feedback:** Share your setup or ideas in [GitHub Discussions](https://github.com/07essi/MetaLens/discussions).
- **Bugs & feature ideas:** Open an issue in [GitHub Issues](https://github.com/07essi/MetaLens/issues).
- **Pull requests:** Fork the repo, work on a feature branch, and open a PR against `main`.

## Local Setup

Requirements: **JDK 17** and an Android SDK configured via your local (gitignored) `local.properties` (`sdk.dir=...`) or Android Studio.

```bash
git clone https://github.com/07essi/MetaLens.git
cd MetaLens
chmod +x gradlew

# Run unit tests (matches GitHub Actions CI)
./gradlew testDebugUnitTest --no-daemon

# Build debug APKs
./gradlew assembleDebug
```

## Pull Request Checklist

- Keep changes focused and describe what changed (and which device/preset you tested on).
- Do **not** commit `local.properties`, signing keystores, `.env` files, or personal photos/location metadata.
- Ensure `./gradlew testDebugUnitTest --no-daemon` passes before opening a PR.

## License

By contributing, you agree that your contributions will be licensed under the repository's [MIT License](LICENSE).
