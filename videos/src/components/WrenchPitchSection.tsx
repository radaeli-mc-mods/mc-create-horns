import React from 'react';
import {
  AbsoluteFill,
  Easing,
  Freeze,
  OffthreadVideo,
  Sequence,
  interpolate,
  staticFile,
  useCurrentFrame,
} from 'remotion';
import { VIDEO_HEIGHT } from '../data/clips';
import { MinecraftToast, TOAST_BOTTOM_BORDER_CENTER_Y } from './MinecraftToast';

export const WRENCH_SHUTTER_FRAMES = 12;

const MINECRAFT_FONT = '"Minecraft", "Courier New", monospace';

interface WrenchTakeConfig {
  id: string;
  startFrom: number;
  duration: number;
  fadeOutFrames: number;
  totalNotes: number;
  /** Local frames (relative to take start) where Note 1 and Note 2 trigger */
  noteTriggerFrames: [number, number];
  /**
   * Local frame where the in-game camera starts craning up to the sky (re-recorded take with a sky outro).
   * The toast and pitch chip leave there; the take then holds the sky for the outro, built later on top.
   */
  skyFrom?: number;
  /** Frames to hold the take's last frame after it ends (the closing outro shot). */
  holdLastFrames?: number;
  /**
   * Jump cut that shortens the silent wait between the two notes: `frames` clip frames are dropped at local
   * frame `at` (picked where the shot is still, so the cut is invisible). `duration`, `noteTriggerFrames` and
   * `skyFrom` are given in uncut clip time; the cut is applied when the takes are scheduled.
   */
  cut?: { at: number; frames: number };
}

/** 2 consecutive tones (1 pitch shift) of each selected horn */
const WRENCH_TAKES: WrenchTakeConfig[] = [
  {
    id: 'wrench_t1',
    startFrom: 48,
    duration: 141,
    fadeOutFrames: 6,
    totalNotes: 3,
    noteTriggerFrames: [9, 93],
  }, // Bulb Horn: 1/3 -> 2/3 (2.35s)
  {
    id: 'wrench_t2',
    startFrom: 45,
    duration: 267,
    fadeOutFrames: 6,
    totalNotes: 4,
    noteTriggerFrames: [9, 174],
    cut: { at: 101, frames: 57 }, // 1.35 s pause -> 0.4 s
  }, // Coiled Brass Bugle: 1/4 -> 2/4 (4.45s)
  {
    id: 'wrench_t3',
    startFrom: 45,
    duration: 360,
    fadeOutFrames: 6,
    totalNotes: 5,
    noteTriggerFrames: [9, 243],
    cut: { at: 159, frames: 78 }, // 1.7 s pause -> 0.4 s
  }, // 5-Chime Train Horn: 1/5 -> 2/5 (6.00s)
  {
    id: 'wrench_t4',
    startFrom: 62,
    duration: 1050,
    fadeOutFrames: 6,
    totalNotes: 3,
    noteTriggerFrames: [9, 327],
    cut: { at: 254, frames: 61 }, // 1.4 s pause -> 0.4 s
    skyFrom: 610,
    holdLastFrames: 180, // the outro's final frame stays up 3 s longer
  }, // Cargo Ship Foghorn: 1/3 -> 2/3, crane up at clip f672 (local 610), sky held to clip f1112 (~5.0s)
];

interface ScheduledWrenchTake extends WrenchTakeConfig {
  from: number;
  end: number;
}

/** Applies a take's jump cut: frames after the cut move earlier by the dropped length. */
const applyCut = (take: WrenchTakeConfig): WrenchTakeConfig => {
  if (!take.cut) return take;
  const { at, frames } = take.cut;
  const shift = (f: number) => (f > at ? f - frames : f);
  return {
    ...take,
    duration: take.duration - frames,
    noteTriggerFrames: [
      shift(take.noteTriggerFrames[0]),
      shift(take.noteTriggerFrames[1]),
    ],
    skyFrom: take.skyFrom === undefined ? undefined : shift(take.skyFrom),
  };
};

const SCHEDULED_TAKES: ScheduledWrenchTake[] = WRENCH_TAKES.map(applyCut).reduce<
  ScheduledWrenchTake[]
>((acc, item, index) => {
  const from = index === 0 ? 0 : acc[index - 1].end - WRENCH_SHUTTER_FRAMES;
  const end = from + item.duration + (item.holdLastFrames ?? 0);
  acc.push({
    ...item,
    from,
    end,
  });
  return acc;
}, []);

export const WRENCH_SECTION_DURATION_FRAMES =
  SCHEDULED_TAKES[SCHEDULED_TAKES.length - 1].end;

