import React from 'react';
import { Composition, Still } from 'remotion';
import { Short } from './components/Short';
import { Thumbnail } from './components/Thumbnail';
import { SHORT_FRAMES } from './cut';
import { FPS, HEIGHT, WIDTH } from './music';

export const Root: React.FC = () => (
  <>
    <Composition id="Short" component={Short} durationInFrames={SHORT_FRAMES} fps={FPS} width={WIDTH} height={HEIGHT} />
    <Still id="Thumbnail" component={Thumbnail} width={WIDTH} height={HEIGHT} />
  </>
);
