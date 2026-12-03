"""Offline integrity checks for the bundled, lossy-compressed resource packs.

The three packs in sources/resources/assets/eagler/resourcepacks/ were extracted,
lossy-compressed (pngquant palette quantization for PNG textures, ffmpeg libvorbis
-q:a 0 for OGG sounds) and re-zipped by scripts/compress_resource_packs.py. These
tests pin the properties that keep the packs loadable and reviewable, without
needing Pillow, pngquant or ffmpeg:

* the zip file names still match the bundledPacks list in Minecraft.java;
* every entry of the original packs is still present (nothing added, removed or
  renamed), and non-media files are byte-identical;
* every PNG is structurally valid (signature, chunk CRCs, IEND) with unchanged
  dimensions, 1/2/4/8-bit depth and no interlacing - the formats the browser
  runtime (<img> + canvas) and the desktop runtime (ImageIO) both decode;
* every OGG has valid Ogg pages (capture pattern + page CRCs), a vorbis
  identification header with unchanged channel count and sample rate, and an
  end-of-stream page;
* every .mcmeta is valid JSON and each pack keeps a root pack.mcmeta/pack.png;
* each zip is smaller than the original it replaced.

tests/fixtures/resourcepacks/manifest.json records the original packs (entry
lists, PNG dimensions, OGG stream parameters, sha256 of non-media files, original
zip sizes) as they existed at commit 6618831 before compression, so the checks
compare against the pre-compression state rather than against themselves.
"""
import hashlib
import json
from pathlib import Path, PurePosixPath
import re
import struct
import unittest
import zipfile
import zlib

ROOT = Path(__file__).resolve().parents[1]
PACKS_DIR = ROOT / "sources" / "resources" / "assets" / "eagler" / "resourcepacks"
MANIFEST = json.loads((ROOT / "tests" / "fixtures" / "resourcepacks" / "manifest.json").read_text())
MINECRAFT_JAVA = ROOT / "sources" / "main" / "java" / "net" / "minecraft" / "client" / "Minecraft.java"

PNG_SIGNATURE = b"\x89PNG\r\n\x1a\n"


def ogg_crc_table():
    table = []
    for i in range(256):
        r = i << 24
        for _ in range(8):
            r = ((r << 1) ^ (0x04C11DB7 if r & 0x80000000 else 0)) & 0xFFFFFFFF
        table.append(r)
    return table


OGG_CRC_TABLE = ogg_crc_table()


def ogg_page_crc(page):
    """Ogg uses CRC-32/MPEG-2: poly 0x04C11DB7, init 0, no reflection, no xorout."""
    crc = 0
    for b in page:
        crc = ((crc << 8) & 0xFFFFFFFF) ^ OGG_CRC_TABLE[((crc >> 24) & 0xFF) ^ b]
    return crc


def walk_png(data):
    """Yields (chunk_type, chunk_data); validates signature, CRCs and framing."""
    assert data[:8] == PNG_SIGNATURE, "bad PNG signature"
    pos = 8
    seen_end = False
    while pos < len(data):
        assert pos + 12 <= len(data), "truncated PNG chunk header"
        length = struct.unpack(">I", data[pos:pos + 4])[0]
        ctype = data[pos + 4:pos + 8]
        end = pos + 12 + length
        assert end <= len(data), f"truncated PNG chunk {ctype!r}"
        payload = data[pos + 8:end - 4]
        stored_crc = struct.unpack(">I", data[end - 4:end])[0]
        assert zlib.crc32(ctype + payload) & 0xFFFFFFFF == stored_crc, f"bad CRC in {ctype!r}"
        yield ctype, payload
        pos = end
        if ctype == b"IEND":
            seen_end = True
            break
    assert seen_end, "missing IEND"
    assert pos == len(data), "trailing bytes after IEND"


def walk_ogg(data):
    """Yields (header_type, seg_table, body) per Ogg page; validates pattern and CRCs."""
    pos = 0
    pages = 0
    while pos < len(data):
        assert data[pos:pos + 4] == b"OggS", f"bad Ogg capture pattern at {pos}"
        assert pos + 27 <= len(data), "truncated Ogg page header"
        seg_count = data[pos + 26]
        assert pos + 27 + seg_count <= len(data), "truncated Ogg segment table"
        seg_table = data[pos + 27:pos + 27 + seg_count]
        body_len = sum(seg_table)
        end = pos + 27 + seg_count + body_len
        assert end <= len(data), "truncated Ogg page body"
        page = bytearray(data[pos:end])
        stored_crc = struct.unpack("<I", page[22:26])[0]
        page[22:26] = b"\x00\x00\x00\x00"
        assert ogg_page_crc(page) == stored_crc, f"bad Ogg page CRC at {pos}"
        yield data[pos + 5], seg_table, bytes(page[27 + seg_count:end])
        pos = end
        pages += 1
    assert pages > 0, "no Ogg pages"


def ogg_packets(data):
    """Reconstructs Ogg packets (a lacing value < 255 ends a packet, packets may
    span pages); yields (packet_bytes, is_last_page_of_packet)."""
    buf = bytearray()
    for htype, seg_table, body in walk_ogg(data):
        pos = 0
        for lace in seg_table:
            buf.extend(body[pos:pos + lace])
            pos += lace
            if lace < 255:
                yield bytes(buf), bool(htype & 0x04)
                buf.clear()
    assert not buf, "unterminated Ogg packet at end of stream"


