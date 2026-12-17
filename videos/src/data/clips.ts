export const VIDEO_FPS = 60;
export const VIDEO_WIDTH = 1080;
export const VIDEO_HEIGHT = 1920;

export const secToFrames = (seconds: number): number =>
  Math.round(seconds * VIDEO_FPS);

export type TierKey = 'light' | 'medium' | 'heavy' | 'colossal';

export interface TierTheme {
  label: string;
  accent: string;
  wash: string;
  tint: string;
}

export const TIER_COLORS: Record<TierKey, TierTheme> = {
  light: {
    label: 'Light',
    accent: '#86C9A8',
    wash: '#E9F5EE',
    tint: '#DDF0E5',
  },
  medium: {
    label: 'Medium',
    accent: '#EFAA7C',
    wash: '#FCEEE2',
    tint: '#FAE3CF',
  },
  heavy: {
    label: 'Heavy',
    accent: '#A99DE3',
    wash: '#F0EDFA',
    tint: '#E7E2F7',
  },
  colossal: {
    label: 'Colossal',
    accent: '#86BCE2',
    wash: '#EAF2F9',
    tint: '#DBEAF5',
  },
};

export type ClipCategory =
  | 'tier1'
  | 'tier2'
  | 'tier3'
  | 'tier4'
  | 'wrench'
  | 'range'
  | 'logo';

export interface HornMeta {
  displayName: string;
  tierKey: TierKey;
  rangeBlocks: number;
  description: string;
  iconFile: string;
}

export const HORN_META: Record<string, HornMeta> = {
  t1_bike_bell: {
    displayName: 'Bike Bell',
    tierKey: 'light',
    rangeBlocks: 24,
    description:
      'Chrome dome, brass thumb lever. Ring it on a wall or straight from your hand.',
    iconFile: 'icons/bike_bell_up.png',
  },
  t1_bulb_horn: {
    displayName: 'Bulb Horn',
    tierKey: 'light',
    rangeBlocks: 28,
    description:
      'Squeeze the rubber bulb for a proper clown-car honk. Works from your hand too.',
    iconFile: 'icons/bulb_horn.png',
  },
  t1_scooter_beep: {
    displayName: 'Scooter Horn',
    tierKey: 'light',
    rangeBlocks: 32,
    description:
      'A compact grille disc with a copper coil. Short, bright and a little impatient.',
    iconFile: 'icons/scooter_beep.png',
  },
  t2_klaxon_horn: {
    displayName: 'Classic Klaxon',
    tierKey: 'medium',
    rangeBlocks: 64,
    description:
      'Brass cone, motor drum, open cage. Watch the rotor spin while it goes awooga.',
    iconFile: 'icons/klaxon_horn.png',
  },
  t2_car_dual_horn: {
    displayName: 'Dual Snail Horn',
    tierKey: 'medium',
    rangeBlocks: 72,
    description:
      'Two coiled snail horns, one low and one high, honking in close harmony.',
    iconFile: 'icons/car_dual_horn.png',
  },
  t2_brass_bugle: {
    displayName: 'Coiled Brass Bugle',
    tierKey: 'medium',
    rangeBlocks: 80,
    description:
      'A looped coaching bugle with a rotary valve. Fanfare included, horse optional.',
    iconFile: 'icons/brass_bugle.png',
  },
  t3_truck_airhorn: {
    displayName: 'Dual Truck Air Horn',
    tierKey: 'heavy',
    rangeBlocks: 160,
    description:
      'Twin chrome trumpets. The weather caps flip open every time it blows.',
    iconFile: 'icons/truck_airhorn.png',
  },
  t3_diesel_train_horn: {
    displayName: '5-Chime Train Horn',
    tierKey: 'heavy',
    rangeBlocks: 200,
    description:
      'Five chimes on a cast-iron manifold, made for level crossings and long goodbyes.',
    iconFile: 'icons/diesel_train_horn.png',
  },
  t3_steam_chime_whistle: {
    displayName: 'Multi-Tone Steam Whistle',
    tierKey: 'heavy',
    rangeBlocks: 192,
    description:
      'Three brass chambers on a steam chest. Pull the arm and let off some steam.',
    iconFile: 'icons/steam_chime_whistle.png',
  },
  t4_ship_foghorn: {
    displayName: 'Cargo Ship Foghorn',
    tierKey: 'colossal',
    rangeBlocks: 384,
    description:
      'A copper bell driven by a piston diaphragm. Long, loud and impossible to miss.',
    iconFile: 'icons/ship_foghorn.png',
  },
  t4_airship_tyfon: {
    displayName: 'Airship Tyfon',
    tierKey: 'colossal',
    rangeBlocks: 448,
    description:
      'Twin brass resonators on a pressure tank. Yes, the gauge needle really moves.',
    iconFile: 'icons/airship_tyfon.png',
  },
  t4_submarine_klaxon: {
    displayName: 'Submarine Klaxon',
    tierKey: 'colossal',
    rangeBlocks: 320,
    description:
      'Louvers, red beacon, fully watertight. Sounds muffled from dry land when it dives.',
    iconFile: 'icons/submarine_klaxon.png',
  },
};

