package mchorse.bbs_mod.actions.crowd;

import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.utils.keyframes.Keyframe;

import java.util.List;

/**
 * Decides which crowd members jump on a given tick.
 *
 * <p>Only the decision. The jump itself is a real one - the member is given upward velocity and
 * gravity brings it back - which is how the crowd behaviour clip has always done it. Placing
 * members along an authored arc instead meant owning their vertical position outright, and
 * getting that even slightly wrong put them under the floor.</p>
 */
public final class CrowdJumpEvaluator
{
    /* Salts, so a member's choice and its per-tick roll come from the same generator without
     * being the same number. */
    private static final int CHOICE_SALT = 0x5A91;
    private static final int ROLL_SALT = 0x9E37;
    private static final int POWER_SALT = 0x7C15;

    /* A jump added on top of a route, rather than handed to the physics. */
    private static final double WALKING_HEIGHT = 0.9D;
    private static final double WALKING_DURATION = 12D;
    private static final double WALKING_MAX_GAP = WALKING_DURATION * 12D;

    private CrowdJumpEvaluator()
    {}

    public static Frame frame(Replay replay, float filmTick)
    {
        mchorse.bbs_crowd.access.ReplayCrowdChannels channels = replay == null ? null : mchorse.bbs_crowd.access.ReplayCrowdChannels.of(replay.keyframes);
        if (channels == null || channels.crowdJump.isEmpty())
        {
            return null;
        }

        float tick = localTick(replay, filmTick);
        CrowdJump jump = channels.crowdJump.interpolate(tick);

        if (jump == null || jump.amount <= 0F)
        {
            return null;
        }

        return new Frame(replay.getId().hashCode(), tick, anchor(channels.crowdJump, tick),
            jump.amount, jump.rate, jump.random);
    }

    /**
     * The tick of the keyframe in effect, which a single jump is counted from.
     *
     * <p>Only matters at rate 0, where a member jumps once: the jump belongs to the keyframe that
     * asked for it, so dropping a keyframe on the timeline is one jump there.</p>
     */
    private static float anchor(mchorse.bbs_mod.utils.keyframes.KeyframeChannel<CrowdJump> channel, float tick)
    {
        List<Keyframe<CrowdJump>> list = channel.getKeyframes();
        float anchor = list.get(0).getTick();

        for (Keyframe<CrowdJump> keyframe : list)
        {
            if (keyframe.getTick() > tick)
            {
                break;
            }

            anchor = keyframe.getTick();
        }

        return anchor;
    }

    private static float localTick(Replay replay, float filmTick)
    {
        int loop = replay.looping.get();

        if (loop <= 0)
        {
            return filmTick;
        }

        float wrapped = filmTick % loop;

        return wrapped < 0F ? wrapped + loop : wrapped;
    }

    public record Frame(int replayHash, float tick, float anchor, float amount, float rate,
                        boolean random)
    {
        public boolean participates(int memberIndex)
        {
            if (this.amount <= 0F)
            {
                return false;
            }

            if (this.amount >= 1F)
            {
                return true;
            }

            return randomFor(this.replayHash, memberIndex, CHOICE_SALT) < this.amount;
        }

        /**
         * How hard this member pushes off, as a multiple of a normal jump.
         */
        public double power(int memberIndex)
        {
            return this.random
                ? 0.88D + randomFor(this.replayHash, memberIndex, POWER_SALT) * 0.24D
                : 1D;
        }

        /**
         * How far off the ground this member is, for a crowd whose position a route already owns.
         */
        public double walkingHeight(int memberIndex)
        {
            if (!this.participates(memberIndex))
            {
                return 0D;
            }

            float since = this.tick - this.anchor;

            if (since < 0F)
            {
                return 0D;
            }

            double duration = WALKING_DURATION;
            double scale = this.random ? 0.8D + randomFor(this.replayHash, memberIndex, POWER_SALT) * 0.4D : 1D;

            double elapsed;

            if (this.rate <= 0F)
            {
                int stagger = this.random ? Math.floorMod(memberIndex * 7, 5) : 0;

                elapsed = since - stagger;
            }
            else
            {
                int period = Math.max(14, Math.round(14F + (1.0F - Math.min(1.0F, this.rate)) * 60F));
                int stagger = this.random ? Math.floorMod(memberIndex * 17, period) : 0;

                elapsed = Math.floorMod((long) Math.floor(since) + stagger, period);
            }

            if (elapsed < 0D || elapsed >= duration)
            {
                return 0D;
            }

            double wave = Math.sin(Math.PI * (elapsed / duration));

            return WALKING_HEIGHT * scale * wave * wave;
        }

        /** Whether this member should leave the ground on this tick. */
        public boolean jumps(int memberIndex)
        {
            if (!this.participates(memberIndex))
            {
                return false;
            }

            float since = this.tick - this.anchor;

            if (since < 0F)
            {
                return false;
            }

            if (this.rate <= 0F)
            {
                int stagger = this.random ? Math.floorMod(memberIndex * 7, 5) : 0;

                return (int) since == stagger;
            }

            int period = Math.max(14, Math.round(14F + (1.0F - Math.min(1.0F, this.rate)) * 60F));
            int stagger = this.random ? Math.floorMod(memberIndex * 17, period) : 0;
            long cycle = Math.floorMod((long) Math.floor(since) + stagger, period);

            return cycle == 0;
        }
    }

    private static double randomFor(int replayHash, int memberIndex, int salt)
    {
        long value = replayHash * 0x9E3779B97F4A7C15L;

        value ^= (long) memberIndex * 0xBF58476D1CE4E5B9L;
        value ^= (long) salt * 0x94D049BB133111EBL;
        value ^= value >>> 30;
        value *= 0xBF58476D1CE4E5B9L;
        value ^= value >>> 27;
        value *= 0x94D049BB133111EBL;
        value ^= value >>> 31;

        return (value >>> 11) * 0x1.0p-53;
    }
}
