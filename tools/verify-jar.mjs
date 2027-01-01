// Inspects the production JAR of a target: metadata, bytecode, the 15 horns and what must not be in there.
// node tools/verify-jar.mjs --minecraft 1.21.1 --loader neoforge --java 21 --version 0.3.0 <jar>
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { pathToFileURL } from 'node:url';
import zlib from 'node:zlib';

const MOD_ID = 'create_horns';
const PACKAGE = 'com/radaeli/create_horns/';
const NOTES = 25;

/** Horns made in one piece at a crafting table, by the mechanical crafter and by an assembly line. */
export const HORNS = {
  crafting: ['bike_bell', 'brass_bugle', 'bulb_horn', 'car_dual_horn', 'klaxon_horn', 'scooter_beep'],
  mechanical_crafting: ['airship_tyfon', 'british_whistle', 'diesel_train_horn', 'jericho_siren', 'ocean_liner_whistle',
    'ship_foghorn', 'steam_chime_whistle'],
  sequenced_assembly: ['submarine_klaxon', 'truck_airhorn'],
};
const ONESHOT = ['bike_bell', 'bulb_horn'];
const MUFFLED = ['submarine_klaxon'];

/** Reads a ZIP into name -> contents. */
export function readZip(zip) {
  let end = zip.length - 22;
  while (end >= Math.max(0, zip.length - 65557) && zip.readUInt32LE(end) !== 0x06054b50) end--;
  assert(end >= 0 && zip.readUInt32LE(end) === 0x06054b50, 'Missing ZIP central directory');
  const entries = new Map();
  let offset = zip.readUInt32LE(end + 16);
  for (let index = 0; index < zip.readUInt16LE(end + 10); index++) {
    assert.equal(zip.readUInt32LE(offset), 0x02014b50, 'Invalid ZIP directory entry');
    const method = zip.readUInt16LE(offset + 10), size = zip.readUInt32LE(offset + 20);
    const nameLength = zip.readUInt16LE(offset + 28);
    const name = zip.subarray(offset + 46, offset + 46 + nameLength).toString('utf8');
    const local = zip.readUInt32LE(offset + 42);
    const start = local + 30 + zip.readUInt16LE(local + 26) + zip.readUInt16LE(local + 28);
    const compressed = zip.subarray(start, start + size);
    assert(!entries.has(name) || name.endsWith('/'), `Duplicate ZIP path: ${name}`);
    assert(method === 0 || method === 8, `Unsupported ZIP compression: ${method}`);
    entries.set(name, method === 8 ? zlib.inflateRawSync(compressed) : compressed);
    offset += 46 + nameLength + zip.readUInt16LE(offset + 30) + zip.readUInt16LE(offset + 32);
  }
  return entries;
}

