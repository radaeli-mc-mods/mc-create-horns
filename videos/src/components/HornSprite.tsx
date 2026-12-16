import React, { useEffect, useState } from 'react';
import { Img, cancelRender, continueRender, delayRender, staticFile } from 'remotion';

// Frame sequences exported by `python blockbench/tools/render_anim.py --export` into public/anim/.
export type AnimMeta = {
  id: string;
  frames: number;
  width: number;
  height: number;
  loop: boolean;
  /** Sequence frames where the horn's sound starts. */
  triggerFrames: number[];
  layer: 'behind' | 'front';
  /** Sprite box in fractions of the title box (top-left x/y, width, height); null for free-standing shots. */
  placement: { x: number; y: number; w: number; h: number } | null;
  /** Opaque px box over all frames: [left, top, right, bottom]. */
  content: [number, number, number, number];
  /** Sprite px: root block centre, base (lowest rest geometry) and every emitter per frame. */
  anchors: { root: [number, number]; base: [number, number]; emitters: [number, number][][] };
};

export const useAnimMetas = (ids: readonly string[]) => {
  const [metas, setMetas] = useState<Record<string, AnimMeta> | null>(null);
  const [handle] = useState(() => delayRender('Loading horn sprite metadata'));
  const key = ids.join(',');

  useEffect(() => {
    Promise.all(
      key
        .split(',')
        .map((id) =>
          fetch(staticFile(`anim/${id}.json`)).then((res) => {
            if (!res.ok) throw new Error(`anim/${id}.json: ${res.status}`);
            return res.json() as Promise<AnimMeta>;
          }),
        ),
    )
      .then((list) => {
        setMetas(Object.fromEntries(list.map((meta) => [meta.id, meta])));
        continueRender(handle);
      })
      .catch((err) => cancelRender(err));
  }, [key, handle]);

  return metas;
};

export const spriteFrameSrc = (meta: AnimMeta, index: number) => {
  const clamped = Math.max(0, Math.min(meta.frames - 1, Math.floor(index)));
  return staticFile(`anim/${meta.id}/${String(clamped).padStart(4, '0')}.png`);
};

export const HornSprite: React.FC<{
  meta: AnimMeta;
  index: number;
  left: number;
  top: number;
  width: number;
  height: number;
  style?: React.CSSProperties;
}> = ({ meta, index, left, top, width, height, style }) => (
  <Img
    src={spriteFrameSrc(meta, index)}
    style={{
      position: 'absolute',
      left,
      top,
      width,
      height,
      pointerEvents: 'none',
      ...style,
    }}
  />
);
