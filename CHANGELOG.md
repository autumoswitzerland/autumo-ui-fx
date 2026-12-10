# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.3.0] - 2026-12-10

### Added
- **V2-style showcase registration panel**: Registration pane now uses a license file selection flow (`license.json`), decodes the signed payload, displays read-only license fields, and shows a country flag.
- **`FlagTextField` control**: New UI control used by the registration panel.
- **Language menu support entry**: Added `menu.Language` to framework message catalogs (en/de/pot) for language menu integration in applications.

### Changed
- **Registration action**: Registration action is a no-op showcase flow without real registration/server call.
- **README licensing text**: Corrected public showcase panel vs commercial registration description.
- **Version references**: Updated version references in build and GitHub workflow examples to 1.3.0.

### Fixed
- **Store props after finish**: Application properties are stored after finish (`3a6bc0c`).

### Removed
- **Unused ValidatorFX dependency**: Removed ValidatorFX and related references from build/README/THIRDPARTYLICENSES.
