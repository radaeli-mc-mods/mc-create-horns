import React from 'react';
import { Composition, Still } from 'remotion';
import { Clip } from './components/Clip';
import { OPENING_FRAMES, Opening, SIZES } from './components/Opening';
import { SHOWCASE_FRAMES, Showcase } from './components/Showcase';
import { TITLE_INTRO_FRAMES, TitleIntro } from './components/TitleIntro';
import { VersionText, versionSize } from './components/VersionText';
import { FPS, HEIGHT, WIDTH } from './music';
import { SCRIPTS, introFrames, musicFrames } from './scripts';

export const Root: React.FC = () => (
  <>
    {SCRIPTS.map((script) => (
      <Composition
        key={script.id}
        id={script.id}
        component={Clip}
        defaultProps={{ script }}
        durationInFrames={introFrames(script) + musicFrames(script)}
        fps={FPS}
        width={WIDTH}
        height={HEIGHT}
      />
    ))}
    <Composition
      id="Showcase"
      component={Showcase}
      defaultProps={{ take: 'showcase' }}
      durationInFrames={SHOWCASE_FRAMES}
      fps={FPS}
      width={WIDTH}
      height={HEIGHT}
    />
    <Composition
      id="Opening"
      component={Opening}
      defaultProps={{ take: 'draft' as const }}
      calculateMetadata={({ props }) => SIZES[props.take]}
      durationInFrames={OPENING_FRAMES}
      fps={FPS}
      width={WIDTH}
      height={HEIGHT}
    />
    <Composition id="TitleIntro" component={TitleIntro} durationInFrames={TITLE_INTRO_FRAMES} fps={FPS} width={WIDTH} height={HEIGHT} />
    {/* Rendered by hand to public/brand/version.png */}
    <Still
      id="Version"
      component={VersionText}
      defaultProps={{ text: '0.3.0' }}
      calculateMetadata={({ props }) => versionSize(props.text)}
      width={WIDTH}
      height={HEIGHT}
    />
  </>
);
