import React from 'react';
import { AbsoluteFill, Audio, Easing, Img, OffthreadVideo, Sequence, interpolate, staticFile, useCurrentFrame } from 'remotion';
import { FPS } from '../music';
import { useFonts } from './ChangeCard';

/**
 * "Listen.": each horn is heard before it is seen, comes up to the camera and covers it, and the next shot comes out of what
 * covers it. No music until the end, and never two horns at once. The files come from scripts/make-short-media.py.
 */
export const SHORT_SIZE = { width: 1080, height: 1920 };
const CREAM = '#ffe9c9';
const DARK = '#2b2a24';
const FOG = '#a08a8c';
const clamp = { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' } as const;
const settle = Easing.bezier(0.22, 1, 0.36, 1);
const frames = (seconds: number) => Math.round(seconds * FPS);
const useSecond = () => useCurrentFrame() / FPS;

/** Second where each shot starts. */
const AT = { train: 0, ship: 5.4, plane: 11.4, sour: 19.8, tune: 22.9, motif: 27.3, finale: 29.3, end: 33.8 };
export const SHORT_FRAMES = frames(AT.end);

export const Short: React.FC = () => {
  useFonts();
  return (
    <AbsoluteFill style={{ backgroundColor: 'black' }}>
      <Shot name="Train" from={AT.train} to={AT.ship}><Train /></Shot>
      <Shot name="Ship (to record)" from={AT.ship} to={AT.plane}><Ship /></Shot>
      <Shot name="Plane" from={AT.plane} to={AT.sour}><Plane /></Shot>
      <Shot name="Out of tune" from={AT.sour} to={AT.tune}><Sour /></Shot>
      <Shot name="Tuning screen" from={AT.tune} to={AT.motif}><Tune /></Shot>
      <Shot name="Motif" from={AT.motif} to={AT.finale}><Video file="motif" /></Shot>
      <Shot name="Finale" from={AT.finale} to={AT.end}><Finale /></Shot>

      <Sound file="train-far" at={0} seconds={1.4} out={0.3} />
      <Sound file="train-near" at={2} seconds={3.4} out={0.3} />
      <Sound file="steam" at={4.85} seconds={1.7} out={0.5} />
      {/* The siren is there before the plane, over the end of the ship */}
      <Sound file="plane" at={AT.plane - 0.9} skip={0.7} seconds={8.6} enter={0.7} out={1.3} />
      <Sound file="sour" at={AT.sour} seconds={3.1} />
      <Sound file="tune" at={AT.tune} seconds={4.4} />
      <Sound file="motif" at={AT.motif} seconds={2} out={0.05} />
      {/* Then the conductor walks */}
      <Sound file="finale" at={AT.finale} seconds={2.8} out={0.6} />
    </AbsoluteFill>
  );
};

const Shot: React.FC<{ name: string; from: number; to: number; children: React.ReactNode }> = ({ name, from, to, children }) => (
  <Sequence name={name} from={frames(from)} durationInFrames={frames(to) - frames(from)}>
    {children}
  </Sequence>
);

const Sound: React.FC<{ file: string; at: number; seconds: number; skip?: number; enter?: number; out?: number }> = ({ file, at, seconds, skip = 0, enter = 0.01, out = 0.02 }) => (
  <Sequence name={`Sound: ${file}`} from={frames(at)} durationInFrames={frames(seconds)}>
    <Audio
      src={staticFile(`short/${file}.wav`)}
      startFrom={frames(skip)}
      volume={(frame) => interpolate(frame / FPS, [0, enter, seconds - out, seconds], [0, 1, 1, 0], clamp)}
    />
  </Sequence>
);

const Video: React.FC<{ file: string; style?: React.CSSProperties }> = ({ file, style }) => (
  <OffthreadVideo muted src={staticFile(`short/${file}.mp4`)} style={{ width: '100%', height: '100%', objectFit: 'cover', ...style }} />
);

/** Ends inside the steam of the train. */
const Train: React.FC = () => {
  const second = useSecond();
  const into = interpolate(second, [4.5, 5.4], [0, 1], { ...clamp, easing: Easing.in(Easing.quad) });
  return (
    <>
      <Video file="train" style={{ transform: `scale(${1 + 1.6 * into})`, transformOrigin: '62% 18%' }} />
      <AbsoluteFill style={{ backgroundColor: FOG, opacity: into }} />
      <Words from={0.1} to={1.9} top={330} size={92}>Listen.</Words>
      <Name from={2.1} to={4.7}>British Twin Whistle</Name>
    </>
  );
};

/** Holds the place of the recording: a light in the fog that becomes a hull. */
const Ship: React.FC = () => {
  const second = useSecond();
  const near = interpolate(second, [0.6, 5.6], [0.12, 1], { ...clamp, easing: Easing.in(Easing.cubic) });
  const hull = interpolate(second, [5.1, 5.8], [100, 0], { ...clamp, easing: Easing.in(Easing.quad) });
  const sound = second > 1 && second < 2.3 ? 'whistle, far' : second > 3.3 && second < 5.1 ? 'whistle, near' : '';
  return (
    <AbsoluteFill style={{ background: `linear-gradient(#5d5675, ${FOG} 55%, #55505e 56%, #38384a)` }}>
      <AbsoluteFill style={{ alignItems: 'center', justifyContent: 'center' }}>
        <Img src={staticFile('icons/ocean_liner_whistle.png')} style={{ width: 900, transform: `scale(${near})`, opacity: interpolate(second, [0.5, 2.5], [0, 1], clamp) }} />
      </AbsoluteFill>
      <AbsoluteFill style={{ backgroundColor: FOG, opacity: interpolate(second, [0, 3], [1, 0], clamp) }} />
      <div style={{ position: 'absolute', top: 330, width: '100%', textAlign: 'center', color: CREAM, fontFamily: 'Card Text', fontSize: 38, lineHeight: 1.7 }}>
        Placeholder: ship
        <br />
        {sound && `( ${sound} )`}
      </div>
      <Name from={3.3} to={5.4}>Ocean Liner Whistle</Name>
      <AbsoluteFill style={{ backgroundColor: 'black', transform: `translateX(${hull}%)` }} />
    </AbsoluteFill>
  );
};

/** Leaves only the sky, and the sky goes up. */
const Plane: React.FC = () => {
  const second = useSecond();
  return (
    <>
      <Video file="plane" />
      <AbsoluteFill style={{ backgroundColor: 'black', opacity: interpolate(second, [0, 0.4], [1, 0], clamp) }} />
      <Name from={2.2} to={5.3}>Jericho Siren</Name>
      <Name from={6} to={7.9}>Doppler effect</Name>
    </>
  );
};

/** The camera comes down from the sky to the hall. */
const Sour: React.FC = () => {
  const down = interpolate(useSecond(), [0, 0.5], [1, 0], { ...clamp, easing: Easing.inOut(Easing.cubic) });
  return (
    <>
      <AbsoluteFill style={{ transform: `translateY(${-100 * (1 - down)}%)` }}>
        <Sequence from={-frames(8.4)} layout="none">
          <Video file="plane" />
        </Sequence>
      </AbsoluteFill>
      <AbsoluteFill style={{ transform: `translateY(${100 * down}%)` }}>
        <Video file="sour" />
      </AbsoluteFill>
    </>
  );
};

/** The parts of the tuning screen in panel.mp4. The world between them is left out. */
const PANEL = { width: 1156, height: 296 };
const PARTS = [
  [3, 43, 208, 183],
  [233, 43, 920, 183],
  [232, 238, 456, 57],
  [1028, 238, 60, 57],
  [1095, 238, 59, 57],
];
const PANEL_SCALE = 1040 / PANEL.width;

/** The conductor points the Wrench at the horn and tries three notes, on the screen that was open meanwhile. */
const Tune: React.FC = () => {
  const second = useSecond();
  const open = interpolate(second, [0.3, 0.5], [0, 1], { ...clamp, easing: settle }) * interpolate(second, [4.05, 4.2], [1, 0], clamp);
  const label: React.CSSProperties = { position: 'absolute', color: 'white', fontFamily: 'Card Text', fontSize: 32, lineHeight: '32px', textShadow: '4px 4px 0 #3f3f3f' };
  return (
    <>
      <Video file="tune" />
      <AbsoluteFill style={{ background: 'linear-gradient(transparent 50%, rgba(0, 0, 0, 0.75) 68%)', opacity: open }} />
      <div style={{ position: 'absolute', left: 20, top: 1150, ...PANEL, transformOrigin: '0 0', transform: `scale(${PANEL_SCALE})`, opacity: open }}>
        <Video file="panel" style={{ clipPath: `path('${PARTS.map(([x, y, w, h]) => `M${x} ${y}h${w}v${h}h${-w}z`).join('')}')` }} />
        <div style={{ ...label, top: 2, left: 233, width: 920, textAlign: 'center' }}>Tuning</div>
        <div style={{ ...label, top: 252, left: 18 }}>Blast Style</div>
      </div>
      <Words from={0.6} to={4.2} top={250} size={50}>{'New tuning screen'}</Words>
    </>
  );
};

const Finale: React.FC = () => {
  const second = useSecond();
  const soft = interpolate(second, [1.2, 2], [0, 1], clamp);
  return (
    <>
      <Video file="finale" style={{ filter: `blur(${12 * soft}px) brightness(${1 - 0.5 * soft})`, transform: `scale(${1 + 0.04 * soft})` }} />
      <AbsoluteFill style={{ opacity: soft, alignItems: 'center' }}>
        <Img src={staticFile('brand/title.png')} style={{ position: 'absolute', top: 480, width: 960 }} />
        <Img src={staticFile('brand/version.png')} style={{ position: 'absolute', top: 1000, width: 420 }} />
        <div style={{ position: 'absolute', top: 1220, whiteSpace: 'pre', textAlign: 'center', color: CREAM, fontFamily: 'Card Text', fontSize: 42, lineHeight: 1.6 }}>
          {'NeoForge 1.21.1\nForge and Fabric 1.20.1'}
        </div>
      </AbsoluteFill>
    </>
  );
};

/** Name of what sounds, over the part that YouTube covers. */
const Name: React.FC<{ from: number; to: number; children: string }> = (props) => <Words {...props} top={1340} size={40} />;

const Words: React.FC<{ from: number; to: number; top: number; size: number; children: string }> = ({ from, to, top, size, children }) => {
  const second = useSecond();
  const enter = interpolate(second, [from, from + 0.25], [0, 1], { ...clamp, easing: settle });
  const opacity = enter * interpolate(second, [to - 0.2, to], [1, 0], clamp);
  const edge = Math.max(4, Math.round(size / 11));
  const textShadow = [[0, edge], [edge, 0], [-edge, 0], [0, -edge]].map(([x, y]) => `${x}px ${y}px 0 ${DARK}`).join(', ');
  return (
    <div style={{ position: 'absolute', top, width: '100%', textAlign: 'center', color: CREAM, fontFamily: 'Card Title', fontSize: size, opacity, transform: `translateY(${(1 - enter) * 24}px)`, textShadow }}>
      {children}
    </div>
  );
};