/** Section frame where the last take's camera starts craning up to the sky (the outro starts there). */
const SKY_OUTRO_TAKE = SCHEDULED_TAKES.find((t) => t.skyFrom !== undefined);
export const WRENCH_SKY_OUTRO_FROM = SKY_OUTRO_TAKE
  ? SKY_OUTRO_TAKE.from + (SKY_OUTRO_TAKE.skyFrom ?? 0)
  : WRENCH_SECTION_DURATION_FRAMES;

/** Pixel-framed Minecraft pitch indicator chip, centred on the Wrench toast's bottom border (toast coordinates) */
const MinecraftPitchChip: React.FC<{
  step: number;
  totalNotes: number;
  pulse: number;
}> = ({ step, totalNotes, pulse }) => (
  <div
    style={{
      position: 'absolute',
      top: TOAST_BOTTOM_BORDER_CENTER_Y - 75 / 2,
      left: '50%',
      zIndex: 2,
      width: 280,
      height: 75,
      transform: `translateX(-50%) scale(${1 + pulse * 0.1})`,
      transformOrigin: 'center center',
      pointerEvents: 'none',
    }}
  >
    <svg
      width="280"
      height="75"
      viewBox="0 0 56 15"
      shapeRendering="crispEdges"
      style={{
        position: 'absolute',
        inset: 0,
        filter: 'drop-shadow(0 8px 16px rgba(0, 0, 0, 0.55))',
      }}
    >
      {/* Outer chamfered #000000 border */}
      <rect x="1" y="0" width="54" height="15" fill="#000000" />
      <rect x="0" y="1" width="56" height="13" fill="#000000" />
      {/* Grey bevel #555555 */}
      <rect x="1" y="1" width="54" height="13" fill="#555555" />
      {/* Inner #000000 seam */}
      <rect x="2" y="2" width="52" height="11" fill="#000000" />
      {/* Charcoal interior #212121 */}
      <rect x="3" y="3" width="50" height="9" fill="#212121" />
    </svg>
    <div
      style={{
        position: 'relative',
        zIndex: 1,
        width: '100%',
        height: '100%',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        fontFamily: MINECRAFT_FONT,
        fontSize: 34,
        color: '#FFFF00',
        textShadow: '4px 4px 0 #3F3F00',
      }}
    >
      Pitch {step}/{totalNotes}
    </div>
  </div>
);

