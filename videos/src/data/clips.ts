import ranges from './shorter.json';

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

export const clipLength = (id: keyof typeof ranges) => {
  const [start, end] = ranges[id];
  return end - start;
};
