package com.radaeli.create_horns.api;

import java.util.List;
import java.util.Objects;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.tuning.BlastStyle;
import com.radaeli.create_horns.tuning.HornTuning;

/**
 * Data-driven description of one horn (PRD §6, "Dados"). Adding a horn = one definition registered in
 * {@link HornRegistry} before registries fire, plus assets (models, sounds, lang, recipe, loot table).
 *
 * <p>Clip durations ({@code oneshotTicks}, {@code startTicks}, {@code endTicks}) are used by the server to
 * time phase transitions and by the client as a fallback when a clip is missing. Keep them in step with the
 * audio pipeline's {@code meta.json}.
 *
 * <p>{@code animator} is a key, not a class: the client render module maps it to a {@code HornAnimator}
 * implementation so this common class never touches client code.
 */
public final class HornDefinition implements ClipTimings {
    private static final String NOTE = "Note";
    private static final String TUNING = "Tuning";

    private final ResourceLocation id;
    private final HornTier tier;
    private final int maxDistance;
    private final float volume;
    private final AudioMode audioMode;
    private final boolean supportsTrainWhistle;
    private final boolean handheld;
    private final boolean muffledVariant;
    private final boolean silent;
    private final List<HornNote> notes;
    private final List<HornNote> untunedNotes;
    private final int defaultNote;
    private final HornMultiblock multiblock;
    private final ResourceLocation animator;
    private final int oneshotTicks;
    private final int oneshotRepeatTicks;
    private final int startTicks;
    private final int endTicks;
    private final int minSustainTicks;
    private final double pulse;
    private final VoxelShape shapeNorth;
    private final VoxelShape frontShapeNorth;
    private final VoxelShape outlineNorth;
    private final VoxelShape frontOutlineNorth;
    private final VoxelShape movingOutlineNorth;
    private final boolean tunable;
    private final int rootKey;
    private final ResourceLocation clips;
    private final boolean windDriven;
    private final boolean prototype;
    private final double reach;

    private HornDefinition(Builder b) {
        this.id = b.id;
        this.tier = Objects.requireNonNull(b.tier, "tier");
        this.maxDistance = b.maxDistance;
        this.volume = b.volume;
        this.audioMode = b.audioMode;
        this.supportsTrainWhistle = b.supportsTrainWhistle;
        this.handheld = b.handheld;
        this.muffledVariant = b.muffledVariant;
        this.silent = b.silent;
        this.clips = b.clips == null ? b.id : b.clips;
        this.windDriven = b.windDriven;
        this.prototype = b.prototype;
        this.reach = b.reach;
        this.tunable = b.tunedHz > 0;
        double key = tunable ? 69 + 12 * Math.log(b.tunedHz / 440) / Math.log(2) : 0;
        this.rootKey = (int) Math.round(key);
        this.untunedNotes = List.copyOf(b.notes);
        this.notes = tunable ? List.of(HornNote.of("tuned", 1)) : untunedNotes;
        this.defaultNote = tunable ? HornTuning.DEFAULT.encode() : Math.max(0, Math.min(b.defaultNote, notes.size() - 1));
        this.multiblock = b.multiblock;
        this.animator = b.animator == null ? b.id : b.animator;
        this.oneshotTicks = b.oneshotTicks;
        this.oneshotRepeatTicks = b.oneshotRepeatTicks;
        this.startTicks = b.startTicks;
        this.endTicks = b.endTicks;
        this.minSustainTicks = b.minSustainTicks;
        this.pulse = b.pulse * Math.pow(2, (rootKey - key) / 12); // the clips are tuned to the scale
        this.shapeNorth = b.shapeNorth;
        this.frontShapeNorth = b.frontShapeNorth;
        this.outlineNorth = b.outlineNorth == null ? b.shapeNorth : b.outlineNorth;
        this.frontOutlineNorth = b.frontOutlineNorth == null ? b.frontShapeNorth : b.frontOutlineNorth;
        this.movingOutlineNorth = b.movingOutlineNorth == null ? outlineNorth : b.movingOutlineNorth;
        if (untunedNotes.isEmpty()) throw new IllegalArgumentException("Horn " + id + " needs at least one note");
        if (handheld && multiblock != HornMultiblock.SINGLE)
            throw new IllegalArgumentException("Handheld horn " + id + " must be a single block");
    }