export interface RawClip {
  index: number;
  id: string;
  title: string;
  category: ClipCategory;
  startSec: number;
  endSec: number;
  durationSec: number;
}

export const RAW_CLIPS: RawClip[] = [
  {
    index: 1,
    id: 't1_bike_bell',
    title: 'Tier 1 - Bike Bell (3x)',
    category: 'tier1',
    startSec: 1.004,
    endSec: 7.302,
    durationSec: 6.3,
  },
  {
    index: 2,
    id: 't1_bulb_horn',
    title: 'Tier 1 - Bulb Horn (3x)',
    category: 'tier1',
    startSec: 8.3,
    endSec: 13.454,
    durationSec: 5.15,
  },
  {
    index: 3,
    id: 't1_scooter_beep',
    title: 'Tier 1 - Scooter Horn (3x)',
    category: 'tier1',
    startSec: 14.453,
    endSec: 20.906,
    durationSec: 6.45,
  },
  {
    index: 4,
    id: 't2_klaxon_horn',
    title: 'Tier 2 - Classic Klaxon (5s)',
    category: 'tier2',
    startSec: 21.907,
    endSec: 29.749,
    durationSec: 7.84,
  },
  {
    index: 5,
    id: 't2_car_dual_horn',
    title: 'Tier 2 - Dual Snail Horn (5s)',
    category: 'tier2',
    startSec: 30.749,
    endSec: 38.302,
    durationSec: 7.55,
  },
  {
    index: 6,
    id: 't2_brass_bugle',
    title: 'Tier 2 - Coiled Brass Bugle (5s)',
    category: 'tier2',
    startSec: 39.302,
    endSec: 47.206,
    durationSec: 7.9,
  },
  {
    index: 7,
    id: 't3_truck_airhorn',
    title: 'Tier 3 - Dual Truck Air Horn (5s)',
    category: 'tier3',
    startSec: 48.205,
    endSec: 56.407,
    durationSec: 8.2,
  },
  {
    index: 8,
    id: 't3_diesel_train_horn',
    title: 'Tier 3 - 5-Chime Train Horn (5s)',
    category: 'tier3',
    startSec: 57.401,
    endSec: 66.2,
    durationSec: 8.8,
  },
  {
    index: 9,
    id: 't3_steam_chime_whistle',
    title: 'Tier 3 - Multi-Tone Steam Whistle (5s)',
    category: 'tier3',
    startSec: 67.204,
    endSec: 76.804,
    durationSec: 9.6,
  },
  {
    index: 10,
    id: 't4_ship_foghorn',
    title: 'Tier 4 - Cargo Ship Foghorn (5s)',
    category: 'tier4',
    startSec: 77.806,
    endSec: 87.205,
    durationSec: 9.4,
  },
  {
    index: 11,
    id: 't4_airship_tyfon',
    title: 'Tier 4 - Airship Tyfon (5s)',
    category: 'tier4',
    startSec: 88.2,
    endSec: 98.304,
    durationSec: 10.1,
  },
  {
    index: 12,
    id: 't4_submarine_klaxon',
    title: 'Tier 4 - Submarine Klaxon (5s)',
    category: 'tier4',
    startSec: 99.308,
    endSec: 107.805,
    durationSec: 8.5,
  },
  {
    index: 13,
    id: 'wrench_t1',
    title: 'Wrench Pitch - Tier 1 (Bulb Horn)',
    category: 'wrench',
    startSec: 108.799,
    endSec: 114.152,
    durationSec: 5.35,
  },
  {
    index: 14,
    id: 'wrench_t2',
    title: 'Wrench Pitch - Tier 2 (Coiled Brass Bugle)',
    category: 'wrench',
    startSec: 115.152,
    endSec: 126.201,
    durationSec: 11.05,
  },
  {
    index: 15,
    id: 'wrench_t3',
    title: 'Wrench Pitch - Tier 3 (5-Chime Train Horn)',
    category: 'wrench',
    startSec: 127.2,
    endSec: 146.006,
    durationSec: 18.81,
  },
  {
    index: 16,
    id: 'wrench_t4',
    title: 'Wrench Pitch - Tier 4 (Cargo Ship Foghorn)',
    category: 'wrench',
    startSec: 147.0,
    endSec: 162.956,
    durationSec: 15.96,
  },
  {
    index: 17,
    id: 'range_comparison',
    title: 'Range Demo - Tier 2 vs Tier 4 (5m -> 75m)',
    category: 'range',
    startSec: 164.948,
    endSec: 181.102,
    durationSec: 16.15,
  },
  {
    index: 18,
    id: 'logo_ship_foghorn',
    title: 'Logo - Cargo Ship Foghorn (Button Pulse)',
    category: 'logo',
    startSec: 182.105,
    endSec: 187.505,
    durationSec: 5.4,
  },
];
