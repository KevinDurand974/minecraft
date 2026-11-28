"""Draft-only orbital animation. Requires an existing ffmpeg installation; never builds the mod."""
from pathlib import Path
import shutil
import subprocess
import sys

HERE = Path(__file__).resolve().parent
ffmpeg = shutil.which("ffmpeg")
if not ffmpeg:
    raise SystemExit("ffmpeg is required to assemble the preview GIF.")
frames = HERE / ".art-preview-frames"
frames.mkdir(exist_ok=True)
for index in range(24):
    subprocess.run([sys.executable, str(HERE / "preview_resources.py"), "--protection",
                    "--angle", str(55+index*15), "--output", str(frames / f"frame-{index:02d}.png")],
                   check=True, capture_output=True, text=True)
# Refresh the still image with the same draft design.
shutil.copyfile(frames / "frame-00.png", HERE / "protection-preview.png")
output = HERE / "protection-preview.gif"
subprocess.run([ffmpeg, "-y", "-v", "error", "-framerate", "6", "-i", str(frames / "frame-%02d.png"),
                "-filter_complex", "split[a][b];[a]palettegen[p];[b][p]paletteuse=dither=bayer:bayer_scale=3",
                "-loop", "0", str(output)], check=True)
print(f"Preview only: 24 frames, two orbiting shields, {output}")
