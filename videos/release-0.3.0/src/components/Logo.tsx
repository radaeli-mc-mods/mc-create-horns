import React from 'react';
import { AbsoluteFill, Img, interpolate, spring, staticFile, useCurrentFrame, useVideoConfig } from 'remotion';
import type { Reveal } from '../scripts';
import { PixelText } from './PixelText';

const TITLE = { width: 1040, height: (1040 * 999) / 2048 };
/** title_with_horns.png is 2626 x 1166 and holds the title in this box. */
const INNER = { left: 198, top: 149, width: 2086 };
const SCALE = TITLE.width / INNER.width;
/** Outline of the word HORNS, which stands in front of the rest. */
const WORD = 'polygon(12.6% 0, 87.8% 0, 92.2% 38.6%, 88.6% 49.5%, 11.4% 49.5%, 7.8% 38.6%)';
const LEAVE = 8;

interface Hit {
  part: Reveal;
  frame: number;
}

/** The logo and the version, each part landing on its own hit of the music. */
export const Logo: React.FC<{ hits: Hit[]; until?: number }> = ({ hits, until }) => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();
  const at = (part: Reveal) => hits.find((hit) => hit.part === part)?.frame ?? Infinity;
  const first = Math.min(...hits.map((hit) => hit.frame));
  if (frame < first || (until !== undefined && frame >= until + LEAVE)) return null;

  const pop = (part: Reveal) =>
    frame < at(part) ? 0 : spring({ frame: frame - at(part), fps, config: { damping: 13, stiffness: 260, mass: 0.6 } });
  // Every hit knocks the whole logo a little
  const last = Math.max(...hits.map((hit) => hit.frame).filter((hit) => hit <= frame));
  const knock = 1 + 0.06 * Math.exp(-(frame - last) / 5);
  const opacity =
    until === undefined ? 1 : interpolate(frame, [until, until + LEAVE], [1, 0], { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' });
  const whole = frame >= at('title');
  const horns = pop('horns');

  return (
    <AbsoluteFill style={{ opacity, alignItems: 'center', justifyContent: 'center' }}>
      <AbsoluteFill style={{ background: 'black', opacity: interpolate(frame - first, [0, 6], [0, 0.55], { extrapolateRight: 'clamp' }) }} />
      <div style={{ position: 'relative', ...TITLE, top: -70, transform: `scale(${knock})` }}>
        {horns > 0 && (
          <Img
            src={staticFile('brand/title_with_horns.png')}
            style={{
              position: 'absolute',
              left: -INNER.left * SCALE,
              top: -INNER.top * SCALE,
              width: 2626 * SCALE,
              maxWidth: 'none',
              // They come out from behind the title
              transform: `scale(${0.75 + 0.25 * horns})`,
            }}
          />
        )}
        <Img
          src={staticFile('brand/title.png')}
          style={{ position: 'absolute', inset: 0, ...TITLE, clipPath: whole ? undefined : WORD }}
        />
        {frame >= at('version') && (
          <div style={{ position: 'absolute', top: TITLE.height + 50, width: '100%', display: 'flex', justifyContent: 'center' }}>
            <div style={{ transform: `scale(${0.6 + 0.4 * pop('version')})` }}>
              <PixelText text="0.3.0" pixel={18} />
            </div>
          </div>
        )}
      </div>
    </AbsoluteFill>
  );
};