/** Throws at the first problem. entries: name -> Buffer. */
export function verify(entries, { minecraft, loader, java, version }) {
  const read = name => {
    assert(entries.has(name), `Missing ${name}`);
    return entries.get(name).toString('utf8');
  };
  const json = name => {
    try {
      return JSON.parse(read(name));
    } catch (error) {
      throw new Error(`${name}: ${error.message}`);
    }
  };
  const old = minecraft === '1.20.1';
  const horns = Object.values(HORNS).flat();

  // What does not belong in the JAR
  for (const [name, contents] of entries) {
    assert(!name.endsWith('.jar'), `Bundled JAR: ${name}`);
    if (name.endsWith('.class')) {
      assert(name.startsWith(PACKAGE), `Class of another mod: ${name}`);
      assert(!name.startsWith(PACKAGE + 'showcase/') && !name.startsWith(PACKAGE + 'gametest/')
        && !/(Test|Tests|Benchmark)(\$.*)?\.class$/.test(name) && !name.startsWith(PACKAGE + 'testutil/'), `Test or showcase class: ${name}`);
      assert.equal(contents.readUInt32BE(0), 0xcafebabe, `Invalid class: ${name}`);
      assert(contents.readUInt16BE(6) <= java + 44, `Class for a Java newer than ${java}: ${name}`);
      if (old) assert(!/\/compat\/(sable|loconautics)\//.test(name), `Integration that only exists on 1.21.1: ${name}`);
    }
    assert(!name.includes('create_horns_showcase') && !name.includes('create_horns_synth') && !name.includes('/new_'), `Showcase file: ${name}`);
    if (old) assert(!name.includes('loconautics') && !name.includes('sable'), `File of a 1.21.1 integration: ${name}`);
  }

  // Metadata
  const metadataFile = { neoforge: 'META-INF/neoforge.mods.toml', forge: 'META-INF/mods.toml', fabric: 'fabric.mod.json' }[loader];
  for (const other of ['META-INF/neoforge.mods.toml', 'META-INF/mods.toml', 'fabric.mod.json']) {
    assert(other === metadataFile || !entries.has(other), `Metadata of another loader: ${other}`);
  }
  const metadata = read(metadataFile);
  for (const file of [metadataFile, 'pack.mcmeta']) assert(!read(file).includes('${'), `Unexpanded metadata: ${file}`);
  assert.equal(json('pack.mcmeta').pack.pack_format, old ? 15 : 34, 'Wrong pack format');
  const mixinConfigs = [];
  if (loader === 'fabric') {
    const mod = JSON.parse(metadata);
    assert.equal(mod.id, MOD_ID, 'Wrong mod ID');
    assert.equal(mod.version, `${version}+${minecraft}`, 'Wrong mod version');
    for (const dependency of ['minecraft', 'fabricloader', 'fabric-api', 'create', 'forgeconfigapiport']) {
      assert(mod.depends?.[dependency], `Missing dependency: ${dependency}`);
    }
    for (const entry of Object.values(mod.entrypoints).flat()) {
      assert(entries.has(`${entry.replaceAll('.', '/')}.class`), `Missing entry point: ${entry}`);
    }
    read(mod.accessWidener ?? 'an access widener');
    mixinConfigs.push(...mod.mixins.map(entry => entry.config ?? entry));
  } else {
    assert(metadata.includes(`modId="${MOD_ID}"`), 'Wrong mod ID');
    assert(metadata.includes(`version="${version}+${minecraft}"`), 'Wrong mod version');
    const sections = metadata.split(`[[dependencies.${MOD_ID}]]`).slice(1);
    const required = loader === 'forge' ? 'mandatory=true' : 'type="required"';
    for (const dependency of [loader, 'minecraft', 'create']) {
      assert(sections.some(s => s.includes(`modId="${dependency}"`) && s.includes(required)), `Missing dependency: ${dependency}`);
    }
    for (const dependency of ['sable', 'aeronautics_bundled', 'loconautics']) {
      const declared = sections.find(s => s.includes(`modId="${dependency}"`));
      if (old) assert(!metadata.includes(dependency), `Dependency that only exists on 1.21.1: ${dependency}`);
      else assert(declared?.includes('type="optional"'), `Dependency is not optional: ${dependency}`);
    }
    read('META-INF/accesstransformer.cfg');
    if (loader === 'forge') {
      const manifest = read('META-INF/MANIFEST.MF').replace(/\r?\n /g, '');
      mixinConfigs.push(...(/^MixinConfigs: *(.+)$/m.exec(manifest)?.[1].trim().split(',') ?? []));
    } else {
      mixinConfigs.push(...[...metadata.matchAll(/\[\[mixins]]\s+config="([^"]+)"/g)].map(match => match[1]));
    }
  }

  // Mixins
  assert(mixinConfigs.includes(`${MOD_ID}.client.mixins.json`), 'The client mixins are not declared');
  const packed = [...entries.keys()].filter(name => name.endsWith('.mixins.json'));
  assert.deepEqual([...mixinConfigs].sort(), packed.sort(), 'Mixin configurations in the metadata and in the JAR differ');
  for (const config of mixinConfigs) {
    const mixins = json(config);
    assert.equal(mixins.compatibilityLevel, `JAVA_${java}`, `Wrong compatibility level: ${config}`);
    const classes = [...mixins.mixins ?? [], ...mixins.client ?? []];
    assert(classes.length > 0, `No mixins: ${config}`);
    for (const name of classes) read(`${mixins.package.replaceAll('.', '/')}/${name.replaceAll('.', '/')}.class`);
    // 1.20.1 runs on names other than the ones the mod is written with
    if (old) {
      assert(mixins.refmap, `No refmap: ${config}`);
      assert(Object.keys(json(mixins.refmap).mappings).length > 0, `Empty refmap: ${mixins.refmap}`);
    }
  }

  // Assets
  const assets = `assets/${MOD_ID}/`;
  const local = (id, folder, suffix, from) => {
    if (typeof id === 'string' && id.startsWith(`${MOD_ID}:`)) {
      const file = `${assets}${folder}/${id.slice(MOD_ID.length + 1)}${suffix}`;
      assert(entries.has(file), `${from} points to a missing file: ${file}`);
    }
  };
  for (const name of entries.keys()) {
    if (name.startsWith(`${assets}models/`) && name.endsWith('.json')) {
      const model = json(name);
      local(model.parent, 'models', '.json', name);
      for (const texture of Object.values(model.textures ?? {})) local(texture, 'textures', '.png', name);
    }
  }
  const sounds = json(`${assets}sounds.json`);
  for (const [event, sound] of Object.entries(sounds)) {
    for (const clip of sound.sounds) local(clip.name ?? clip, 'sounds', '.ogg', event);
  }
  const languages = ['en_us', 'pt_br'].map(name => json(`${assets}lang/${name}.json`));
  assert.deepEqual(Object.keys(languages[0]).sort(), Object.keys(languages[1]).sort(), 'The translations have different keys');
  for (const horn of horns) {
    const states = json(`${assets}blockstates/${horn}.json`);
    for (const variant of Object.values(states.variants)) local(variant.model, 'models', '.json', horn);
    read(`${assets}models/item/${horn}.json`);
    for (const language of languages) assert(language[`block.${MOD_ID}.${horn}`], `Missing translation: ${horn}`);
    for (const part of ONESHOT.includes(horn) ? ['oneshot'] : ['start', 'loop', 'end']) {
      for (const suffix of MUFFLED.includes(horn) ? ['', '_muffled'] : ['']) {
        for (let note = 0; note < NOTES; note++) read(`${assets}sounds/horns/${horn}/${note}_${part}${suffix}.ogg`);
      }
    }
  }

  // Data, in the folders and fields of the version
  const folders = old ? { recipes: 'recipes', loot: 'loot_tables', blocks: 'tags/blocks', items: 'tags/items' }
    : { recipes: 'recipe', loot: 'loot_table', blocks: 'tags/block', items: 'tags/item' };
  const wrong = old ? /^data\/[^/]+\/(recipe|loot_table|tags\/(block|item))\// : /^data\/[^/]+\/(recipes|loot_tables|tags\/(blocks|items))\//;
  for (const name of entries.keys()) assert(!wrong.test(name), `Data in a folder of another version: ${name}`);
  const pickaxe = json(`data/minecraft/${folders.blocks}/mineable/pickaxe.json`).values;
  const tagged = json(`data/${MOD_ID}/${folders.blocks}/horns.json`).values;
  if (!old) {
    const targets = json('data/loconautics/data_maps/block/redstone_target.json').values;
    assert.equal(targets[`#${MOD_ID}:horns`]?.kind, 'analog', 'Loconautics panels cannot be bound to the horns');
  }
  for (const horn of horns) {
    assert(pickaxe.includes(`${MOD_ID}:${horn}`), `No tool breaks ${horn}`);
    assert(tagged.includes(`${MOD_ID}:${horn}`), `Not in the tag of the horns: ${horn}`);
    assert(json(`data/${MOD_ID}/${folders.loot}/blocks/${horn}.json`).pools.length > 0, `No loot: ${horn}`);
  }
  const tagRule = { neoforge: /^c:[a-z_]+(\/[a-z_]+)?$/, forge: /^forge:[a-z_]+\/[a-z_]+$/, fabric: /^c:([a-z]+_(plates|nuggets|ingots|blocks)|wrenches)$/ }[loader];
  const checkTags = (value, from) => {
    if (Array.isArray(value)) value.forEach(item => checkTags(item, from));
    else if (value && typeof value === 'object') {
      if (typeof value.tag === 'string' && !value.tag.startsWith('minecraft:')) {
        assert(tagRule.test(value.tag), `Tag of another loader in ${from}: ${value.tag}`);
      }
      Object.values(value).forEach(item => checkTags(item, from));
    }
  };
  const resultKey = old ? 'item' : 'id', otherKey = old ? 'id' : 'item';
  const checkResult = (result, from) => assert(result?.[resultKey] && !(otherKey in result), `Result in the format of another version: ${from}`);
  let recipes = 0;
  for (const [type, names] of Object.entries(HORNS)) {
    for (const horn of names) {
      const file = `data/${MOD_ID}/${folders.recipes}/${type}/${horn}.json`;
      const recipe = json(file);
      checkTags(recipe, file);
      if (type === 'sequenced_assembly') {
        const [key, other] = old ? ['transitionalItem', 'transitional_item'] : ['transitional_item', 'transitionalItem'];
        assert(recipe[key]?.[resultKey] && !(other in recipe), `Transitional item in the format of another version: ${file}`);
        for (const result of [...recipe.results, ...recipe.sequence.flatMap(step => step.results)]) checkResult(result, file);
        assert(recipe.results.some(result => result[resultKey] === `${MOD_ID}:${horn}`), `Wrong result: ${file}`);
      } else {
        checkResult(recipe.result, file);
        assert.equal(recipe.result[resultKey], `${MOD_ID}:${horn}`, `Wrong result: ${file}`);
        if (type === 'mechanical_crafting') {
          assert((old ? 'acceptMirrored' : 'accept_mirrored') in recipe, `Mirroring in the format of another version: ${file}`);
        }
      }
      recipes++;
    }
  }
  const packedRecipes = [...entries.keys()].filter(name => name.startsWith(`data/${MOD_ID}/${folders.recipes}/`) && name.endsWith('.json'));
  assert.equal(packedRecipes.length, recipes, 'There are recipes this script does not know');
  return `Verified ${loader} ${minecraft}: ${horns.length} horns, ${recipes} recipes, ${Object.keys(sounds).length} sound events, ${entries.size} files`;
}

if (import.meta.url === pathToFileURL(process.argv[1]).href) {
  const args = process.argv.slice(2);
  const options = {};
  while (args[0]?.startsWith('--')) options[args.shift().slice(2)] = args.shift();
  const { minecraft, loader, java, version } = options;
  assert(args.length === 1 && minecraft && loader && java && version,
    'Usage: node verify-jar.mjs --minecraft <version> --loader <loader> --java <version> --version <mod version> <jar>');
  const expected = `horns-and-whistles-${version}+${minecraft}-${loader}.jar`;
  assert.equal(path.basename(args[0]), expected, 'Wrong file name');
  console.log(verify(readZip(fs.readFileSync(args[0])), { minecraft, loader, java: Number(java), version }));
}
