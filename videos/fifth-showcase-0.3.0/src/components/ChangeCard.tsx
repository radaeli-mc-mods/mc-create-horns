import React, { useEffect, useState } from 'react';
import { Easing, Img, continueRender, delayRender, cancelRender, interpolate, staticFile, useCurrentFrame } from 'remotion';
import { Change } from '../data/changes';
import { FRAMES_PER_TICK } from '../music';
import { CountIcon, kick } from './CountIcon';
import { CELLS, DopplerIcon } from './DopplerIcon';
import { GlowIcon } from './GlowIcon';
import { HeartIcon } from './HeartIcon';

/** One dot of the title font at 48 px. Everything on the card is a multiple of it. */
const DOT = 6;
const TITLE_SIZE = 8 * DOT;
/** One dot of the text: 5 pixels in 2560x1440. */
const TEXT_DOT = 3.75;
const TEXT_SIZE = 9 * TEXT_DOT;
const LINE = 12 * TEXT_DOT;
const PLATE = 34 * DOT;
const BAND = 14 * DOT;
const PANEL = PLATE - BAND - 2 * DOT;
/** The band and the panel start behind the plate. */
const TUCKED = 2 * DOT;
const FACES = { title: ['Card Title', 'fonts/press-start-2p.ttf'], text: ['Card Text', 'fonts/mojangles.otf'] } as const;

/** Frames of each part, from the start of the card. Nothing bounces but the count of the new horns: everything slows down into its place. */
const PLATE_IN = { at: 0, frames: 20 };
const BAND_IN = { at: 7, frames: 24 };
const PANEL_IN = { at: 16, frames: 22 };
const OUT = 20;
/** Frames in which the first lines go before others take their place. */
const TURN = 10;

