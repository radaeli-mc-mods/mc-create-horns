import React, { useEffect } from 'react';
import { AbsoluteFill, Easing, Img, interpolate, random, staticFile, useCurrentFrame } from 'remotion';
import { GLOW_UP } from '../data/changes';
import SCENE from '../data/glow-up.json';
import { HEIGHT, WIDTH as SHORT } from '../music';

/** The row stands in a stage of its own, as wide as the long video, and the short shows it smaller. */
const WIDTH = 1920;
/** Pixels of the pictures in one of the stage. */
const DENSITY = 4 / 3;
const SIZE = { width: SCENE.width / DENSITY, height: SCENE.height / DENSITY };
const PLACE = { left: (WIDTH - SIZE.width) / 2, top: 548 };
/** The needle ends a bit under the row. */
const BOTTOM = PLACE.top + SIZE.height + 40;
/** All of the row is in the short, with its middle at this height, below the card. */
const ZOOM = 0.82;
const MIDDLE = 1080;
const STAGE = `translate(${SHORT / 2 - (WIDTH / 2) * ZOOM}px, ${MIDDLE - (PLACE.top + SIZE.height / 2) * ZOOM}px) scale(${ZOOM})`;
const DOT = 6;

const IN = 26;
const OUT = 18;
const SHADE = 0.38;

/** The needle goes over the row in one movement, slow at both ends, and still has some speed when it gets to the right. */
const SWEEP = { at: 44, frames: 185 };
const FROM = -0.05;
const TO = 1.02;
const CUT = 0.93;
const ease = Easing.inOut(Easing.sin);
export const END = SWEEP.at + SWEEP.frames;

/** Height of the picture where the needle starts, and the middle of its handle. */
const NEEDLE_TOP = PLACE.top - 34;
const HANDLE = 955;