    public static Builder builder(ResourceLocation id) {
        return new Builder(id);
    }

    /** Whether the horn has a clip for every note, and a whole {@link HornTuning} in place of a note index. */
    public boolean isTunable() { return tunable; }
    /** Tunable colossal horns play at full volume for several blocks around them and pass the usual gain cap. */
    public boolean isOverpowering() { return tunable && tier == HornTier.COLOSSAL; }
    /** Middle note of a tunable horn, as a MIDI key. */
    public int rootKey() { return rootKey; }
    public ResourceLocation id() { return id; }
    /** Path part of the id, used for block/item/sound names. */
    public String name() { return id.getPath(); }
    public HornTier tier() { return tier; }
    public int maxDistance() { return maxDistance; }
    public float volume() { return volume; }
    public AudioMode audioMode() { return audioMode; }
    public boolean supportsTrainWhistle() { return supportsTrainWhistle; }
    public boolean handheld() { return handheld; }
    public boolean hasMuffledVariant() { return muffledVariant; }
    /** No clips yet: the horn animates and emits particles, but plays nothing and the world does not react to it. */
    public boolean silent() { return silent; }
    /** Sounds only with the wind of a moving vehicle, and a signal arms it: {@code WindSirenBlock}. */
    public boolean windDriven() { return windDriven; }
    /** Still being tried out: in the game, but not in the {@link HornRegistry#catalog()}. */
    public boolean prototype() { return prototype; }
    /** How far its moving parts reach out of its block, in blocks. */
    public double reach() { return reach; }
    public List<HornNote> notes() { return notes; }
    public int defaultNote() { return defaultNote; }
    public HornNote note(int index) { return notes.get(Math.floorMod(index, notes.size())); }
    /** A valid note from a saved one: an index into {@link #notes()}, or an encoded {@link HornTuning}. */
    public int noteIndex(int saved) {
        return isTunable() ? HornTuning.decode(saved).encode() : Math.floorMod(saved, notes.size());
    }
    /**
     * The note in the saved data of a horn block. Before horns were tunable they saved an index into a few notes; those
     * become the closest note of the scale.
     */
    public int savedNote(@Nullable CompoundTag tag) {
        if (tag == null) return defaultNote;
        if (!tunable) return tag.contains(NOTE) ? noteIndex(tag.getInt(NOTE)) : defaultNote;
        if (tag.contains(TUNING)) return noteIndex(tag.getInt(TUNING));
        if (!tag.contains(NOTE)) return defaultNote;
        float pitch = untunedNotes.get(Math.floorMod(tag.getInt(NOTE), untunedNotes.size())).pitch();
        return HornTuning.DEFAULT.atPitch(pitch).encode();
    }
    /** Writes what {@link #savedNote} reads. */
    public void saveNote(CompoundTag tag, int note) {
        tag.putInt(tunable ? TUNING : NOTE, note);
    }
    /** Whether the horn sounds once at this note however long it is held, as a tunable horn set to Short does. */
    public boolean tootsOnce(int note) {
        return tunable && HornTuning.decode(note).style() == BlastStyle.SHORT;
    }
    /** The note the Wrench selects after {@code note}. */
    public int nextNote(int note) {
        if (!isTunable()) return (note + 1) % notes.size();
        HornTuning tuning = HornTuning.decode(note);
        return tuning.with(tuning.mood().ordinal(), (tuning.note() + 1) % (HornTuning.MAX_NOTE + 1)).encode();
    }
    public HornMultiblock multiblock() { return multiblock; }
    public ResourceLocation animator() { return animator; }
    @Override public int oneshotTicks() { return oneshotTicks; }
    /** Interval (ticks) between re-triggers when a {@link AudioMode#ONESHOT} horn is held; {@code 0} disables repeat. */
    public int oneshotRepeatTicks() { return oneshotRepeatTicks; }
    @Override public int startTicks() { return startTicks; }
    @Override public int endTicks() { return endTicks; }
    public int minSustainTicks() { return minSustainTicks; }
    /** Beats per second that the whole sound repeats at on its recorded note, to line its clips up; {@code 0} if it has none. */
    public double pulse() { return pulse; }
    /** Collision box in the north-facing orientation (back part for two-block horns). */
    public VoxelShape shapeNorth() { return shapeNorth; }
    /** Collision box of the front part, north-facing (two-block horns only). */
    public VoxelShape frontShapeNorth() { return frontShapeNorth; }
    /** Selection outline, north-facing (back part for two-block horns). Defaults to {@link #shapeNorth()}. */
    public VoxelShape outlineNorth() { return outlineNorth; }
    /** Selection outline of the front part, north-facing (two-block horns only). Defaults to {@link #frontShapeNorth()}. */
    public VoxelShape frontOutlineNorth() { return frontOutlineNorth; }
    /** Selection outline while the horn is drawn away from its rest pose (single-block horns only). Defaults to {@link #outlineNorth()}. */
    public VoxelShape movingOutlineNorth() { return movingOutlineNorth; }

