import React from 'react';
import {
  AbsoluteFill,
  Audio,
  Easing,
  Img,
  Sequence,
  interpolate,
  spring,
  staticFile,
  useCurrentFrame,
  useVideoConfig,
} from 'remotion';
import { VIDEO_WIDTH } from '../data/clips';
import {
  BULB_EMERGE,
  BULB_PLAY,
  FROG_BLAST,
  FROG_DROP_START,
  FROG_IMPACT,
  FROG_WIDTH_OF_TITLE,
  FROG_PUSH_PX,
  GROUP_MARGIN_X,
  INTRO_SHOTS,
  REVEAL_END,
  REVEAL_START,
  SCOOTER_EMERGE,
  SFX,
  TITLE_ASPECT,
  TITLE_DROP_START,
  TITLE_IMPACT,
  TITLE_TOP,
  TITLE_WIDTH,
} from '../data/intro';
import { AnimMeta, HornSprite, useAnimMetas } from './HornSprite';

const clamp = { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' } as const;

/** The HORNS letter tops sit this far below the top of the title image (fraction of its height). */
const TITLE_LETTER_TOP = 0.03;

const STEAM_PUFFS = [
  { angleDeg: -165, distance: 250, size: 64 },
  { angleDeg: -145, distance: 190, size: 52 },
  { angleDeg: -175, distance: 300, size: 46 },
  { angleDeg: -15, distance: 250, size: 64 },
  { angleDeg: -35, distance: 190, size: 52 },
  { angleDeg: -5, distance: 300, size: 46 },
];

type Box = { left: number; top: number; width: number; height: number };

const layoutFor = () => {
  const title: Box = {
    left: (VIDEO_WIDTH - TITLE_WIDTH) / 2,
    top: TITLE_TOP,
    width: TITLE_WIDTH,
    height: TITLE_WIDTH * TITLE_ASPECT,
  };
  const rootOf = (m: AnimMeta, box: Box) => ({
    x: box.left + (m.anchors.root[0] / m.width) * box.width,
    y: box.top + (m.anchors.root[1] / m.height) * box.height,
  });
  const boxOf = (m: AnimMeta): Box => {
    const pl = m.placement;
    if (!pl) throw new Error(`${m.id}: not a title-scene shot (no placement)`);
    const box: Box = {
      left: title.left + pl.x * title.width,
      top: title.top + pl.y * title.height,
      width: pl.w * title.width,
      height: pl.h * title.height,
    };
    // Scale about the root until the sprite fits between the side margins.
    const root = rootOf(m, box);
    const maxRight = VIDEO_WIDTH - GROUP_MARGIN_X;
    const right = box.left + box.width;
    const k = Math.min(
      1,
      right > maxRight ? (maxRight - root.x) / (right - root.x) : 1,
      box.left < GROUP_MARGIN_X ? (root.x - GROUP_MARGIN_X) / (root.x - box.left) : 1,
    );
    return {
      left: root.x - (root.x - box.left) * k,
      top: root.y - (root.y - box.top) * k,
      width: box.width * k,
      height: box.height * k,
    };
  };
  return { title, boxOf };
};

/** Pops a horn out from behind the title: slides from the title centre along its root, growing in. */
const emerge = (frame: number, start: number, fps: number) =>
  spring({
    frame: frame - start,
    fps,
    config: { damping: 11, stiffness: 150, mass: 0.8 },
  });

export const TitleIntroStage: React.FC = () => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();
  const metas = useAnimMetas(Object.values(INTRO_SHOTS));
  if (!metas) return null;

  const scooter = metas[INTRO_SHOTS.scooter];
  const bulb = metas[INTRO_SHOTS.bulb];
  const frog = metas[INTRO_SHOTS.frog];
  const { title, boxOf } = layoutFor();
  const titleCx = title.left + title.width / 2;
  const titleCy = title.top + title.height / 2;
  const titleLetterTop = title.top + title.height * TITLE_LETTER_TOP;

  // --- Title drop (ease-in fall, stretch, landing squash and settle; re-squashed by the Frogship landing)
  const titleFall = Easing.in(Easing.cubic)(
    interpolate(frame, [TITLE_DROP_START, TITLE_IMPACT], [0, 1], clamp),
  );
  const titleDropY = interpolate(titleFall, [0, 1], [-(TITLE_TOP + title.height + 80), 0]);
  let titleSX = 1;
  let titleSY = 1;
  if (frame < TITLE_IMPACT) {
    titleSX = interpolate(titleFall, [0.5, 1], [1, 0.94], clamp);
    titleSY = interpolate(titleFall, [0.5, 1], [1, 1.08], clamp);
  } else {
    const settle = spring({
      frame: frame - TITLE_IMPACT,
      fps,
      config: { damping: 9, stiffness: 220, mass: 0.8 },
    });
    titleSX = interpolate(settle, [0, 1], [1.12, 1]);
    titleSY = interpolate(settle, [0, 1], [0.84, 1]);
  }
  if (frame >= FROG_IMPACT) {
    const settle = spring({
      frame: frame - FROG_IMPACT,
      fps,
      config: { damping: 8, stiffness: 240, mass: 0.7 },
    });
    titleSX *= interpolate(settle, [0, 1], [1.05, 1]);
    titleSY *= interpolate(settle, [0, 1], [0.9, 1]);
  }

  // --- Horns: emerge, then play their sequences
  const hornStyle = (meta: AnimMeta, start: number) => {
    const box = boxOf(meta);
    const p = frame < start ? 0 : emerge(frame, start, fps);
    const rootX = box.left + (meta.anchors.root[0] / meta.width) * box.width;
    const rootY = box.top + (meta.anchors.root[1] / meta.height) * box.height;
    const hideX = (titleCx - rootX) * 0.6;
    const hideY = (titleCy - rootY) * 0.6;
    return {
      box,
      visible: frame >= start,
      style: {
        transformOrigin: `${rootX - box.left}px ${rootY - box.top}px`,
        transform: `translate(${(1 - p) * hideX}px, ${(1 - p) * hideY}px) scale(${0.5 + 0.5 * p})`,
        opacity: interpolate(frame - start, [0, 5], [0, 1], clamp),
      } as React.CSSProperties,
    };
  };
  const scooterIndex = 0; // rest pose: only the bulb animates
  const bulbIndex = Math.max(0, frame - BULB_PLAY);
  const scooterView = hornStyle(scooter, SCOOTER_EMERGE);
  const bulbView = hornStyle(bulb, BULB_EMERGE);


  // --- Frogship: drops onto the top of the title, then blasts (its sprite plays from the impact)
  const frogFall = Easing.in(Easing.cubic)(
    interpolate(frame, [FROG_DROP_START, FROG_IMPACT], [0, 1], clamp),
  );
  const frogDropY = interpolate(frogFall, [0, 1], [-(titleLetterTop + 80), 0]);
  const frogRotate = interpolate(frogFall, [0, 1], [-7, 0]);
  let frogSX = 1;
  let frogSY = 1;
  if (frame < FROG_IMPACT) {
    frogSX = interpolate(frogFall, [0.4, 1], [1, 0.88], clamp);
    frogSY = interpolate(frogFall, [0.4, 1], [1, 1.16], clamp);
  } else {
    const settle = spring({
      frame: frame - FROG_IMPACT,
      fps,
      config: { damping: 9, stiffness: 210, mass: 0.9 },
    });
    frogSX = interpolate(settle, [0, 1], [1.3, 1]);
    frogSY = interpolate(settle, [0, 1], [0.7, 1]);
  }
  const frogBaseY = titleLetterTop;
  // Permanent shove from the Frogship's landing: a heavy, barely-bouncing settle that never comes back up
  const pushY =
    frame < FROG_IMPACT
      ? 0
      : FROG_PUSH_PX *
        spring({
          frame: frame - FROG_IMPACT,
          fps,
          config: { damping: 16, stiffness: 260, mass: 1.1 },
        });
  // Sized off the title (a touch wider than HORNS) by the sprite's opaque box, standing on the letter tops.
  const [c0, , c2, c3] = frog.content;
  const frogScale = (FROG_WIDTH_OF_TITLE * title.width) / (c2 - c0);
  const frogBox = {
    left: titleCx - ((c0 + c2) / 2) * frogScale,
    top: frogBaseY - c3 * frogScale,
    width: frog.width * frogScale,
    height: frog.height * frogScale,
  };
  const frogIndex = Math.max(0, frame - FROG_BLAST);

  const hornLayer = (behind: boolean) => (
    <>
      {[
        { meta: scooter, view: scooterView, index: scooterIndex },
        { meta: bulb, view: bulbView, index: bulbIndex },
      ]
        .filter(({ meta, view }) => view.visible && (meta.layer === 'behind') === behind)
        .map(({ meta, view, index }) => (
          <HornSprite key={meta.id} meta={meta} index={index} {...view.box} style={view.style} />
        ))}
    </>
  );

  return (
    <AbsoluteFill style={{ transform: `translateY(${pushY.toFixed(2)}px)` }}>
      {/* Whooshes: title arriving, then each horn popping out */}
      {Object.entries(SFX).map(([key, sfx]) => (
        <Sequence key={key} from={sfx.at - sfx.lead} durationInFrames={40}>
          <Audio src={staticFile(sfx.src)} volume={sfx.volume} />
        </Sequence>
      ))}
      {/* Frogship blast: Cargo Ship Foghorn start + loop, once the landing has settled */}
      <Sequence from={FROG_BLAST} durationInFrames={REVEAL_START - FROG_BLAST + 36}>
        <Audio
          src={staticFile('sfx/ship_foghorn_blast.wav')}
          volume={(f) =>
            interpolate(f, [0, 3, 124, 152], [0.85, 0.95, 0.95, 0], clamp)
          }
        />
      </Sequence>

      {hornLayer(true)}

      {/* Title */}
      {frame >= TITLE_DROP_START && (
        <Img
          src={staticFile('title/horns_and_whistles.png')}
          style={{
            position: 'absolute',
            left: title.left,
            top: title.top,
            width: title.width,
            height: title.height,
            transformOrigin: '50% 100%',
            transform: `translateY(${titleDropY}px) scale(${titleSX}, ${titleSY})`,
          }}
        />
      )}

      {hornLayer(false)}

      {/* Landing puffs on the title top */}
      {frame >= FROG_IMPACT &&
        frame <= FROG_IMPACT + 26 &&
        STEAM_PUFFS.map((puff, idx) => {
          const t = interpolate(frame - FROG_IMPACT, [0, 24], [0, 1], clamp);
          const eased = Easing.out(Easing.quad)(t);
          const rad = (puff.angleDeg * Math.PI) / 180;
          return (
            <div
              key={idx}
              style={{
                position: 'absolute',
                left: titleCx - puff.size / 2,
                top: frogBaseY - puff.size / 2,
                width: puff.size,
                height: puff.size,
                borderRadius: '50%',
                backgroundColor: '#FFFFFF',
                border: '3px solid rgba(22, 20, 18, 0.22)',
                opacity: interpolate(t, [0, 0.2, 1], [0.9, 0.85, 0]),
                transform: `translate(${Math.cos(rad) * puff.distance * eased}px, ${
                  Math.sin(rad) * puff.distance * eased * 0.45
                }px) scale(${interpolate(t, [0, 1], [0.45, 1.35])})`,
                pointerEvents: 'none',
              }}
            />
          );
        })}

      {/* Frogship */}
      {frame >= FROG_DROP_START && (
        <HornSprite
          meta={frog}
          index={frogIndex}
          {...frogBox}
          style={{
            transformOrigin: `${((c0 + c2) / 2) * frogScale}px ${c3 * frogScale}px`,
            transform: `translateY(${frogDropY}px) rotate(${frogRotate}deg) scale(${frogSX}, ${frogSY})`,
          }}
        />
      )}
    </AbsoluteFill>
  );
};

