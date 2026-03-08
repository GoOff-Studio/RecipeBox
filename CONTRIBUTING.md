# Contributing to RecipeBox

Thanks for your interest in contributing! GoOff Studio builds offline, open source apps — every contribution helps.

## Principles

- **Offline first** — the app must never require an internet connection to function
- **No tracking** — no analytics, crash reporters, or third-party SDKs that phone home
- **GrapheneOS compatible** — avoid Google Play Services dependencies

## Getting Started

1. Fork the repository
2. Create a feature branch: `git checkout -b feature/your-feature-name`
3. Make your changes
4. Test on a physical device if possible (emulator is fine for UI work)
5. Submit a pull request with a clear description of what you changed and why

## What We Welcome

- Bug fixes
- UI improvements
- New card templates
- Better ingredient parsing
- Translations
- Accessibility improvements
- Documentation

## What to Avoid

- Dependencies that require network access or Google Play Services
- Features that send data off-device
- Breaking changes to the .recipebox file format without a migration path

## Code Style

- Follow standard Kotlin conventions
- Jetpack Compose for all UI
- Keep ViewModels thin — logic belongs in the data layer
- No internet permission — if a feature requires it, it's out of scope

## Reporting Issues

Open an issue on GitHub with as much detail as possible. Screenshots and steps to reproduce are very helpful.

## License

By contributing you agree that your code will be licensed under GPL v3.
