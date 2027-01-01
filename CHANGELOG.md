# Changelog

All notable changes to Create: Horns & Whistles are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this
project follows [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [0.3.2] - 2027-01-01

### Fixed

- The buttons, levers and switches of a Loconautics dashboard can now be bound straight to a horn, with Sneak + Right-Click, like they already could to a piston. It works for every horn, and on either half of the two-block ones.

## [0.3.1] - 2026-12-30

### Fixed

- Horns placed on the floor or ceiling now turn to match the way you are facing, instead of always standing the same way.

## [0.3.0] - 2026-12-28

### Added

- **Minecraft 1.20.1 on Forge and Fabric** — All 15 horns, the tuning screen, train whistles and the vehicle key, for Create 6.0.8 on Forge and Create Fabric 6.0.8.1 (build 1744) on Fabric, or newer. **Sable**, **Create Aeronautics** and **Loconautics** stay on 1.21.1.
- **Three new horns** — The Heavy **Ocean Liner Whistle** bellows through three bells and the Heavy **British Twin Whistle** shrieks through two, all trembling with the steam, and the Colossal **Jericho Siren** spins its propeller up into a rising wail heard from up to 448 blocks away. All three are made with Mechanical Crafters.
- **Speed mode for the Jericho Siren** — On a **Create Aeronautics** vehicle, the siren can sound with the airspeed, from 15 blocks/s up to full strength at 35, until a redstone signal disengages it. Pick **Redstone** (the default) or **Speed** on its tuning screen, where a button makes the signal engage it instead.
- **Tuning screen** — Right-clicking a placed horn with a Wrench now opens a screen instead of moving to the next note, with 25 notes, 4 chords and a preview of each note (`advancedTuningPanel` in the client config shows musical names). Pointing the Wrench at a horn shows its tuning, a Clipboard copies it, and horns in existing worlds move to the closest new note.
- **More on Engineer's Goggles** — They now show a horn's note, chord and blast style, and the airspeed and state of a **Jericho Siren** in Speed.
- **Blast styles** — Horns that can sustain can be set to **Short** (one toot), **Normal** (sounds while powered or held) or **Expressive** (follows the redstone signal strength).
- **Two-handed Bike Bell animation** — Ringing a held **Bike Bell** now raises it in front of you while your other hand pulls the lever, in first and third person, and other players see it too. Hold right-click to keep ringing.
- **Doppler effect** — Horns sound higher while approaching you and lower while moving away, whether the horn, you, or both are moving. Everyone riding the same vehicle keeps hearing the normal note. Turn it off or adjust it with `dopplerEnabled` and `dopplerStrength` in the client config.

### Changed

- **New sounds for every horn** — Each note now has its own sound, so low and high notes keep the horn's character and length, and Light, Medium and Heavy horns are quieter so the Colossal ones stand out.

    > That's why the file size of the jar has increased.

- **Visual polish for the 12 original horns** — Remade models and textures to better fit the look of Minecraft and Create, with simpler shapes, clearer materials, and cleaner moving parts. The **Multi-Tone Steam Whistle** and the **Dual Truck Air Horn** now point up in the inventory.
- **Selection outlines** — The outline now follows each horn's shape, so you can target blocks through its gaps. The **Bulb Horn**'s collision follows its shape too.
- **Many horns at once** — Vehicles with dozens of horns now use far less network traffic and no longer crowd out other game sounds.

### Fixed

- **Stuttering horns on moving vehicles** — A horn on the vehicle you are riding no longer flutters from ear to ear, whichever way you look and however fast you go.
- Right-clicking a placed horn now sounds it.
- Horns on distant vehicles no longer keep drifting away after the vehicle stops.
- Horns on moving contraptions and vehicles now sound muffled underwater, and the **Submarine Klaxon** releases bubbles there, like placed horns do.
- A horn held with the vehicle horn controls no longer stops when its redstone signal turns off.
- Setting `tier4MaxConcurrent` to 0 now removes the limit on Colossal horns instead of silencing them.
- The puff from a placed **Bulb Horn** no longer hides its mouth.

## [0.2.0] - 2026-12-20

### Added

- Horns now work with Loconautics' Analog Train Controls, boiler whistle controls, and scheduled arrival announcements.

## [0.1.2] - 2026-12-18

### Changed

- **Bulb Horn handheld use** — Holding right-click now repeats the horn's short ring with a matching squeeze animation; holding a Bulb Horn in each hand produces an alternating two-beat pattern.

## [0.1.1] - 2026-12-17

### Added

- **Engineer's Goggles pitch tooltip** — Looking at a placed horn (or either block of a 2-block horn) while wearing Engineer's Goggles now shows its current pitch in the Create overlay, replacing the on-screen message when tuning.

### Changed

- **All horns work as train whistles** — Every horn now responds to the train whistle key (**Sprint** at **Train Controls**) and automatic scheduled arrival announcements, instead of only the three Heavy horns.
- **Immediate pitch preview on retuning** — Right-clicking a horn with a Wrench while it is still playing a previous preview now cuts that preview short, switches to the next pitch, and immediately plays and animates the new preview.

### Fixed

- **Super Glue on 2-block horns** — Fixed **Cargo Ship Foghorn** and **Airship Tyfon** failing to attach to Create contraptions and trains with Super Glue; both halves now stay together when assembled and disassembled.

## [0.1.0] - 2026-12-16

### Added

- **12 mechanical horns across 4 tiers** (Light, Medium, Heavy, and Colossal), each with its own 3D model, moving parts, particles, and 3–5 selectable pitch notes tuned with a Wrench.
- **Handheld horns and multiblocks** — **Bike Bell** and **Bulb Horn** can be sounded straight from your hand, **Cargo Ship Foghorn** and **Airship Tyfon** span 2 blocks, and **Submarine Klaxon** plays a muffled underwater alarm when submerged.
- **Long-range spatial audio** — Horns sustain smoothly while powered or held, trail off naturally when released, and carry up to 448 blocks depending on tier, with client and server options in `create_horns-client.toml` and `create_horns-server.toml`.
- **Create & Create Aeronautics integration** — Horns work on moving contraptions and trains (triggered by contraption redstone, train whistle controls, scheduled station arrivals, or the **`H`** **Vehicle Horn** keybind) as well as Create Aeronautics vehicles.
- **World effects** — Nearby animals look or flee, sleeping villagers and players wake up, and Colossal horns gently shake the camera at close range.
