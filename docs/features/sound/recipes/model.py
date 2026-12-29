"""What a recipe asks of the local model, for L1/local_model.py: a shot, a loop, and what is laid into either."""
import math


def shot(id, prompt, most, *, heard, level, rendered, reach=0.05, fade=0.4, channels=1, **more):
    """At most `most` seconds, from the start of the render's loudest event: where it last lay 30 dB under its loudest, `reach`
    seconds before that at the most. The last `fade` of the length, as a share, fades out. `rendered` is the length asked of
    the model, in whole seconds: asked for a broken second under 2 s it often gave waves 5 to 30 times over full scale.
    `prompt` may be a list, one for each take; `seeds` has a seed for each. Of the further values:
    `slow` plays the render that many times slower, and so lower; `unlined` takes the decoder's steady lines out of it;
    `drive` rounds the highest crests by that many dB, for a sound the ceiling would hold down;
    `ride` moves the level of the render, or of a part, for one event too many: a list of (seconds, dB) for each take;
    `swell` draws the render, or a part, along a curve of its own: (seconds to even it within, the most dB to raise it by, [(seconds, dB), ...]);
    `pitched` moves each take by so many semitones, its length with it; `dipped` is (Hz, Q, dB), a band made quieter;
    `parts` are further renders laid in; `of` names the id whose renders in raw/ are taken;
    `added` lays a layer of the kernel's over each take's start, `over` dB against it;
    `order` is "sequence" where the game plays the takes in their order;
    `version` names the one direction in which a second sound of the same id differs."""
    return dict(id=id, prompt=prompt, most=most, heard=heard, level=level, rendered=rendered, reach=reach, fade=fade,
                channels=channels, **more)


def part(name, prompt, most, *, at, over, rendered, seeds, reach=0.05, fade=0.4, **more):
    """A further render laid into a shot's takes, for what one prompt does not give together: cut like a shot, `at` seconds after the
    take's start, `over` dB against the shot's own render by their loudest 200 ms (or a value for each take). `seeds` has a seed for
    each take."""
    return dict(name=name, prompt=prompt, most=most, at=at, over=over, rendered=rendered, seeds=seeds, reach=reach, fade=fade, **more)


def loop(id, prompt, seconds, *, heard, level, cross, channels=1, **more):
    """`seconds` long; `cross` seconds more fade out over its start. The render's first and last second are left out.
    `below`, `unlined`, `slow`, `drive` and `version` are a shot's; `above` takes out what lies under it; `parts` are further beds.
    `tamed` is (seconds, dB): no moment of that length stays more than so far over the loop's mean, so that no single event is
    heard to come round. `turned` begins a bed so many seconds into its round: a render that thins out toward its end is filled
    by another that does so elsewhere. `apart` is (events, dB): in place of the render as it runs, that many of its own loudest
    events, one after another round the loop and no longer on top of each other, the faintest so far under the loudest.
    `rendered` names the length of a render that raw/ already holds, where the loop would ask for another."""
    asked = more.pop("rendered", None) or lasting(seconds, cross, more)
    return dict(id=id, prompt=prompt, loop=seconds, heard=heard, level=level, rendered=asked, cross=cross, channels=channels, **more)


def bed(name, prompt, seconds, *, over, cross, seeds, **more):
    """A further render laid under a loop's takes for as long as the loop lasts and wrapped as the loop is, `over` dB against the
    loop's own render by their integrated loudness."""
    asked = more.pop("rendered", None) or lasting(seconds, cross, more)
    return dict(name=name, prompt=prompt, loop=seconds, over=over, cross=cross, seeds=seeds, rendered=asked, **more)


def lasting(seconds, cross, more):
    """The whole seconds to ask of the model for a loop, which may then be played slower."""
    return math.ceil(round((seconds + cross + 2) / more.get("slow", 1), 6))
