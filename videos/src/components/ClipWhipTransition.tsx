import React from 'react';
import {
  AbsoluteFill,
  Easing,
  Sequence,
  interpolate,
  staticFile,
  useCurrentFrame,
} from 'remotion';
import { HORN_META, HornMeta, TIER_COLORS, VIDEO_WIDTH } from '../data/clips';
import { HornClipCard } from './HornClipCard';
import {
  BIKE_SKY_DESCENT_CLIP_FRAME,
  BIKE_SKY_LANDED_CLIP_FRAME,
  EXIT_START,
} from '../data/intro';

export const WHIP_TRANSITION_FRAMES = 14;

export interface HornClipConfig {
  id: string;
  startFrom: number;
  duration: number;
  fadeOutFrames: number;
  /** Local frame where the toast slides in (default: right away). */
  toastEnterAt?: number;
}

// The Bike Bell take opens on the in-game sky (the title intro plays over it): offset it so the camera starts
// craning down exactly at EXIT_START, and keep the old cut point (185 frames after the first ring, clip f532).
const BIKE_START_FROM = BIKE_SKY_DESCENT_CLIP_FRAME - EXIT_START;
const BIKE_CUT_CLIP_FRAME = 532 + 185;

const SHOWCASE_HORNS: HornClipConfig[] = [
  {
    id: 't1_bike_bell',
    startFrom: BIKE_START_FROM,
    duration: BIKE_CUT_CLIP_FRAME - BIKE_START_FROM,
    fadeOutFrames: 6,
    toastEnterAt: BIKE_SKY_LANDED_CLIP_FRAME - BIKE_START_FROM,
  },
  { id: 't1_bulb_horn', startFrom: 12, duration: 192, fadeOutFrames: 6 },
  { id: 't1_scooter_beep', startFrom: 16, duration: 238, fadeOutFrames: 6 },
  { id: 't2_klaxon_horn', startFrom: 17, duration: 406, fadeOutFrames: 6 },
  { id: 't2_car_dual_horn', startFrom: 9, duration: 412, fadeOutFrames: 6 },
  { id: 't2_brass_bugle', startFrom: 17, duration: 409, fadeOutFrames: 6 },
  { id: 't3_truck_airhorn', startFrom: 14, duration: 414, fadeOutFrames: 6 },
  { id: 't3_diesel_train_horn', startFrom: 13, duration: 426, fadeOutFrames: 6 },
  {
    id: 't3_steam_chime_whistle',
    startFrom: 17,
    duration: 439,
    fadeOutFrames: 6,
  },
  { id: 't4_ship_foghorn', startFrom: 14, duration: 448, fadeOutFrames: 6 },
  { id: 't4_airship_tyfon', startFrom: 15, duration: 459, fadeOutFrames: 6 },
  { id: 't4_submarine_klaxon', startFrom: 16, duration: 428, fadeOutFrames: 6 },
];

export interface ScheduledClip extends HornClipConfig {
  from: number;
  end: number;
  meta: HornMeta;
}

export const SCHEDULED_CLIPS: ScheduledClip[] = SHOWCASE_HORNS.reduce<ScheduledClip[]>(
  (acc, item, index) => {
    const from =
      index === 0 ? 0 : acc[index - 1].end - WHIP_TRANSITION_FRAMES;
    const end = from + item.duration;
    acc.push({
      ...item,
      from,
      end,
      meta: HORN_META[item.id],
    });
    return acc;
  },
  [],
);

export const CONTENT_DURATION_FRAMES =
  SCHEDULED_CLIPS[SCHEDULED_CLIPS.length - 1].end;

