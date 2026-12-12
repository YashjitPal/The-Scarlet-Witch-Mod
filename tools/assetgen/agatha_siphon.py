"""Encode the supplied recording for the caster and for positional playback in Minecraft."""
import argparse
from pathlib import Path

import numpy as np
import soundfile as sf


def render(recording):
    audio, rate = sf.read(recording, always_2d=True)
    tail = min(len(audio), round(1.2 * rate))
    remaining = np.linspace(1, 0, tail)
    audio[-tail:] *= (remaining**2 * (3 - 2 * remaining))[:, None]
    folder = Path(__file__).resolve().parents[2] / "common/src/main/resources/assets/scarlet/sounds/agatha"
    folder.mkdir(parents=True, exist_ok=True)
    sf.write(folder / "siphon_stereo.ogg", audio, rate, subtype="VORBIS", compression_level=0.12)
    sf.write(folder / "siphon.ogg", audio.mean(axis=1), rate, subtype="VORBIS", compression_level=0.12)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("recording", type=Path)
    render(parser.parse_args().recording)
