#!/usr/bin/env python3
"""Lossy-compress the bundled resource packs in place.

Each zip under sources/resources/assets/eagler/resourcepacks/ is extracted,
its media is re-encoded with lossy compression, and the pack is re-zipped with
maximum deflate compression. File names, entry order, entry timestamps and
directory entries are preserved exactly, so the packs keep loading through
Minecraft.importBundledResourcePacks() and EaglerFolderResourcePack unchanged.

Lossy steps (formats stay Minecraft-compatible):
  * PNG textures -> pngquant (libimagequant) palette quantization, <= 256
    colours, Floyd-Steinberg dithering. Colormap/lightmap textures are data
    lookups, so they are quantized without dithering (--nofs). A texture is
    only replaced when pngquant meets the quality floor AND the result is
    smaller than the original.
  * OGG sounds -> ffmpeg libvorbis re-encode at -q:a 0 (~64 kb/s nominal,
    channels and sample rate preserved, -fflags +bitexact for deterministic
    output). A sound is only replaced when the re-encode is smaller and
    decodes cleanly.
  * Every other file (mcmeta, properties, txt, ...) is copied byte-for-byte.

This is a one-shot pipeline for the original packs: re-running it re-encodes
already-lossy audio again, so do not run it twice on the same packs.

Requires pngquant and ffmpeg on PATH (ffmpeg is also picked up from the
pip package imageio-ffmpeg when present). Pillow/numpy are not needed.

Usage:
    python3 scripts/compress_resource_packs.py                 # compress in place
    python3 scripts/compress_resource_packs.py --packs-dir DIR # work on a copy
    python3 scripts/compress_resource_packs.py --report r.json # save a JSON report

The original pack structure is pinned by tests/fixtures/resourcepacks/manifest.json
and checked offline by tests/test_resource_packs.py.
"""

import argparse
import json
from pathlib import Path
import shutil
import subprocess
import tempfile
import zipfile

ROOT = Path(__file__).resolve().parents[1]
DEFAULT_PACKS_DIR = ROOT / "sources" / "resources" / "assets" / "eagler" / "resourcepacks"

# Textures sampled as data (biome colour lookups, lightmap ramp): dithering
# would add noise to the sampled values, so quantize them without it.
DATA_TEXTURE_DIRS = ("/colormap/", "/lightmap/")


def find_tool(name):
    path = shutil.which(name)
    if path:
        return path
    if name == "ffmpeg":
        try:
            import imageio_ffmpeg
            return imageio_ffmpeg.get_ffmpeg_exe()
        except ImportError:
            pass
    raise SystemExit(f"error: {name} not found on PATH"
                     + (" (pip install imageio-ffmpeg)" if name == "ffmpeg" else ""))


def safe_extract(zf, dest):
    """Extract only regular entries below dest (no absolute paths, no '..')."""
    for info in zf.infolist():
        name = info.filename
        if name.startswith("/") or ".." in Path(name).parts:
            raise SystemExit(f"error: unsafe zip entry name: {name!r}")
    zf.extractall(dest)


def compress_png(pngquant, src, quality, speed):
    """Returns (replaced: bool, reason: str). Replaces src in place on success."""
    extra = ["--nofs"] if any(d in src.as_posix() for d in DATA_TEXTURE_DIRS) else []
    with tempfile.TemporaryDirectory() as tmp:
        out = Path(tmp) / "out.png"
        cmd = [pngquant, f"--quality={quality}", f"--speed={speed}", "--strip",
               "--skip-if-larger", "--force", *extra, "--output", str(out), str(src)]
        proc = subprocess.run(cmd, capture_output=True, text=True)
        if proc.returncode != 0:
            # pngquant exit codes: 99 = below quality floor, 98 = --skip-if-larger
            if proc.returncode == 99:
                return False, "quality floor"
            if proc.returncode == 98:
                return False, "not smaller"
            return False, f"pngquant exit {proc.returncode}"
        if not out.exists():
            return False, "not smaller"
        if out.stat().st_size >= src.stat().st_size:
            return False, "not smaller"
        shutil.copyfile(out, src)
        return True, "quantized"


