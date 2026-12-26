# Synthesizes an original three-chime steam whistle: a short blast, then a long one.
import numpy as np, sys
from scipy.io import wavfile
from scipy.signal import butter, sosfilt

sr = 44100
rng = np.random.default_rng(7)
chord = [349.2, 440.0, 523.3]  # F major chime

def blast(dur):
    t = np.arange(int(sr * dur)) / sr
    bend = 1 - 0.035 * np.exp(-t / 0.08)            # pitch rises into tune as steam builds
    vib = 1 + 0.003 * np.sin(2 * np.pi * 5.2 * t)    # slight waver
    tone = np.zeros_like(t)
    for i, f in enumerate(chord):
        phase = 2 * np.pi * np.cumsum(f * bend * vib) / sr
        tone += (1.0, 0.85, 0.7)[i] * (np.sin(phase) + 0.35 * np.sin(2 * phase) + 0.12 * np.sin(3 * phase))
    # breathy steam: band-passed noise around the chord
    noise = sosfilt(butter(2, [300, 2400], btype="band", fs=sr, output="sos"), rng.standard_normal(len(t)))
    noise /= np.max(np.abs(noise))
    hiss = sosfilt(butter(2, 3000, btype="high", fs=sr, output="sos"), rng.standard_normal(len(t)))
    hiss /= np.max(np.abs(hiss))
    sig = tone / 3 + 0.18 * noise + 0.04 * hiss
    att, rel = 0.12, 0.35
    env = np.minimum(1, t / att) * np.clip((dur - t) / rel, 0, 1) ** 1.5
    return sig * env

gap = np.zeros(int(sr * 0.14))
out = np.concatenate([blast(0.55), gap, blast(1.45)])
out = sosfilt(butter(2, 5000, fs=sr, output="sos"), out)   # warm it up
out = out / np.max(np.abs(out)) * 0.8
wavfile.write(sys.argv[1], sr, (out * 32767).astype(np.int16))
