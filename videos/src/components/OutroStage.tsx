import React from 'react';
import {
  AbsoluteFill,
  Audio,
  Img,
  Sequence,
  interpolate,
  spring,
  staticFile,
  useCurrentFrame,
  useVideoConfig,
} from 'remotion';
import { VIDEO_HEIGHT, VIDEO_WIDTH } from '../data/clips';
import { TITLE_ASPECT } from '../data/intro';

// Outro, laid over the closing sky shot (the sequence starts as the in-game camera cranes up from the Ship
// Foghorn; the elements wait 2 s so the camera is well into the move): the title rises from below into the upper
// half (no horns), then the "Available now" artwork rises from below into the footer.

/** The elements wait this long (2 s) after the camera starts craning up. */
export const OUTRO_ENTRY_DELAY = 120;
export const OUTRO_TITLE_RISE = OUTRO_ENTRY_DELAY + 12;
export const OUTRO_BADGE_RISE = OUTRO_ENTRY_DELAY + 64;

const TITLE_WIDTH = 1010; // ~35 px from each edge
const TITLE_HEIGHT = TITLE_WIDTH * TITLE_ASPECT;
const TITLE_CENTER_Y = 620; // upper half
// "Available now" artwork (public/outro/available_now.png, 8192x1804 source) sitting in the footer.
const BADGE_WIDTH = 1000;
const BADGE_HEIGHT = (BADGE_WIDTH * 1804) / 8192;
const BADGE_BOTTOM_MARGIN = 60;
const BADGE_REST_TOP = VIDEO_HEIGHT - BADGE_BOTTOM_MARGIN - BADGE_HEIGHT;

export const OutroStage: React.FC = () => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();

  // Title: rises from below the frame with a soft overshoot, settling in the upper half.
  const rise = spring({
    frame: frame - OUTRO_TITLE_RISE,
    fps,
    config: { damping: 14, stiffness: 90, mass: 1 },
  });
  const titleY = interpolate(
    rise,
    [0, 1],
    [VIDEO_HEIGHT + 40, TITLE_CENTER_Y - TITLE_HEIGHT / 2],
  );

  // "Available now": rises from just below the frame into the footer.
  const badgeRise = spring({
    frame: frame - OUTRO_BADGE_RISE,
    fps,
    config: { damping: 15, stiffness: 120, mass: 0.9 },
  });
  const badgeY = interpolate(badgeRise, [0, 1], [VIDEO_HEIGHT + 20, BADGE_REST_TOP]);

  return (
    <AbsoluteFill style={{ pointerEvents: 'none' }}>
      {/* Soft swishes: a light one for the title rise, a barely-there one for "Available now" */}
      <Sequence from={OUTRO_TITLE_RISE} durationInFrames={40}>
        <Audio src={staticFile('sfx/horn_woosh_a.mp3')} volume={0.45} />
      </Sequence>
      <Sequence from={OUTRO_BADGE_RISE} durationInFrames={40}>
        <Audio src={staticFile('sfx/horn_woosh_b.mp3')} volume={0.3} />
      </Sequence>

      {/* Title (no horns) */}
      {frame >= OUTRO_TITLE_RISE && (
        <Img
          src={staticFile('title/horns_and_whistles.png')}
          style={{
            position: 'absolute',
            left: (VIDEO_WIDTH - TITLE_WIDTH) / 2,
            top: titleY,
            width: TITLE_WIDTH,
            height: TITLE_HEIGHT,
          }}
        />
      )}

      {/* "Available now" in the footer */}
      {frame >= OUTRO_BADGE_RISE && (
        <Img
          src={staticFile('outro/available_now.png')}
          style={{
            position: 'absolute',
            left: (VIDEO_WIDTH - BADGE_WIDTH) / 2,
            top: badgeY,
            width: BADGE_WIDTH,
            height: BADGE_HEIGHT,
          }}
        />
      )}
    </AbsoluteFill>
  );
};
