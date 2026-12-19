import React from 'react';
import { Easing, Img, interpolate, staticFile, useCurrentFrame } from 'remotion';

export interface MinecraftToastProps {
  iconSrc?: string;
  rightIconSrc?: string;
  icon?: React.ReactNode;
  title: string;
  description: string;
  /** Local frame where it starts sliding in from the right. */
  enterAt?: number;
  /** Local frame where it starts sliding back out to the right (stays on screen when omitted). */
  exitAt?: number;
  /** Extra elements laid out in toast coordinates (1020x312), moving with it (e.g. a chip on its border). */
  children?: React.ReactNode;
}

/** Toast height and the centre line of its bottom border (frame rows 48-52 of 52, at 6x). */
export const TOAST_HEIGHT = 312;
export const TOAST_BOTTOM_BORDER_CENTER_Y = 300;

const MINECRAFT_FONT = '"Minecraft", "Courier New", monospace';

const ToastIcon: React.FC<{ src: string }> = ({ src }) => (
  <Img
    src={staticFile(src)}
    style={{
      width: 156,
      height: 156,
      objectFit: 'contain',
      imageRendering: 'pixelated',
      flexShrink: 0,
      filter: 'drop-shadow(0 4px 0 rgba(0, 0, 0, 0.5))',
    }}
  />
);

export const MinecraftToast: React.FC<MinecraftToastProps> = ({
  iconSrc,
  rightIconSrc,
  icon,
  title,
  description,
  enterAt = 4,
  exitAt,
  children,
}) => {
  const frame = useCurrentFrame();

  const slideRaw = interpolate(frame, [enterAt, enterAt + 18], [0, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });
  const slideProgress = Easing.out(Easing.cubic)(slideRaw);
  const exitProgress =
    exitAt === undefined
      ? 0
      : Easing.in(Easing.cubic)(
          interpolate(frame, [exitAt, exitAt + 18], [0, 1], {
            extrapolateLeft: 'clamp',
            extrapolateRight: 'clamp',
          }),
        );
  const translateX = interpolate(slideProgress - exitProgress, [0, 1], [1080, 0]);

  return (
    <div
      style={{
        position: 'absolute',
        top: 190,
        right: 30,
        width: 1020,
        height: 312,
        transform: `translateX(${translateX}px)`,
        pointerEvents: 'none',
      }}
    >
      {/* Pixel-accurate Minecraft Advancement Toast frame (170x52 @ 6x) */}
      <svg
        width="1020"
        height="312"
        viewBox="0 0 170 52"
        shapeRendering="crispEdges"
        style={{
          position: 'absolute',
          inset: 0,
          filter: 'drop-shadow(0 12px 24px rgba(0, 0, 0, 0.45))',
        }}
      >
        {/* Outer chamfered #000000 border */}
        <rect x="2" y="0" width="166" height="52" fill="#000000" />
        <rect x="1" y="1" width="168" height="50" fill="#000000" />
        <rect x="0" y="2" width="170" height="48" fill="#000000" />

        {/* Grey bevel #555555 */}
        <rect x="2" y="1" width="166" height="50" fill="#555555" />
        <rect x="1" y="2" width="168" height="48" fill="#555555" />

        {/* Inner #000000 seam */}
        <rect x="3" y="3" width="164" height="46" fill="#000000" />

        {/* Charcoal interior #212121 */}
        <rect x="4" y="4" width="162" height="44" fill="#212121" />
      </svg>

      {/* Toast content */}
      <div
        style={{
          position: 'relative',
          zIndex: 1,
          display: 'flex',
          alignItems: 'center',
          gap: 26,
          height: '100%',
          padding: '30px 36px 30px 30px',
          boxSizing: 'border-box',
        }}
      >
        {icon ? (
          <div
            style={{
              width: 156,
              height: 156,
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              flexShrink: 0,
              filter: 'drop-shadow(0 4px 0 rgba(0, 0, 0, 0.5))',
            }}
          >
            {icon}
          </div>
        ) : iconSrc ? (
          <ToastIcon src={iconSrc} />
        ) : null}

        <div
          style={{
            display: 'flex',
            flexDirection: 'column',
            gap: 12,
            flex: 1,
            minWidth: 0,
            textAlign: rightIconSrc ? 'center' : undefined,
          }}
        >
          <div
            style={{
              fontFamily: MINECRAFT_FONT,
              fontSize: 56,
              lineHeight: 1.1,
              color: '#FFFF00',
              textShadow: '5px 5px 0 #3F3F00',
              whiteSpace: 'nowrap',
              overflow: 'hidden',
              textOverflow: 'ellipsis',
            }}
          >
            {title}
          </div>
          <div
            style={{
              fontFamily: MINECRAFT_FONT,
              fontSize: 36,
              lineHeight: 1.28,
              color: '#FFFFFF',
              textShadow: '4px 4px 0 #3F3F3F',
            }}
          >
            {description}
          </div>
        </div>
        {rightIconSrc && <ToastIcon src={rightIconSrc} />}
      </div>

      {children}
    </div>
  );
};
