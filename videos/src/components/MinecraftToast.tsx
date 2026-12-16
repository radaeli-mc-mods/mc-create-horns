import React from 'react';
import { Easing, Img, interpolate, staticFile, useCurrentFrame } from 'remotion';

export interface MinecraftToastProps {
  iconSrc?: string;
  icon?: React.ReactNode;
  title: string;
  description: string;
}

const MINECRAFT_FONT = '"Minecraft", "Courier New", monospace';

export const MinecraftToast: React.FC<MinecraftToastProps> = ({
  iconSrc,
  icon,
  title,
  description,
}) => {
  const frame = useCurrentFrame();

  const slideRaw = interpolate(frame, [4, 22], [0, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });
  const slideProgress = Easing.out(Easing.cubic)(slideRaw);
  const translateX = interpolate(slideProgress, [0, 1], [1080, 0]);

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
          <Img
            src={staticFile(iconSrc)}
            style={{
              width: 156,
              height: 156,
              objectFit: 'contain',
              imageRendering: 'pixelated',
              flexShrink: 0,
              filter: 'drop-shadow(0 4px 0 rgba(0, 0, 0, 0.5))',
            }}
          />
        ) : null}

        <div
          style={{
            display: 'flex',
            flexDirection: 'column',
            gap: 12,
            flex: 1,
            minWidth: 0,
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
      </div>
    </div>
  );
};