def compress_ogg(ffmpeg, src, quality):
    """Returns (replaced: bool, reason: str). Replaces src in place on success."""
    with tempfile.TemporaryDirectory() as tmp:
        out = Path(tmp) / "out.ogg"
        cmd = [ffmpeg, "-hide_banner", "-loglevel", "error", "-y", "-i", str(src),
               "-map_metadata", "-1", "-vn", "-sn", "-dn",
               "-c:a", "libvorbis", "-q:a", str(quality),
               "-fflags", "+bitexact", str(out)]
        proc = subprocess.run(cmd, capture_output=True, text=True)
        if proc.returncode != 0 or not out.exists():
            return False, "encode failed"
        # The re-encode must decode cleanly before it can replace the original.
        check = subprocess.run([ffmpeg, "-hide_banner", "-loglevel", "error",
                                "-i", str(out), "-f", "null", "-"],
                               capture_output=True, text=True)
        if check.returncode != 0:
            return False, "decode check failed"
        if out.stat().st_size >= src.stat().st_size:
            return False, "not smaller"
        shutil.copyfile(out, src)
        return True, "re-encoded"


def repack(original_zip, workdir, dest):
    """Re-zip with deflate level 9, preserving entry order, times and attrs."""
    with zipfile.ZipFile(original_zip) as zin, \
            zipfile.ZipFile(dest, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=9) as zout:
        for info in zin.infolist():
            if info.is_dir():
                zout.writestr(info, b"")
                continue
            data = (workdir / info.filename).read_bytes()
            zi = zipfile.ZipInfo(info.filename, date_time=info.date_time)
            zi.external_attr = info.external_attr
            zi.create_system = info.create_system
            zi.internal_attr = info.internal_attr
            zout.writestr(zi, data, compress_type=zipfile.ZIP_DEFLATED, compresslevel=9)


def compress_pack(zip_path, pngquant, ffmpeg, args):
    before = zip_path.stat().st_size
    stats = {"png": {}, "ogg": {}}
    with tempfile.TemporaryDirectory() as tmp:
        workdir = Path(tmp) / "pack"
        workdir.mkdir()
        with zipfile.ZipFile(zip_path) as zf:
            safe_extract(zf, workdir)
        for path in sorted(workdir.rglob("*")):
            if not path.is_file():
                continue
            name = path.name
            if name.startswith("._"):  # macOS AppleDouble sidecar, not media
                continue
            if path.suffix.lower() == ".png":
                _, reason = compress_png(pngquant, path, args.png_quality, args.png_speed)
                stats["png"][reason] = stats["png"].get(reason, 0) + 1
            elif path.suffix.lower() == ".ogg":
                _, reason = compress_ogg(ffmpeg, path, args.vorbis_quality)
                stats["ogg"][reason] = stats["ogg"].get(reason, 0) + 1
        tmp_zip = Path(tmp) / "repacked.zip"
        repack(zip_path, workdir, tmp_zip)
        after = tmp_zip.stat().st_size
        if after < before:
            shutil.copyfile(tmp_zip, zip_path)
        else:
            after = before
    return {"before": before, "after": after, "stats": stats}


def main():
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--packs-dir", type=Path, default=DEFAULT_PACKS_DIR,
                    help="directory containing the resource pack zips")
    ap.add_argument("--png-quality", default="70-95",
                    help="pngquant quality floor-ceiling (default 70-95)")
    ap.add_argument("--png-speed", type=int, default=1,
                    help="pngquant speed/quality trade-off, 1 = best (default 1)")
    ap.add_argument("--vorbis-quality", type=float, default=0,
                    help="ffmpeg libvorbis -q:a value (default 0, ~64 kb/s)")
    ap.add_argument("--pngquant", default=None, help="path to the pngquant binary")
    ap.add_argument("--ffmpeg", default=None, help="path to the ffmpeg binary")
    ap.add_argument("--report", type=Path, default=None, help="write a JSON report here")
    args = ap.parse_args()

    pngquant = args.pngquant or find_tool("pngquant")
    ffmpeg = args.ffmpeg or find_tool("ffmpeg")

    packs = sorted(args.packs_dir.glob("*.zip"))
    if not packs:
        raise SystemExit(f"error: no zips found in {args.packs_dir}")

    report = {}
    total_before = total_after = 0
    for zip_path in packs:
        result = compress_pack(zip_path, pngquant, ffmpeg, args)
        report[zip_path.name] = result
        total_before += result["before"]
        total_after += result["after"]
        pct = 100.0 * (1 - result["after"] / result["before"])
        print(f"{zip_path.name}: {result['before']:,} -> {result['after']:,} bytes "
              f"(-{pct:.1f}%)  {json.dumps(result['stats'], sort_keys=True)}")
    pct = 100.0 * (1 - total_after / total_before)
    print(f"TOTAL: {total_before:,} -> {total_after:,} bytes (-{pct:.1f}%)")
    if args.report:
        args.report.write_text(json.dumps(report, indent=2, sort_keys=True) + "\n")
        print(f"report written to {args.report}")


if __name__ == "__main__":
    main()
