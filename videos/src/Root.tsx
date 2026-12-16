import React from 'react';
import { Composition } from 'remotion';
import {
  SHOWCASE_DURATION_FRAMES,
  ShowcaseTrailer,
} from './compositions/ShowcaseTrailer';
import { VIDEO_FPS, VIDEO_HEIGHT, VIDEO_WIDTH } from './data/clips';

export const RemotionRoot: React.FC = () => {
  return (
    <Composition
      id="ShowcaseTrailer"
      component={ShowcaseTrailer}
      durationInFrames={SHOWCASE_DURATION_FRAMES}
      fps={VIDEO_FPS}
      width={VIDEO_WIDTH}
      height={VIDEO_HEIGHT}
    />
  );
};
