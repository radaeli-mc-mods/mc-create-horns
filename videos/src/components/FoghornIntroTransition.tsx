import React from 'react';
import {
  AbsoluteFill,
  Audio,
  Easing,
  Sequence,
  interpolate,
  spring,
  staticFile,
  useCurrentFrame,
  useVideoConfig,
} from 'remotion';
import { TIER_COLORS } from '../data/clips';

export const INTRO_EMPTY_FRAMES = 60;
export const DROP_START = 60;
export const IMPACT_FRAME = 82;
export const REVEAL_START = 200;
export const REVEAL_END = 232;
export const SHAKE_END = 236;

const FONT_STACK =
  '"Montserrat", system-ui, -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif';

const STEAM_PUFFS = [
  { angleDeg: -165, distance: 310, size: 78 },
  { angleDeg: -148, distance: 240, size: 62 },
  { angleDeg: -130, distance: 175, size: 48 },
  { angleDeg: -175, distance: 360, size: 54 },
  { angleDeg: -15, distance: 310, size: 78 },
  { angleDeg: -32, distance: 240, size: 62 },
  { angleDeg: -50, distance: 175, size: 48 },
  { angleDeg: -5, distance: 360, size: 54 },
];

const getCameraShake = (frame: number) => {
  if (frame < IMPACT_FRAME || frame >= SHAKE_END) {
    return { x: 0, y: 0, rotate: 0, scale: 1 };
  }

  let amplitude = 0;
  if (frame <= 94) {
    // Initial landing slam spike
    amplitude = interpolate(frame, [IMPACT_FRAME, 86, 94], [0.55, 0.72, 0.38]);
  } else if (frame <= 204) {
    // Escalating foghorn blast rumble
    amplitude = interpolate(frame, [94, 150, 204], [0.38, 0.75, 1]);
  } else {
    // Decaying tail handed off into Clip 1
    amplitude = interpolate(frame, [204, SHAKE_END], [1, 0], {
      extrapolateLeft: 'clamp',
      extrapolateRight: 'clamp',
    });
  }

  const x =
    (Math.sin(frame * 1.95) * 0.65 + Math.cos(frame * 3.25) * 0.35) *
    26 *
    amplitude;
  const y =
    (Math.cos(frame * 2.35) * 0.65 + Math.sin(frame * 3.9) * 0.35) *
    22 *
    amplitude;
  const rotate = Math.sin(frame * 2.75) * 1.6 * amplitude;
  const scale = 1 + 0.07 * Math.min(1, amplitude * 1.25);

  return { x, y, rotate, scale };
};

