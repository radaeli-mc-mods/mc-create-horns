// Damages copies of a valid JAR and expects each to be refused. Run after building: node --test tools/verify-jar.test.mjs
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import test from 'node:test';
import { fileURLToPath } from 'node:url';
import { readZip, verify } from './verify-jar.mjs';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const version = /^mod_version=(.+)$/m.exec(fs.readFileSync(path.join(ROOT, 'gradle.properties'), 'utf8'))[1].trim();
const TARGETS = [
  { minecraft: '1.21.1', loader: 'neoforge', java: 21 },
  { minecraft: '1.20.1', loader: 'forge', java: 17 },
  { minecraft: '1.20.1', loader: 'fabric', java: 17 },
];
const CLASS = 'com/radaeli/create_horns/api/HornMath.class';
const edit = (entries, name, change) => {
  assert(entries.has(name), `the test needs ${name}`);
  const text = entries.get(name).toString('utf8'), changed = change(text);
  assert.notEqual(changed, text, `the test did not change ${name}`);
  entries.set(name, Buffer.from(changed));
};

for (const target of TARGETS) {
  const id = `${target.loader}-${target.minecraft}`;
  const jar = path.join(ROOT, `targets/${target.minecraft}/${target.loader}/build/libs/horns-and-whistles-${version}+${target.minecraft}-${target.loader}.jar`);
  const skip = !fs.existsSync(jar) && `${id} is not built`;
  const old = target.minecraft === '1.20.1';
  const recipes = old ? 'recipes' : 'recipe';
  const metadata = { neoforge: 'META-INF/neoforge.mods.toml', forge: 'META-INF/mods.toml', fabric: 'fabric.mod.json' }[target.loader];
  const intact = skip ? new Map() : readZip(fs.readFileSync(jar));
  const options = { ...target, version };

  test(`${id}: the real JAR passes`, { skip }, () => assert.match(verify(intact, options), /15 horns, 15 recipes/));

  const refused = (name, pattern, damage) => test(`${id}: refuses ${name}`, { skip }, () => {
    const entries = new Map(intact);
    damage(entries);
    assert.throws(() => verify(entries, options), pattern);
  });
  refused('a class of a newer Java', /newer than/, entries => {
    const bytes = Buffer.from(entries.get(CLASS));
    bytes.writeUInt16BE(target.java + 45, 6);
    entries.set(CLASS, bytes);
  });
  refused('a showcase class', /showcase/, entries => entries.set('com/radaeli/create_horns/showcase/Showcase.class', entries.get(CLASS)));
  refused('a test class', /Test or showcase/, entries => entries.set('com/radaeli/create_horns/HornServiceTest.class', entries.get(CLASS)));
  refused('a class of another mod', /another mod/, entries => entries.set('com/simibubi/create/Create.class', entries.get(CLASS)));
  refused('a missing clip', /_loop\.ogg/, entries => entries.delete('assets/create_horns/sounds/horns/klaxon_horn/7_loop.ogg'));
  refused('a missing texture', /missing file/, entries => entries.delete('assets/create_horns/textures/block/bike_bell/atlas.png'));
  refused('a missing translation', /different keys/, entries => edit(entries, 'assets/create_horns/lang/pt_br.json', text => {
    const { 'block.create_horns.bike_bell': _, ...rest } = JSON.parse(text);
    return JSON.stringify(rest);
  }));
  refused('a recipe with the tag of another loader', /another loader/, entries => edit(entries, `data/create_horns/${recipes}/crafting/klaxon_horn.json`,
    text => text.replace(/"tag"\s*:\s*"[^"]+"/, target.loader === 'fabric' ? '"tag": "forge:plates/brass"' : '"tag": "c:brass_plates/x/y"')));
  refused('a recipe in the format of another version', /another version/, entries => edit(entries, `data/create_horns/${recipes}/crafting/bike_bell.json`, text => {
    const recipe = JSON.parse(text);
    recipe.result = old ? { id: 'create_horns:bike_bell' } : { item: 'create_horns:bike_bell' };
    return JSON.stringify(recipe);
  }));
  refused('a horn outside the tag', /Not in the tag of the horns/, entries => edit(entries, `data/create_horns/tags/${old ? 'blocks' : 'block'}/horns.json`,
    text => JSON.stringify({ values: JSON.parse(text).values.filter(horn => horn !== 'create_horns:jericho_siren') })));
  if (!old) {
    refused('horns that Loconautics panels cannot be bound to', /cannot be bound/, entries =>
      edit(entries, 'data/loconautics/data_maps/block/redstone_target.json', () => '{"values":{}}'));
  }
  refused('data in the folder of another version', /folder of another version/, entries =>
    entries.set(`data/create_horns/${old ? 'recipe' : 'recipes'}/extra.json`, Buffer.from('{}')));
  refused('metadata that was not expanded', /Unexpanded|Wrong mod version/, entries => edit(entries, metadata,
    text => text.replace(`${version}+${target.minecraft}`, '${version}')));
  refused('mixins that are not declared', /differ/, entries => entries.set('create_horns.extra.mixins.json', Buffer.from('{}')));
  if (old) {
    refused('mixins without a refmap', /refmap/, entries => edit(entries, 'create_horns.client.mixins.json', text => {
      const { refmap: _, ...rest } = JSON.parse(text);
      return JSON.stringify(rest);
    }));
    refused('an integration of 1.21.1', /only exists on 1\.21\.1/, entries =>
      entries.set('com/radaeli/create_horns/compat/sable/SableCompat.class', entries.get(CLASS)));
  }
}
