import React from 'react';
import { Composition } from 'remotion';
import { Clip } from './components/Clip';
import { FPS, HEIGHT, WIDTH } from './music';
import { SCRIPTS, scriptFrames } from './scripts';

export const Root: React.FC = () => (
  <>
    {SCRIPTS.map((script) => (
      <Composition
        key={script.id}
        id={script.id}
        component={Clip}
        defaultProps={{ script }}
        durationInFrames={scriptFrames(script)}
        fps={FPS}
        width={WIDTH}
        height={HEIGHT}
      />
    ))}
  </>
);