export const FoghornIntroTransition: React.FC<{
  children: React.ReactNode;
}> = ({ children }) => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();

  const shake = getCameraShake(frame);
  const shakeTransform = `translate(${shake.x.toFixed(2)}px, ${shake.y.toFixed(2)}px) rotate(${shake.rotate.toFixed(3)}deg) scale(${shake.scale.toFixed(4)})`;

  // Fall physics (frames 60 -> 82)
  const fallRaw = interpolate(frame, [DROP_START, IMPACT_FRAME], [0, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });
  const fallEased = Easing.in(Easing.cubic)(fallRaw);

  const dropY = interpolate(fallEased, [0, 1], [-1150, 0]);
  const dropRotate = interpolate(fallEased, [0, 1], [-7, 0]);

  // Pre-impact stretch -> landing squash & elastic settle
  let squashX = 1;
  let squashY = 1;
  if (frame >= DROP_START && frame < IMPACT_FRAME) {
    squashX = interpolate(fallEased, [0.4, 1], [1, 0.88], {
      extrapolateLeft: 'clamp',
      extrapolateRight: 'clamp',
    });
    squashY = interpolate(fallEased, [0.4, 1], [1, 1.16], {
      extrapolateLeft: 'clamp',
      extrapolateRight: 'clamp',
    });
  } else if (frame >= IMPACT_FRAME) {
    const settle = spring({
      frame: frame - IMPACT_FRAME,
      fps,
      config: { damping: 9, stiffness: 210, mass: 0.9 },
    });
    squashX = interpolate(settle, [0, 1], [1.3, 1]);
    squashY = interpolate(settle, [0, 1], [0.7, 1]);
  }

  // Resonant rumble on the Foghorn block while blasting
  const isBlasting = frame >= IMPACT_FRAME && frame < REVEAL_END;
  const rumblePulse = isBlasting
    ? 1 + Math.sin((frame - IMPACT_FRAME) * 1.35) * 0.025
    : 1;
  const rumbleJitterX = isBlasting
    ? Math.sin((frame - IMPACT_FRAME) * 2.6) * 5
    : 0;

  // Ground shadow grows as the Foghorn approaches
  const shadowOpacity =
    frame < DROP_START
      ? 0
      : interpolate(fallEased, [0, 1], [0.06, 0.32], {
          extrapolateLeft: 'clamp',
          extrapolateRight: 'clamp',
        });
  const shadowScaleX =
    frame < DROP_START
      ? 0.3
      : interpolate(fallEased, [0, 1], [0.35, 1.08], {
          extrapolateLeft: 'clamp',
          extrapolateRight: 'clamp',
        });

  // Shockwave reveal mask (frames 200 -> 232)
  const revealRaw = interpolate(frame, [REVEAL_START, REVEAL_END], [0, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });
  const revealProgress = Easing.inOut(Easing.cubic)(revealRaw);
  const revealRadius = interpolate(revealProgress, [0, 1], [0, 1280]);

  const showIntroStage = frame <= REVEAL_END;
  const showShockwaveRings = frame >= REVEAL_START && frame <= REVEAL_END + 2;

  return (
    <AbsoluteFill
      style={{
        backgroundColor: '#161412',
        overflow: 'hidden',
        fontFamily: FONT_STACK,
      }}
    >
      {/* Real Cargo Ship Foghorn SFX (start + loop) triggered right on impact */}
      <Sequence from={IMPACT_FRAME} durationInFrames={154}>
        <Audio
          src={staticFile('sfx/ship_foghorn_blast.wav')}
          volume={(f) =>
            interpolate(f, [0, 3, 124, 152], [0.85, 0.95, 0.95, 0], {
              extrapolateLeft: 'clamp',
              extrapolateRight: 'clamp',
            })
          }
        />
      </Sequence>

      {/* INTRO + FOGHORN PLACEHOLDER LAYER */}
      {showIntroStage && (
        <AbsoluteFill
          style={{
            transform: shakeTransform,
            backgroundColor: '#F4ECD0',
            backgroundImage:
              'linear-gradient(to right, rgba(22,20,18,0.05) 1px, transparent 1px), linear-gradient(to bottom, rgba(22,20,18,0.05) 1px, transparent 1px)',
            backgroundSize: '72px 72px',
            justifyContent: 'center',
            alignItems: 'center',
          }}
        >
          {/* Subtle empty-intro placeholder badge */}
          <div
            style={{
              position: 'absolute',
              top: 220,
              padding: '10px 24px',
              borderRadius: 999,
              border: '2px dashed rgba(22, 20, 18, 0.24)',
              color: 'rgba(22, 20, 18, 0.42)',
              fontSize: 20,
              fontWeight: 700,
              letterSpacing: '0.18em',
              textTransform: 'uppercase',
            }}
          >
            Intro · Placeholder
          </div>

          {/* Concentric blast soundwave rings (every 18 frames from impact) */}
          {frame >= IMPACT_FRAME &&
            [0, 18, 36, 54, 72, 90, 108].map((offset) => {
              const local = frame - (IMPACT_FRAME + offset);
              if (local < 0 || local > 44) return null;
              const ringProgress = local / 44;
              const size = interpolate(ringProgress, [0, 1], [320, 1450]);
              const opacity = interpolate(ringProgress, [0, 0.15, 1], [0, 0.72, 0]);
              const isBlue = offset % 36 === 0;
              return (
                <div
                  key={offset}
                  style={{
                    position: 'absolute',
                    width: size,
                    height: size,
                    borderRadius: '50%',
                    border: `${isBlue ? 10 : 6}px solid ${
                      isBlue ? TIER_COLORS.colossal.accent : '#161412'
                    }`,
                    opacity,
                    pointerEvents: 'none',
                  }}
                />
              );
            })}

          {/* Ground impact ring & steam puffs */}
          {frame >= IMPACT_FRAME && frame <= IMPACT_FRAME + 26 && (
            <>
              <div
                style={{
                  position: 'absolute',
                  top: '50%',
                  left: '50%',
                  width: interpolate(
                    frame - IMPACT_FRAME,
                    [0, 24],
                    [260, 820],
                    { extrapolateRight: 'clamp' },
                  ),
                  height: interpolate(
                    frame - IMPACT_FRAME,
                    [0, 24],
                    [56, 150],
                    { extrapolateRight: 'clamp' },
                  ),
                  transform: 'translate(-50%, 150px)',
                  borderRadius: '50%',
                  border: '6px solid rgba(22, 20, 18, 0.35)',
                  opacity: interpolate(
                    frame - IMPACT_FRAME,
                    [0, 24],
                    [0.8, 0],
                    { extrapolateRight: 'clamp' },
                  ),
                  pointerEvents: 'none',
                }}
              />
              {STEAM_PUFFS.map((puff, idx) => {
                const t = interpolate(
                  frame - IMPACT_FRAME,
                  [0, 24],
                  [0, 1],
                  { extrapolateRight: 'clamp' },
                );
                const eased = Easing.out(Easing.quad)(t);
                const rad = (puff.angleDeg * Math.PI) / 180;
                const px = Math.cos(rad) * puff.distance * eased;
                const py = 155 + Math.sin(rad) * puff.distance * eased * 0.55;
                const puffOpacity = interpolate(t, [0, 0.2, 1], [0.9, 0.85, 0]);
                const puffScale = interpolate(t, [0, 1], [0.45, 1.35]);

                return (
                  <div
                    key={idx}
                    style={{
                      position: 'absolute',
                      top: '50%',
                      left: '50%',
                      width: puff.size,
                      height: puff.size,
                      marginLeft: -puff.size / 2,
                      marginTop: -puff.size / 2,
                      borderRadius: '50%',
                      backgroundColor: '#FFFFFF',
                      border: '3px solid rgba(22, 20, 18, 0.22)',
                      opacity: puffOpacity,
                      transform: `translate(${px}px, ${py}px) scale(${puffScale})`,
                      pointerEvents: 'none',
                    }}
                  />
                );
              })}
            </>
          )}

          {/* Ground shadow */}
          <div
            style={{
              position: 'absolute',
              top: '50%',
              left: '50%',
              width: 440,
              height: 54,
              marginLeft: -220,
              marginTop: 152,
              borderRadius: '50%',
              backgroundColor: '#161412',
              opacity: shadowOpacity,
              transform: `scaleX(${shadowScaleX * squashX})`,
              pointerEvents: 'none',
            }}
          />

          {/* Falling Foghorn Placeholder */}
          {frame >= DROP_START && (
            <div
              style={{
                width: 460,
                height: 340,
                borderRadius: 34,
                backgroundColor: TIER_COLORS.colossal.wash,
                border: '6px solid #161412',
                boxShadow: '0 24px 0 #161412',
                display: 'flex',
                flexDirection: 'column',
                alignItems: 'center',
                justifyContent: 'center',
                gap: 16,
                padding: 24,
                transformOrigin: '50% 92%',
                transform: `translate(${rumbleJitterX}px, ${dropY}px) rotate(${dropRotate}deg) scale(${squashX * rumblePulse}, ${squashY * rumblePulse})`,
              }}
            >
              <div
                style={{
                  position: 'absolute',
                  inset: 14,
                  borderRadius: 22,
                  border: `3px dashed ${TIER_COLORS.colossal.accent}`,
                  pointerEvents: 'none',
                }}
              />

              {/* Stylized horn silhouette */}
              <svg
                width="128"
                height="96"
                viewBox="0 0 128 96"
                fill="none"
                xmlns="http://www.w3.org/2000/svg"
              >
                <rect
                  x="14"
                  y="36"
                  width="38"
                  height="24"
                  rx="6"
                  fill="#86BCE2"
                  stroke="#161412"
                  strokeWidth="5"
                />
                <path
                  d="M52 38L106 16V80L52 58V38Z"
                  fill="#EFAA7C"
                  stroke="#161412"
                  strokeWidth="5"
                  strokeLinejoin="round"
                />
                <rect
                  x="104"
                  y="14"
                  width="10"
                  height="68"
                  rx="4"
                  fill="#F4ECD0"
                  stroke="#161412"
                  strokeWidth="5"
                />
              </svg>

              <div
                style={{
                  fontSize: 28,
                  fontWeight: 800,
                  color: '#161412',
                  letterSpacing: '-0.01em',
                  textAlign: 'center',
                }}
              >
                CARGO SHIP FOGHORN
              </div>
              <div
                style={{
                  padding: '6px 16px',
                  borderRadius: 999,
                  backgroundColor: TIER_COLORS.colossal.accent,
                  color: '#161412',
                  fontSize: 16,
                  fontWeight: 800,
                  letterSpacing: '0.14em',
                  textTransform: 'uppercase',
                }}
              >
                Placeholder · Tier 4
              </div>
            </div>
          )}
        </AbsoluteFill>
      )}

      {/* CONTENT LAYER (revealed radially by shockwave, inherits shake tail) */}
      <Sequence from={REVEAL_START}>
        <AbsoluteFill
          style={{
            transform: shakeTransform,
            clipPath:
              frame < REVEAL_END
                ? `circle(${revealRadius}px at 50% 50%)`
                : undefined,
          }}
        >
          {children}
        </AbsoluteFill>
      </Sequence>

      {/* SHOCKWAVE WIPE RINGS riding the reveal perimeter */}
      {showShockwaveRings && (
        <AbsoluteFill
          style={{
            pointerEvents: 'none',
            justifyContent: 'center',
            alignItems: 'center',
            transform: shakeTransform,
          }}
        >
          <div
            style={{
              position: 'absolute',
              width: Math.max(0, revealRadius * 2),
              height: Math.max(0, revealRadius * 2),
              borderRadius: '50%',
              border: `20px solid ${TIER_COLORS.colossal.accent}`,
              boxShadow: '0 0 0 6px #161412, inset 0 0 0 6px #161412',
            }}
          />
          <div
            style={{
              position: 'absolute',
              width: Math.max(0, revealRadius * 2 - 48),
              height: Math.max(0, revealRadius * 2 - 48),
              borderRadius: '50%',
              border: '8px solid #F4ECD0',
              opacity: 0.9,
            }}
          />
        </AbsoluteFill>
      )}
    </AbsoluteFill>
  );
};