    /** Sound event id for a clip part: {@code create_horns:horn.<id>.<part>} (PRD §6.1), with the id of the horn whose clips it plays. */
    public ResourceLocation soundId(String part) {
        return CreateHorns.id(clips.getNamespace(), "horn." + clips.getPath() + "." + part);
    }

    /** Sound event id for a clip part of a tunable horn at one of its notes: {@code create_horns:horn.<id>.<note>.<part>}. */
    public ResourceLocation soundId(int note, String part) {
        return soundId(note + "." + part);
    }

    /** Clip parts this horn uses (including {@code *_muffled} variants when enabled). Empty for a {@link #silent()} horn. */
    public List<String> soundParts() {
        if (silent) return List.of();
        if (audioMode == AudioMode.ONESHOT) {
            return muffledVariant ? List.of("oneshot", "oneshot_muffled") : List.of("oneshot");
        }
        return muffledVariant
                ? List.of("start", "loop", "end", "start_muffled", "loop_muffled", "end_muffled")
                : List.of("start", "loop", "end");
    }

    @Override
    public String toString() {
        return "HornDefinition[" + id + "]";
    }

    public static final class Builder {
        private final ResourceLocation id;
        private HornTier tier;
        private int maxDistance = 64;
        private float volume = 1.0f;
        private AudioMode audioMode = AudioMode.THREE_PART;
        private boolean supportsTrainWhistle = true;
        private boolean handheld;
        private boolean muffledVariant;
        private boolean silent;
        private List<HornNote> notes = List.of(HornNote.of("low", 0.84f), HornNote.of("mid", 1.0f), HornNote.of("high", 1.19f));
        private int defaultNote = 1;
        private HornMultiblock multiblock = HornMultiblock.SINGLE;
        private ResourceLocation animator;
        private int oneshotTicks = 20;
        private int oneshotRepeatTicks;
        private int startTicks = 10;
        private int endTicks = 12;
        private int minSustainTicks = 6;
        private double pulse;
        private VoxelShape shapeNorth = Shapes.block();
        private VoxelShape frontShapeNorth = Shapes.block();
        private VoxelShape outlineNorth;
        private VoxelShape frontOutlineNorth;
        private VoxelShape movingOutlineNorth;
        private double tunedHz;
        private ResourceLocation clips;
        private boolean windDriven;
        private boolean prototype;
        private double reach;

        private Builder(ResourceLocation id) {
            this.id = Objects.requireNonNull(id, "id");
        }