export const ClipWhipTransition: React.FC = () => {
  const frame = useCurrentFrame();

  // Detect active overlapping whip-slide transition (if any)
  let activeTransition: {
    progress: number;
    accentColor: string;
  } | null = null;

  for (let i = 1; i < SCHEDULED_CLIPS.length; i++) {
    const incoming = SCHEDULED_CLIPS[i];
    const transitionStart = incoming.from;
    const transitionEnd = incoming.from + WHIP_TRANSITION_FRAMES;
    if (frame >= transitionStart && frame <= transitionEnd) {
      const raw = interpolate(frame, [transitionStart, transitionEnd], [0, 1], {
        extrapolateLeft: 'clamp',
        extrapolateRight: 'clamp',
      });
      activeTransition = {
        progress: Easing.inOut(Easing.cubic)(raw),
        accentColor: TIER_COLORS[incoming.meta.tierKey].accent,
      };
      break;
    }
  }

  const seamX = activeTransition
    ? (1 - activeTransition.progress) * VIDEO_WIDTH
    : 0;
  const emblemRotation = activeTransition
    ? interpolate(activeTransition.progress, [0, 1], [0, 180])
    : 0;

  return (
    <AbsoluteFill style={{ backgroundColor: '#161412', overflow: 'hidden' }}>
      {SCHEDULED_CLIPS.map((clip, i) => {
        if (frame < clip.from || frame >= clip.end) {
          return null;
        }

        const nextClip = SCHEDULED_CLIPS[i + 1];
        const isOutgoing =
          nextClip !== undefined &&
          frame >= nextClip.from &&
          frame <= clip.end;
        const isIncoming =
          i > 0 && frame < clip.from + WHIP_TRANSITION_FRAMES;

        let translateX = 0;
        let scale = 1;
        let brightness = 1;

        if (isOutgoing && activeTransition) {
          translateX = interpolate(
            activeTransition.progress,
            [0, 1],
            [0, -VIDEO_WIDTH],
          );
          scale = interpolate(activeTransition.progress, [0, 1], [1, 0.94]);
          brightness = interpolate(
            activeTransition.progress,
            [0, 1],
            [1, 0.86],
          );
        } else if (isIncoming && activeTransition) {
          translateX = interpolate(
            activeTransition.progress,
            [0, 1],
            [VIDEO_WIDTH, 0],
          );
          scale = interpolate(
            activeTransition.progress,
            [0, 0.85, 1],
            [0.94, 1.01, 1],
          );
        }

        return (
          <Sequence
            key={clip.id}
            from={clip.from}
            durationInFrames={clip.duration}
          >
            <AbsoluteFill
              style={{
                transform: `translateX(${translateX}px) scale(${scale})`,
                filter:
                  brightness < 1 ? `brightness(${brightness})` : undefined,
              }}
            >
              <HornClipCard
                src={staticFile(`clips/${clip.id}.mp4`)}
                startFrom={clip.startFrom}
                durationInFrames={clip.duration}
                fadeOutFrames={clip.fadeOutFrames}
                iconSrc={clip.meta.iconFile}
                title={clip.meta.displayName}
                description={clip.meta.description}
                toastEnterAt={clip.toastEnterAt}
              />
            </AbsoluteFill>
          </Sequence>
        );
      })}

      {/* Mechanical Create-styled accent ribbon along the moving seam */}
      {activeTransition && (
        <AbsoluteFill style={{ pointerEvents: 'none' }}>
          <div
            style={{
              position: 'absolute',
              top: 0,
              bottom: 0,
              left: seamX - 18,
              width: 36,
              backgroundColor: activeTransition.accentColor,
              borderLeft: '4px solid #161412',
              borderRight: '4px solid #161412',
              boxShadow: '0 0 36px rgba(22, 20, 18, 0.55)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
            }}
          >
            <div
              style={{
                position: 'absolute',
                top: 0,
                bottom: 0,
                width: 8,
                backgroundColor: '#F4ECD0',
                opacity: 0.75,
              }}
            />
            <div
              style={{
                width: 68,
                height: 68,
                borderRadius: 14,
                backgroundColor: '#EFAA7C',
                border: '5px solid #161412',
                boxShadow: '0 6px 20px rgba(0, 0, 0, 0.4)',
                transform: `rotate(${45 + emblemRotation}deg)`,
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
              }}
            >
              <div
                style={{
                  width: 24,
                  height: 24,
                  borderRadius: 999,
                  backgroundColor: '#F4ECD0',
                  border: '3px solid #161412',
                }}
              />
            </div>
          </div>
        </AbsoluteFill>
      )}
    </AbsoluteFill>
  );
};
