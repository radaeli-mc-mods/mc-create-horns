import { useEffect } from 'react';
import { getRemotionEnvironment } from 'remotion';
import { seek } from '@remotion/studio';
import { FPS } from './music';

/** Pixels the mouse may move in a click. More is a drag, which moves the marker. */
const STILL = 3;

/** The frame in the label that the Studio gives to a marker, such as "Select marker Title at 00:12.30". */
const frameOf = (target: EventTarget | null) => {
  const label = target instanceof Element ? target.closest('button[aria-label*=" marker"]')?.getAttribute('aria-label') : null;
  const time = label?.match(/ at (?:(\d+):)?(\d+):(\d+)\.(\d+)$/);
  if (!time) return null;
  const [hours, minutes, seconds, frames] = time.slice(1).map((part) => Number(part ?? 0));
  return ((hours * 60 + minutes) * 60 + seconds) * FPS + frames;
};

/** A click on a marker only selects it in the Studio. With this it goes there too. */
export const useSeekToMarkers = () => {
  useEffect(() => {
    if (!getRemotionEnvironment().isStudio) return;
    let pressed: { frame: number; x: number } | null = null;
    const down = (event: PointerEvent) => {
      const frame = event.button === 0 ? frameOf(event.target) : null;
      pressed = frame === null ? null : { frame, x: event.clientX };
    };
    const up = (event: PointerEvent) => {
      if (pressed && Math.abs(event.clientX - pressed.x) < STILL) seek(pressed.frame);
      pressed = null;
    };
    window.addEventListener('pointerdown', down, true);
    window.addEventListener('pointerup', up, true);
    return () => {
      window.removeEventListener('pointerdown', down, true);
      window.removeEventListener('pointerup', up, true);
    };
  }, []);
};