        public Builder tier(HornTier tier) { this.tier = tier; return this; }
        public Builder maxDistance(int blocks) { this.maxDistance = blocks; return this; }
        public Builder volume(float volume) { this.volume = volume; return this; }
        public Builder audioMode(AudioMode mode) { this.audioMode = mode; return this; }
        /** Opt-in no-op (enabled by default for all horns). */
        public Builder trainWhistle() { this.supportsTrainWhistle = true; return this; }
        /** Excludes this horn from Create's train whistle (sprint key and scheduled arrival). */
        public Builder noTrainWhistle() { this.supportsTrainWhistle = false; return this; }
        public Builder handheld() { this.handheld = true; return this; }
        public Builder muffledVariant() { this.muffledVariant = true; return this; }
        /**
         * Horn without clips. The timings still drive its phases. Also excluded from the train whistle, so it never
         * replaces an audible whistle with silence.
         */
        public Builder silent() { this.silent = true; return noTrainWhistle(); }
        /**
         * Makes the horn tunable: it gets the tuning screen, and needs a clip for each note of two octaves, named
         * {@code horn.<id>.<note>.<part>}. Its {@link #notes} then only translate the notes in older saves.
         *
         * @param hz pitch of its middle note, which is rounded to the scale
         */
        public Builder tuned(double hz) { this.tunedHz = hz; return this; }
        /** Plays the clips of another horn, which has the same timings and pitch. */
        public Builder clipsOf(HornDefinition horn) { this.clips = horn.id; return this; }
        /** Sounds with the wind instead of the signal. Excluded from the train whistle. */
        public Builder windDriven() { this.windDriven = true; return noTrainWhistle(); }
        public Builder prototype() { this.prototype = true; return this; }
        /** How far the moving parts reach out of the block, in blocks, so that they are drawn while the block is out of view. */
        public Builder reach(double blocks) { this.reach = blocks; return this; }
        public Builder notes(int defaultNote, HornNote... notes) { this.notes = List.of(notes); this.defaultNote = defaultNote; return this; }
        public Builder multiblock(HornMultiblock multiblock) { this.multiblock = multiblock; return this; }
        public Builder animator(ResourceLocation key) { this.animator = key; return this; }
        public Builder oneshotTicks(int ticks) { this.oneshotTicks = ticks; return this; }
        /** Repeat interval in ticks while a one-shot horn is held (redstone / vehicle key). */
        public Builder oneshotRepeatTicks(int ticks) { this.oneshotRepeatTicks = ticks; return this; }
        /** Durations of the start and end clips plus the minimum sustain of a manual tap. */
        public Builder timing(int startTicks, int minSustainTicks, int endTicks) {
            this.startTicks = startTicks;
            this.minSustainTicks = minSustainTicks;
            this.endTicks = endTicks;
            return this;
        }
        /**
         * For a horn whose whole sound repeats at one rate, like a siren on a shaft: beats per second of the loop clip. The
         * clips are then crossfaded in step. The start and loop clips must end with a whole beat, and the pitch must be
         * steady in the last 3 ticks of the start clip and the first 3 of the end clip.
         */
        public Builder pulse(double beatsPerSecond) { this.pulse = beatsPerSecond; return this; }
        /** Collision box in pixel units (0..16), north-facing. Also the selection outline unless {@link #outline} is set. */
        public Builder shape(VoxelShape north) { this.shapeNorth = north; return this; }
        public Builder shape(double x1, double y1, double z1, double x2, double y2, double z2) {
            return shape(Block.box(x1, y1, z1, x2, y2, z2));
        }
        public Builder frontShape(VoxelShape north) { this.frontShapeNorth = north; return this; }
        /** Selection outline in pixel units (0..16), north-facing, when it follows the model closer than the collision box. */
        public Builder outline(VoxelShape north) { this.outlineNorth = north; return this; }
        public Builder frontOutline(VoxelShape north) { this.frontOutlineNorth = north; return this; }
        /** Leave out the parts that swing or spin away from the {@link #outline}. */
        public Builder movingOutline(VoxelShape north) { this.movingOutlineNorth = north; return this; }

        public HornDefinition build() {
            return new HornDefinition(this);
        }
    }
}