const clamp = { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' } as const;
const settle = Easing.bezier(0.22, 1, 0.36, 1);
const leave = Easing.bezier(0.6, 0, 0.9, 0.4);

/** Moves by whole dots, like something made of blocks. */
const dots = (pixels: number) => Math.round(pixels / DOT) * DOT;

/** The fonts are not in Git: see README.md. */
export const useFonts = () => {
  const [handle] = useState(() => delayRender('Loading the fonts of the cards'));
  useEffect(() => {
    Promise.all(Object.values(FACES).map(([family, file]) => new FontFace(family, `url(${staticFile(file)})`).load()))
      .then((faces) => {
        faces.forEach((face) => document.fonts.add(face));
        continueRender(handle);
      })
      .catch(cancelRender);
  }, [handle]);
};

/** Width of the text in dots of its font. The title font has letters of one width. */
const titleWidth = (title: string) => title.length * TITLE_SIZE;

/**
 * An entry of the changelog: the framed icon of the advancements in the first showcase, now with a band of brass for the name
 * and a dark panel for the rest. The place is the upper left corner of the picture, in a box of 1920x1080.
 */
export const ChangeCard: React.FC<{ change: Change; frames: number }> = ({ change, frames }) => {
  useFonts();
  const frame = useCurrentFrame();
  const part = ({ at, frames: length }: { at: number; frames: number }) => interpolate(frame, [at, at + length], [0, 1], { ...clamp, easing: settle });
  const gone = interpolate(frame, [frames - OUT, frames], [0, 1], { ...clamp, easing: leave });
  const band = titleWidth(change.title) + 11 * DOT;
  const panel = 151 * DOT;
  const slide = (1 - part(PLATE_IN) + gone) * -(PLATE + panel + 120);
  return (
    <div style={{ position: 'absolute', left: 72, top: 78, transform: `translateX(${dots(slide)}px)`, filter: 'drop-shadow(0 10px 18px rgba(0, 0, 0, 0.45))' }}>
      <Panel
        texts={[
          { lines: change.lines, at: PANEL_IN.at },
          ...(change.then ? [{ lines: change.then.lines, at: (change.then.at - change.from) * FRAMES_PER_TICK }] : []),
        ]}
        width={panel}
        open={part(PANEL_IN)}
        frame={frame}
      />
      <Band title={change.title} width={band} open={part(BAND_IN)} />
      <Plate icons={change.icons} frame={frame} frames={frames} />
    </div>
  );
};

const Band: React.FC<{ title: string; width: number; open: number }> = ({ title, width, open }) => (
  <div style={{ position: 'absolute', left: PLATE - TUCKED, top: DOT, width: dots(width * open), height: BAND, overflow: 'hidden' }}>
    <div style={{ position: 'absolute', inset: 0, width, background: '#e79a24', borderTop: `${DOT}px solid #ffd06a`, borderBottom: `${DOT}px solid #a85f12`, boxSizing: 'border-box' }} />
    <div style={{ position: 'absolute', left: width - DOT, top: 0, width: DOT, height: BAND, background: '#ffd06a' }} />
    <div
      style={{
        position: 'absolute',
        left: TUCKED + 4 * DOT,
        top: 3 * DOT,
        font: `${TITLE_SIZE}px/${TITLE_SIZE}px "${FACES.title[0]}"`,
        whiteSpace: 'pre',
        color: '#fffdf2',
        textShadow: `0 ${DOT}px 0 #4a2208, ${DOT}px 0 0 #4a2208, ${DOT}px ${DOT}px 0 #4a2208`,
      }}
    >
      {title}
    </div>
  </div>
);

const Panel: React.FC<{ texts: { lines: string[]; at: number }[]; width: number; open: number; frame: number }> = ({ texts, width, open, frame }) => {
  const background = 'rgba(24, 20, 19, 0.86)';
  return (
    <div style={{ position: 'absolute', left: PLATE - TUCKED, top: DOT + BAND }}>
      <div style={{ position: 'absolute', width, height: dots(PANEL * open), overflow: 'hidden', background }}>
        {texts.flatMap(({ lines, at }, text) => lines.map((line, index) => (
          <div
            key={line}
            style={{
              position: 'absolute',
              left: TUCKED + 4 * DOT,
              top: 4 * TEXT_DOT + index * LINE,
              font: `${TEXT_SIZE}px/${TEXT_SIZE}px "${FACES.text[0]}"`,
              // The space of this file has 2.5 dots, and the one of the game 4
              wordSpacing: 1.5 * TEXT_DOT,
              whiteSpace: 'pre',
              color: '#ffffff',
              textShadow: `${TEXT_DOT}px ${TEXT_DOT}px 0 #3a3230`,
              opacity:
                interpolate(frame, [at + 6 + index * 5, at + 18 + index * 5], [0, 1], clamp) *
                (texts[text + 1] ? interpolate(frame, [texts[text + 1].at - TURN, texts[text + 1].at], [1, 0], clamp) : 1),
            }}
          >
            {line}
          </div>
        )))}
      </div>
    </div>
  );
};

/** The frame of an advancement, 34 dots wide. */
const Plate: React.FC<{ icons: string[]; frame: number; frames: number }> = ({ icons, frame, frames }) => {
  const box = (inset: number, cut: number, fill: string) => (
    <>
      <rect x={inset + cut} y={inset} width={34 - 2 * (inset + cut)} height={34 - 2 * inset} fill={fill} />
      <rect x={inset} y={inset + cut} width={34 - 2 * inset} height={34 - 2 * (inset + cut)} fill={fill} />
    </>
  );
  return (
    <div style={{ position: 'absolute', width: PLATE, height: PLATE, ...(icons[0] === 'count' && kick(frame)) }}>
      <svg width={PLATE} height={PLATE} viewBox="0 0 34 34" shapeRendering="crispEdges" style={{ position: 'absolute' }}>
        {box(0, 1, '#000000')}
        {box(1, 1, '#c98a2b')}
        <rect x={2} y={1} width={30} height={1} fill="#ffd06a" />
        {box(2, 0, '#000000')}
        {box(3, 0, '#2a2422')}
      </svg>
      {icons[0] === 'count' ? <CountIcon frame={frame} dot={DOT} /> : icons.map((icon, index) => (
        <Icon key={icon} icon={icon} frame={frame} from={index === 0 ? -99 : (frames * index) / icons.length} to={index === icons.length - 1 ? frames + 99 : (frames * (index + 1)) / icons.length} />
      ))}
    </div>
  );
};

const SWAP = 9;

/** Turns like a page into the next one. */
const Icon: React.FC<{ icon: string; frame: number; from: number; to: number }> = ({ icon, frame, from, to }) => {
  if (frame < from || frame >= to) return null;
  const width = Math.min(interpolate(frame, [from, from + SWAP], [0, 1], { ...clamp, easing: settle }), interpolate(frame, [to - SWAP, to], [1, 0], clamp));
  const light = interpolate(frame, [from, from + 26], [1.9, 1], clamp);
  const style: React.CSSProperties = { position: 'absolute', left: 5 * DOT, top: 5 * DOT, width: 24 * DOT, height: 24 * DOT, transform: `scaleX(${width})`, filter: `brightness(${light})` };
  // Up to the frame
  const Drawing = icon === 'doppler' ? DopplerIcon : icon === 'glow' ? GlowIcon : icon === 'heart' ? HeartIcon : null;
  if (Drawing) return <div style={{ ...style, left: 3 * DOT, top: 3 * DOT, width: CELLS * DOT, height: CELLS * DOT }}><Drawing /></div>;
  return <Img src={staticFile(`icons/${icon}.png`)} style={style} />;
};