class BundledResourcePackTests(unittest.TestCase):
    def test_pack_filenames_match_minecraft_java(self):
        java = MINECRAFT_JAVA.read_text()
        match = re.search(r"String\[\] bundledPacks = new String\[\] \{(.*?)\};", java, re.S)
        self.assertIsNotNone(match, "bundledPacks array not found in Minecraft.java")
        referenced = set(re.findall(r'"([^"]+\.zip)"', match.group(1)))
        on_disk = {p.name for p in PACKS_DIR.glob("*.zip")}
        self.assertEqual(on_disk, referenced)
        self.assertEqual(set(MANIFEST.keys()), referenced)

    def test_packs_are_smaller_than_originals(self):
        for name, entry in MANIFEST.items():
            with self.subTest(pack=name):
                size = (PACKS_DIR / name).stat().st_size
                self.assertLess(size, entry["original_size"],
                                f"{name} is not smaller than the original pack")

    def test_entry_sets_and_counts_match_originals(self):
        for name, entry in MANIFEST.items():
            with self.subTest(pack=name), zipfile.ZipFile(PACKS_DIR / name) as z:
                self.assertIsNone(z.testzip(), f"{name} has a failing CRC check")
                infos = z.infolist()
                self.assertEqual(len(infos), entry["entries"])
                self.assertEqual(sum(1 for i in infos if i.is_dir()), entry["directories"])
                files = {i.filename for i in infos if not i.is_dir()}
                expected = set(entry["png"]) | set(entry["ogg"]) | set(entry["other"])
                self.assertEqual(files, expected)

    def test_png_structure_and_dimensions(self):
        for name, entry in MANIFEST.items():
            with zipfile.ZipFile(PACKS_DIR / name) as z:
                for path, dims in entry["png"].items():
                    with self.subTest(pack=name, png=path):
                        data = z.read(path)
                        ihdr = None
                        chunks = {}
                        for ctype, payload in walk_png(data):
                            chunks[ctype] = chunks.get(ctype, 0) + 1
                            if ctype == b"IHDR":
                                ihdr = struct.unpack(">IIBBBBB", payload)
                        self.assertIsNotNone(ihdr, "missing IHDR")
                        width, height, depth, ctype, comp, filt, interlace = ihdr
                        self.assertEqual([width, height], dims, "dimensions changed")
                        self.assertIn(depth, (1, 2, 4, 8), "unexpected bit depth")
                        self.assertIn(ctype, (0, 2, 3, 4, 6), "unexpected color type")
                        self.assertEqual(interlace, 0, "interlaced PNG")
                        self.assertIn(b"IDAT", chunks, "missing IDAT")
                        if ctype == 3:
                            self.assertIn(b"PLTE", chunks, "palette PNG missing PLTE")
                        if b"tRNS" in chunks and ctype == 3:
                            trns = next(p for t, p in walk_png(data) if t == b"tRNS")
                            plte = next(p for t, p in walk_png(data) if t == b"PLTE")
                            self.assertLessEqual(len(trns), len(plte) // 3)

    def test_ogg_structure_and_stream_params(self):
        for name, entry in MANIFEST.items():
            with zipfile.ZipFile(PACKS_DIR / name) as z:
                for path, params in entry["ogg"].items():
                    with self.subTest(pack=name, ogg=path):
                        data = z.read(path)
                        packets = list(ogg_packets(data))
                        self.assertGreaterEqual(len(packets), 3, "missing vorbis headers")
                        ident, comment, setup = (p for p, _ in packets[:3])
                        self.assertEqual(ident[:7], b"\x01vorbis")
                        self.assertEqual(comment[:7], b"\x03vorbis")
                        self.assertEqual(setup[:7], b"\x05vorbis")
                        version, channels, rate = struct.unpack("<IBI", ident[7:16])
                        self.assertEqual(version, 0)
                        self.assertEqual([channels, rate], params,
                                         "channel count or sample rate changed")
                        self.assertTrue(packets[-1][1], "missing end-of-stream page")

    def test_non_media_files_are_byte_identical(self):
        for name, entry in MANIFEST.items():
            with zipfile.ZipFile(PACKS_DIR / name) as z:
                for path, digest in entry["other"].items():
                    with self.subTest(pack=name, file=path):
                        self.assertEqual(hashlib.sha256(z.read(path)).hexdigest(), digest,
                                         "non-media file was modified")

    def test_mcmeta_files_are_valid_json(self):
        for name in MANIFEST:
            with zipfile.ZipFile(PACKS_DIR / name) as z:
                for path in z.namelist():
                    if not path.endswith(".mcmeta"):
                        continue
                    with self.subTest(pack=name, mcmeta=path):
                        text = z.read(path).decode("utf-8")
                        if path != "pack.mcmeta":
                            # The original Retro pack ships animation mcmeta with
                            # trailing commas; Minecraft parses mcmeta with Gson in
                            # lenient mode, which accepts them. The files are pinned
                            # byte-identical above, so tolerate the same syntax here.
                            text = re.sub(r",\s*([}\]])", r"\1", text)
                        meta = json.loads(text)
                        self.assertIsInstance(meta, dict)
                pack_meta = json.loads(z.read("pack.mcmeta").decode("utf-8"))
                self.assertIsInstance(pack_meta["pack"]["pack_format"], int)
                self.assertIn("pack.png", z.namelist())


if __name__ == "__main__":
    unittest.main()
