# Changelog

All notable changes to **Create: Horns & Whistles** are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this
project follows [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [0.1.1] - 2026-12-17

### Added

- **Engineer's Goggles pitch tooltip** — Looking at any placed horn (including either half of 2-block horns) while wearing Engineer's Goggles now displays the current `Pitch` in Create's overlay, replacing the actionbar message.

### Changed

- **All horns work as train whistles** — Every horn (and any new horn by default) now responds to Create's train whistle controls (**Sprint** at **Train Controls**) and automatic scheduled arrival announcements, instead of only the three Heavy horns.
- **Immediate pitch preview restart** — Right-clicking a horn with a Wrench while its previous preview or tap cycle is still playing now interrupts the current cycle, advances to the next pitch, and immediately plays and animates the new preview.

### Fixed

- **Super Glue on 2-block horns** — Fixed **Cargo Ship Foghorn** and **Airship Tyfon** failing to attach to Create contraptions and trains with Super Glue (`PushReaction.BLOCK`), keeping both halves attached together and intact across assembly and disassembly.

## [0.1.0] - 2026-12-16

### Added

- Initial release with **12 mechanical horns across 4 tiers** (Light, Medium, Heavy, Colossal), each with custom 3D models, spring-damper animations, particles, and 3–5 selectable pitch notes tuned with a Wrench.
- **Handheld support** for **Bike Bell** and **Bulb Horn** (Right-Click in air) and **2-block multiblock** support for **Cargo Ship Foghorn** and **Airship Tyfon**, plus a muffled underwater alarm mode for **Submarine Klaxon**.
- **Long-range spatial audio** with `start` / `loop` / `end` crossfades, distance rolloff, and client/server configuration.
- **Create & Create Aeronautics / Sable integration** — Moving contraptions, trains (manual whistle + scheduled arrival announcements + contraption redstone), vehicle horn key (`H`), and Sublevel seating support.
- **World effects** — Nearby animals look or flee, sleeping villagers and players wake up, and Colossal horns gently shake the camera at close range.