export const WrenchPitchSection: React.FC = () => {
  const frame = useCurrentFrame();

  // Detect active vertical mechanical shutter transition between takes
  let activeShutterProgress: number | null = null;
  for (let i = 1; i < SCHEDULED_TAKES.length; i++) {
    const incoming = SCHEDULED_TAKES[i];
    const start = incoming.from;
    const end = incoming.from + WRENCH_SHUTTER_FRAMES;
    if (frame >= start && frame <= end) {
      const raw = interpolate(frame, [start, end], [0, 1], {
        extrapolateLeft: 'clamp',
        extrapolateRight: 'clamp',
      });
      activeShutterProgress = Easing.inOut(Easing.cubic)(raw);
      break;
    }
  }

  // Determine active take for the centered pitch chip (switch to incoming take halfway through shutter)
  let currentTake = SCHEDULED_TAKES[0];
  for (let i = 0; i < SCHEDULED_TAKES.length; i++) {
    const t = SCHEDULED_TAKES[i];
    const handoff =
      i === 0 ? 0 : t.from + Math.floor(WRENCH_SHUTTER_FRAMES / 2);
    if (frame >= handoff) {
      currentTake = t;
    }
  }

  const localTakeFrame = Math.max(0, frame - currentTake.from);
  // Section frame where the overlays leave for the sky outro (if the current take has one)
  const overlaysExitAt =
    currentTake.skyFrom !== undefined
      ? currentTake.from + currentTake.skyFrom
      : undefined;
  const currentStep =
    localTakeFrame >= currentTake.noteTriggerFrames[1] ? 2 : 1;

  let chipPulse = 0;
  for (const trig of currentTake.noteTriggerFrames) {
    const dt = localTakeFrame - trig;
    if (dt >= 0 && dt <= 14) {
      chipPulse = Math.max(
        chipPulse,
        interpolate(dt, [0, 3, 14], [0, 1, 0], {
          extrapolateLeft: 'clamp',
          extrapolateRight: 'clamp',
        }),
      );
    }
  }

  // Shutter blades open vertically from center (50% -> 0% top / 100% bottom)
  const insetPct =
    activeShutterProgress !== null
      ? interpolate(activeShutterProgress, [0, 1], [50, 0])
      : 0;
  const topRailY = (insetPct / 100) * VIDEO_HEIGHT;
  const bottomRailY = ((100 - insetPct) / 100) * VIDEO_HEIGHT;

  return (
    <AbsoluteFill style={{ backgroundColor: '#161412', overflow: 'hidden' }}>
      {SCHEDULED_TAKES.map((take, i) => {
        if (frame < take.from || frame >= take.end) {
          return null;
        }

        const nextTake = SCHEDULED_TAKES[i + 1];
        const isOutgoing =
          nextTake !== undefined && frame >= nextTake.from && frame <= take.end;
        const isIncoming = i > 0 && frame < take.from + WRENCH_SHUTTER_FRAMES;

        let scale = 1;
        let brightness = 1;
        let clipPath: string | undefined;

        if (isOutgoing && activeShutterProgress !== null) {
          scale = interpolate(activeShutterProgress, [0, 1], [1, 0.95]);
          brightness = interpolate(activeShutterProgress, [0, 1], [1, 0.72]);
        } else if (isIncoming && activeShutterProgress !== null) {
          scale = interpolate(activeShutterProgress, [0, 1], [1.06, 1]);
          clipPath = `inset(${insetPct.toFixed(2)}% 0% ${insetPct.toFixed(2)}% 0%)`;
        }

        const safeFade = Math.min(
          Math.max(0, take.fadeOutFrames),
          take.duration - 1,
        );

        return (
          <Sequence
            key={take.id}
            from={take.from}
            durationInFrames={take.duration + (take.holdLastFrames ?? 0)}
          >
            <AbsoluteFill
              style={{
                clipPath,
                transform: scale !== 1 ? `scale(${scale})` : undefined,
                filter:
                  brightness < 1 ? `brightness(${brightness})` : undefined,
              }}
            >
              <Freeze
                frame={take.duration - 1}
                active={frame - take.from >= take.duration}
              >
                {(take.cut
                  ? [
                      { from: 0, length: take.cut.at, skip: 0 },
                      {
                        from: take.cut.at,
                        length: take.duration - take.cut.at,
                        skip: take.cut.frames,
                      },
                    ]
                  : [{ from: 0, length: take.duration, skip: 0 }]
                ).map((piece) => (
                  <Sequence
                    key={piece.from}
                    from={piece.from}
                    durationInFrames={
                      piece.from + piece.length >= take.duration
                        ? piece.length + (take.holdLastFrames ?? 0)
                        : piece.length
                    }
                  >
                    <OffthreadVideo
                      src={staticFile(`clips/${take.id}.mp4`)}
                      startFrom={take.startFrom + piece.from + piece.skip}
                      volume={(f) => {
                        const t = f + piece.from; // take-local frame
                        const fadeIn = interpolate(t, [0, 4], [0, 1], {
                          extrapolateLeft: 'clamp',
                          extrapolateRight: 'clamp',
                        });
                        const fadeOut =
                          safeFade > 0
                            ? interpolate(
                                t,
                                [take.duration - safeFade, take.duration],
                                [1, 0],
                                {
                                  extrapolateLeft: 'clamp',
                                  extrapolateRight: 'clamp',
                                },
                              )
                            : 1;
                        return Math.min(fadeIn, fadeOut);
                      }}
                      style={{
                        width: '100%',
                        height: '100%',
                        objectFit: 'cover',
                        objectPosition: '54% 50%',
                      }}
                    />
                  </Sequence>
                ))}
              </Freeze>
            </AbsoluteFill>
          </Sequence>
        );
      })}

      {/* Mechanical vertical shutter rails riding the opening split */}
      {activeShutterProgress !== null && (
        <AbsoluteFill style={{ pointerEvents: 'none', zIndex: 10 }}>
          {[topRailY, bottomRailY].map((y, idx) => (
            <div
              key={idx}
              style={{
                position: 'absolute',
                left: 0,
                right: 0,
                top: y - 7,
                height: 14,
                backgroundColor: '#161412',
                display: 'flex',
                alignItems: 'center',
                boxShadow: '0 0 24px rgba(0, 0, 0, 0.55)',
              }}
            >
              <div
                style={{
                  width: '100%',
                  height: 4,
                  backgroundColor: '#D4A43C',
                }}
              />
            </div>
          ))}
        </AbsoluteFill>
      )}

      {/* Persistent Minecraft Advancement Toast with real in-game Create Wrench render */}
      <AbsoluteFill style={{ pointerEvents: 'none', zIndex: 20 }}>
        <MinecraftToast
          iconSrc="icons/create_wrench.png"
          title="Wrench Pitch Tuning"
          description="Right-click any horn with a Wrench to change its pitch."
          exitAt={overlaysExitAt}
        >
          {/* Pitch chip on the toast's bottom border: slides in/out with it (incl. the sky outro) */}
          <MinecraftPitchChip
            step={currentStep}
            totalNotes={currentTake.totalNotes}
            pulse={chipPulse}
          />
        </MinecraftToast>
      </AbsoluteFill>
    </AbsoluteFill>
  );
};
