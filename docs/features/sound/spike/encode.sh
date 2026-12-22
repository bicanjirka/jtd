#!/bin/sh
# From docs/features/sound: sh spike/encode.sh. Makes the Vorbis and FLAC files of the decoding trial, and ffmpeg's own
# decoding of each Vorbis file, to tell the codec's loss from the Java decoder's faults.
out=audition/spike/encoded
mkdir -p $out
for wav in $(cd audition/set1 && ls M1/r1/mus.ridge.*.wav) M2/r1/mus.twins.base.wav E1/r1/boss.twin.falls.wav E2/r1/ui.build.1.wav \
           E2/r1/tw.burst.splash.1.wav E2/r1/tw.mortar.blast.1.wav; do
    from=audition/set1/$wav
    name=$(basename "$wav" .wav)
    cp "$from" "$out/$name.wav"
    ffmpeg -v error -y -i "$from" -map_metadata -1 -c:a libvorbis -q:a 5 "$out/$name.ogg"
    ffmpeg -v error -y -i "$from" -map_metadata -1 -c:a flac "$out/$name.flac"
    ffmpeg -v error -y -i "$out/$name.ogg" -c:a pcm_s16le "$out/$name.reference.wav"
done