const clamp = { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' } as const;
const settle = Easing.bezier(0.22, 1, 0.36, 1);
const leave = Easing.bezier(0.6, 0, 0.9, 0.4);

const picture = (version: 'old' | 'new', view: number) => staticFile(`glow-up/${version}/${String(view).padStart(3, '0')}.png`);

/** How far along the row the needle is: 0 to 1 are its ends. */
const progress = (frame: number) => interpolate(ease(interpolate(frame, [SWEEP.at, END], [0, CUT], clamp)) / ease(CUT), [0, 1], [FROM, TO]);
/** Frame in which it gets there. */
const reaches = (along: number) => Array.from({ length: SWEEP.frames }, (_, index) => SWEEP.at + index).find((frame) => progress(frame) >= along) ?? END;

/** Where that is in the picture. The row looks longer as the camera comes to its front. */
const across = (along: number, turn: number) => {
  const yaw = (Math.PI / 180) * (SCENE.yaw[0] + (SCENE.yaw[1] - SCENE.yaw[0]) * turn);
  const half = (SCENE.length / 2) * (Math.cos(yaw) + Math.sin(yaw) / 4);
  return WIDTH / 2 + ((2 * along - 1) * half) / DENSITY;
};

/** A twinkle made of blocks, with four points. */
const Star: React.FC<{ x: number; y: number; size: number; turn?: number }> = ({ x, y, size, turn = 0 }) => (
  <svg
    viewBox="-8 -8 16 16"
    width={size}
    height={size}
    style={{ position: 'absolute', left: x - size / 2, top: y - size / 2, transform: `rotate(${turn}deg)`, filter: `drop-shadow(0 0 ${size / 10}px #fff3c4)` }}
  >
    <path d="M-.5-8h1v5h1v1h1v1h5.5v2h-5.5v1h-1v1h-1v5h-1v-5h-1v-1h-1v-1h-5.5v-2h5.5v-1h1v-1h1z" fill="#ffffff" />
  </svg>
);

const twinkle = (t: number, length: number) => (t < 0 || t > length ? 0 : Math.sin((Math.PI * t) / length) ** 0.7);

interface Burst {
  at: number;
  x: number;
  from: [top: number, bottom: number];
  count: number;
  speed: number;
  white: number;
}

const BRASS = ['#ffd06a', '#e79a24', '#fff1d6'];

const Sparks: React.FC<{ frame: number; bursts: Burst[] }> = ({ frame, bursts }) => (
  <>
    {bursts.flatMap((burst) =>
      Array.from({ length: burst.count }, (_, index) => {
        const t = frame - burst.at;
        const roll = (name: string) => random(`${name}${burst.at}.${index}`);
        const life = 16 + 26 * roll('life') * Math.sqrt(burst.speed);
        if (t < 0 || t >= life) return null;
        const angle = 2 * Math.PI * roll('angle');
        const far = burst.speed * (40 + 190 * roll('speed')) * (1 - Math.exp(-t / 9));
        const [top, bottom] = burst.from;
        const size = DOT * (roll('size') < 0.35 ? 2 : 1) * (t > life * 0.65 ? 0.5 : 1);
        const x = burst.x + Math.cos(angle) * far;
        const y = top + (bottom - top) * roll('from') + Math.sin(angle) * far + 0.13 * t * t;
        return (
          <div
            key={`${burst.at}.${index}`}
            style={{ position: 'absolute', left: x - size / 2, top: y - size / 2, width: size, height: size, background: roll('white') < burst.white ? '#ffffff' : BRASS[Math.floor(roll('colour') * BRASS.length)] }}
          />
        );
      }),
    )}
  </>
);

/** It throws some sparks all along the way. */
const TRAIL = Array.from({ length: Math.floor((SWEEP.frames - 40) / 5) }, (_, index) => SWEEP.at + 25 + 5 * index);
/** Each horn twinkles once the needle has passed it. The one of the last belongs to the end. */
const SHINES = GLOW_UP.horns.map(({ along }, index) => (index < GLOW_UP.horns.length - 1 ? reaches(along + 0.1) : Infinity));

/** Three horns on brass casings, first with their old models. A needle goes over them and leaves the new ones. */
export const GlowUp: React.FC<{ frames: number }> = ({ frames }) => {
  const frame = useCurrentFrame();
  useEffect(() => {
    // So that the player has them when the camera moves
    for (let view = 0; view < SCENE.views; view++) (['old', 'new'] as const).forEach((version) => (new Image().src = picture(version, view)));
  }, []);
  const turnAt = (at: number) => at / (frames - 1);
  const view = Math.min(SCENE.views - 1, Math.floor(turnAt(frame) * SCENE.views));
  const open = interpolate(frame, [0, IN], [0, 1], { ...clamp, easing: settle });
  const gone = interpolate(frame, [frames - OUT, frames - 1], [0, 1], { ...clamp, easing: leave });
  const done = frame - END;
  const x = across(progress(frame), turnAt(frame));
  const cut = Math.min(SIZE.width, Math.max(0, x - PLACE.left));
  // Pixels in a frame
  const speed = x - across(progress(frame - 1), turnAt(frame - 1));
  const lit = 1 + interpolate(done, [0, 22], [0.9, 0], clamp) * (done >= 0 ? 1 : 0);
  const hop = -20 * (done >= 0 && done < 18 ? Math.sin((Math.PI * done) / 18) : 0);
  const end = { x: across(1, turnAt(END)), y: 758 };
  const bursts: Burst[] = TRAIL.map((at) => ({ at, x: across(progress(at), turnAt(at)), from: [638, 958], count: 3, speed: 0.5, white: 0.5 }));
  const places = GLOW_UP.horns.map(({ along, top }) => ({ x: across(along, turnAt(frame)), y: top }));
  const image: React.CSSProperties = { position: 'absolute', maxWidth: 'none', ...PLACE, ...SIZE };
  return (
    <>
      <AbsoluteFill style={{ backgroundColor: 'black', opacity: SHADE * (open - gone) }} />
      <div style={{ position: 'absolute', width: WIDTH, height: BOTTOM, transformOrigin: '0 0', transform: `translateY(${(1 - open + gone) * (HEIGHT - 560)}px) ${STAGE}` }}>
        <div style={{ position: 'absolute', inset: 0, transform: `translateY(${hop}px)`, filter: 'drop-shadow(0 12px 22px rgba(0, 0, 0, 0.55))' }}>
          <Img src={picture('new', view)} style={{ ...image, clipPath: `inset(0 ${SIZE.width - cut}px 0 0)`, filter: lit > 1 ? `brightness(${lit})` : undefined }} />
          <Img src={picture('old', view)} style={{ ...image, clipPath: `inset(0 0 0 ${cut}px)` }} />
        </div>
        {done < 0 && <Needle x={x} open={interpolate(frame, [SWEEP.at - 16, SWEEP.at], [0, 1], { ...clamp, easing: settle })} speed={speed} />}
        <Sparks frame={frame} bursts={[...bursts, { at: END, x: end.x, from: [end.y - 30, end.y + 30], count: 90, speed: 2.1, white: 0.85 }]} />
        {GLOW_UP.horns.map((_, index) =>
          [SHINES[index], END + 34 + 5 * index].map((at) => {
            const t = frame - at;
            const size = 120 * twinkle(t, 22);
            return size > 0 && <Star key={`${index}.${at}`} {...places[index]} size={size} turn={t * 2} />;
          }),
        )}
        {done >= 0 && done < 40 && <Flare {...end} t={done} />}
      </div>
    </>
  );
};

const Needle: React.FC<{ x: number; open: number; speed: number }> = ({ x, open, speed }) => {
  const height = (BOTTOM - NEEDLE_TOP) * open;
  const wide = 3 * DOT;
  return (
    <div style={{ position: 'absolute', left: x, top: NEEDLE_TOP, height }}>
      {/* The light that it leaves behind */}
      <div style={{ position: 'absolute', right: 0, width: 30 + 22 * speed, height, background: 'linear-gradient(to left, rgba(255, 246, 220, 0.5), rgba(255, 220, 140, 0))', maskImage: 'linear-gradient(transparent, black 200px, black calc(100% - 160px), transparent)' }} />
      <div style={{ position: 'absolute', left: -wide / 2, width: wide, height, background: '#000000' }} />
      <div style={{ position: 'absolute', left: -DOT / 2, width: DOT, height, background: '#fffdf2', boxShadow: '0 0 18px 4px rgba(255, 236, 180, 0.75)' }} />
      <svg
        viewBox="0 0 18 14"
        width={18 * DOT}
        height={14 * DOT}
        shapeRendering="crispEdges"
        style={{ position: 'absolute', left: -9 * DOT, top: HANDLE - NEEDLE_TOP - 7 * DOT, transform: `scale(${open})` }}
      >
        <path d="M1 0h16v1h1v12h-1v1h-16v-1h-1v-12h1z" fill="#000000" />
        <path d="M1 1h16v12h-16z" fill="#e79a24" />
        <path d="M1 1h16v1h-16z" fill="#ffd06a" />
        <path d="M1 12h16v1h-16z" fill="#a85f12" />
        <path d="M3 7h1v-1h1v-1h1v-1h1v7h-1v-1h-1v-1h-1v-1h-1zM15 7h-1v-1h-1v-1h-1v-1h-1v7h1v-1h1v-1h1v-1h1z" fill="#4a2208" />
      </svg>
    </div>
  );
};

/** What the needle leaves when it gets to the end. */
const Flare: React.FC<{ x: number; y: number; t: number }> = ({ x, y, t }) => {
  const grown = 1 - Math.exp(-t / 3);
  const left = interpolate(t, [8, 34], [1, 0], { ...clamp, easing: Easing.in(Easing.quad) });
  const wave = interpolate(t, [0, 26], [0, 1], { ...clamp, easing: Easing.out(Easing.cubic) });
  const glow = interpolate(t, [0, 22], [1, 0], clamp);
  const beam = interpolate(t, [0, 12], [1, 0], clamp);
  const circle = 2 * (60 + 420 * wave);
  return (
    <>
      <div style={{ position: 'absolute', left: x - 900, top: y - 900, width: 1800, height: 1800, opacity: glow, background: 'radial-gradient(circle, rgba(255, 255, 255, 0.95) 0%, rgba(255, 244, 210, 0.5) 22%, rgba(255, 230, 170, 0) 60%)' }} />
      <div style={{ position: 'absolute', left: x - 40 * beam, top: NEEDLE_TOP - 80, width: 80 * beam, height: BOTTOM - NEEDLE_TOP + 160, background: '#ffffff', opacity: beam, maskImage: 'linear-gradient(transparent, black 160px, black calc(100% - 160px), transparent)' }} />
      <div style={{ position: 'absolute', left: x - circle / 2, top: y - circle / 2, width: circle, height: circle, boxSizing: 'border-box', borderRadius: '50%', border: `${26 * (1 - wave)}px solid #ffffff`, opacity: 1 - wave }} />
      <Star x={x} y={y} size={620 * grown * left} turn={t * 1.2} />
      <Star x={x} y={y} size={330 * grown * left} turn={45 - t * 1.6} />
    </>
  );
};
