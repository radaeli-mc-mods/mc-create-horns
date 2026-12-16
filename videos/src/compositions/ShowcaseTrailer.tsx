import React from 'react';
import {
  CONTENT_DURATION_FRAMES,
  ClipWhipTransition,
} from '../components/ClipWhipTransition';
import {
  FoghornIntroTransition,
  REVEAL_START,
} from '../components/FoghornIntroTransition';

export const SHOWCASE_DURATION_FRAMES =
  REVEAL_START + CONTENT_DURATION_FRAMES; // 200 + 4345 = 4545 frames (75.75s @ 60fps)

export const ShowcaseTrailer: React.FC = () => {
  return (
    <FoghornIntroTransition>
      <ClipWhipTransition />
    </FoghornIntroTransition>
  );
};
