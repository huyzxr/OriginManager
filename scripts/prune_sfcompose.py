#!/usr/bin/env python3
"""Thu gọn kho assets/glasmio/sfcompose trong APK: chỉ giữ các SF Symbols thực sự được app và Glasmio sử dụng."""

import glob
import gzip
import io
import json
import os
import re
import sys
import zipfile
from pathlib import Path

INDEX_PATH = "symbols/index.json"
SELECTION_PATH = "symbols/resource-selection.json.sfgz"
SF_PREFIX = "assets/glasmio/sfcompose/"
SHARD_SIZE = 1024 * 1024
LITERAL_RE = re.compile(rb'"([a-z0-9][a-z0-9.]*)"')

# Danh sách dự phòng các SF Symbol nội bộ của Glasmio controls (trường hợp không tìm thấy AAR trong Gradle cache)
GLASMIO_CORE_FALLBACK = {
    "arrow.backward", "arrow.clockwise", "arrow.counterclockwise", "arrow.down",
    "arrow.down.circle", "arrow.down.circle.fill", "arrow.forward", "arrow.left",
    "arrow.right", "arrow.up", "arrow.up.arrow.down", "arrow.uturn.backward",
    "backward.fill", "checkmark", "chevron.backward", "chevron.down", "chevron.forward",
    "chevron.left", "chevron.right", "chevron.up", "chevron.up.chevron.down", "clock",
    "clock.fill", "doc.on.doc", "document.on.clipboard", "document.on.document",
    "dot.radiowaves.left.and.right", "ellipsis", "exclamationmark.triangle",
    "exclamationmark.triangle.fill", "eyedropper", "forward.fill", "gear", "gearshape",
    "globe", "heart", "house", "house.fill", "icloud", "icloud.fill", "info.circle",
    "info.circle.fill", "line.3.horizontal", "magnifyingglass", "mic", "minus",
    "music.house", "music.house.fill", "music.note", "music.note.list",
    "music.note.square.stack.fill", "pause.fill", "person.fill", "play.fill", "plus",
    "progress.indicator", "radio.fill", "safari", "safari.fill", "scissors",
    "sidebar.left", "sparkles", "speaker.slash.fill", "speaker.wave.1.fill",
    "speaker.wave.2.fill", "speaker.wave.3.fill", "square.3.layers.3d",
    "square.and.arrow.up", "square.stack", "square.stack.fill", "star", "star.fill",
    "trash", "waveform", "xmark", "xmark.circle", "xmark.circle.fill",
}


def collect_source_literals(src_root: Path) -> set[str]:
    found = set()
    for p in src_root.rglob("*"):
        if p.suffix not in (".kt", ".java", ".xml") or not p.is_file():
            continue
        data = p.read_bytes()
        for m in LITERAL_RE.findall(data):
            found.add(m.decode("ascii"))
    return found


def collect_glasmio_aar_symbols(valid_names: set[str]) -> set[str]:
    """Đọc UTF-8 constant pool từ các AAR Glasmio (loại trừ SfSymbolCatalog chứa cả 7.151 tên)."""
    found = set(GLASMIO_CORE_FALLBACK)
    gradle_home = Path(os.environ.get("GRADLE_USER_HOME", str(Path.home() / ".gradle")))
    aars = glob.glob(str(gradle_home / "caches" / "**" / "glasmio-*.aar"), recursive=True)
    for aar in aars:
        try:
            with zipfile.ZipFile(aar) as z:
                if "classes.jar" not in z.namelist():
                    continue
                with zipfile.ZipFile(io.BytesIO(z.read("classes.jar"))) as jz:
                    for cn in jz.namelist():
                        if not cn.endswith(".class") or "SfSymbolCatalog" in cn:
                            continue
                        raw = jz.read(cn)
                        if len(raw) < 10:
                            continue
                        cp_count = int.from_bytes(raw[8:10], "big")
                        pos = 10
                        i = 1
                        while i < cp_count and pos < len(raw):
                            tag = raw[pos]
                            pos += 1
                            if tag == 1:  # CONSTANT_Utf8
                                ln = int.from_bytes(raw[pos : pos + 2], "big")
                                pos += 2
                                s = raw[pos : pos + ln].decode("utf-8", errors="ignore")
                                pos += ln
                                if s in valid_names:
                                    found.add(s)
                            elif tag in (3, 4, 9, 10, 11, 12, 17, 18):
                                pos += 4
                            elif tag in (5, 6):
                                pos += 8
                                i += 1
                            elif tag in (7, 8, 16, 19, 20):
                                pos += 2
                            elif tag == 15:
                                pos += 3
                            else:
                                break
                            i += 1
        except Exception:
            continue
    return found


def gz(data: bytes) -> bytes:
    return gzip.compress(data, compresslevel=6, mtime=0)


def encode_json(obj) -> bytes:
    return gz(json.dumps(obj, separators=(",", ":"), ensure_ascii=False).encode("utf-8"))


def prune_apk(in_apk: Path, out_apk: Path, src_root: Path) -> None:
    with zipfile.ZipFile(in_apk, "r") as zin:
        # 1. Đọc bảng names.sfc và index.sfc hiện có trong APK
        names_raw = gzip.decompress(zin.read(SF_PREFIX + "names.sfc")).decode("utf-8")
        names_map: dict[str, str] = {}
        for line in names_raw.splitlines():
            if not line:
                continue
            if "\t" in line:
                alias, target = line.split("\t", 1)
                names_map[alias] = target
            else:
                names_map[line] = line

        idx_lines = gzip.decompress(zin.read(SF_PREFIX + "index.sfc")).decode("utf-8").splitlines()
        assert idx_lines[0] == "GSFC1", f"Unsupported index header: {idx_lines[0]}"
        records: dict[str, tuple[int, int, int]] = {}
        for line in idx_lines[1:]:
            path, shard, offset, length = line.split("\t", 3)
            records[path] = (int(shard), int(offset), int(length))

        shard_cache: dict[int, bytes] = {}

        def read_payload(path: str) -> bytes:
            sh, off, ln = records[path]
            if sh not in shard_cache:
                shard_cache[sh] = zin.read(f"{SF_PREFIX}{sh}.sfc")
            return shard_cache[sh][off : off + ln]

        catalog = json.loads(gzip.decompress(read_payload(INDEX_PATH)))
        selection = json.loads(gzip.decompress(read_payload(SELECTION_PATH)))
        rtl_map: dict[str, str] = selection.get("rightToLeftNames", {})

        # 2. Tổng hợp các SF Symbol thực sự sử dụng trong OriginManager + Glasmio controls
        valid_names = set(names_map.keys())
        used_raw = collect_source_literals(src_root) | collect_glasmio_aar_symbols(valid_names)

        selected_canon: set[str] = set()
        for name in used_raw:
            target = names_map.get(name)
            if target and f"symbols/{target}.json" in records:
                selected_canon.add(target)

        # Kéo theo biến thể RTL nếu có
        extra_rtl = set()
        for c in list(selected_canon):
            rtl = rtl_map.get(c)
            if rtl and f"symbols/{rtl}.json" in records:
                extra_rtl.add(rtl)
        selected_canon |= extra_rtl
        selected_sorted = sorted(selected_canon)

        # 3. Thu thập toàn bộ payload (symbols/*.json + variants + fill-images)
        kept_payloads: dict[str, bytes] = {}
        for p in records:
            if p.startswith("symbols/fill-images/"):
                kept_payloads[p] = read_payload(p)

        for canon in selected_sorted:
            sym_path = f"symbols/{canon}.json"
            raw_gz = read_payload(sym_path)
            kept_payloads[sym_path] = raw_gz
            doc = json.loads(gzip.decompress(raw_gz))
            for v in doc.get("systemVariants") or []:
                asset = v.get("asset")
                if not asset:
                    continue
                cand = asset if asset in records else f"symbols/{asset}"
                if cand in records and cand not in kept_payloads:
                    kept_payloads[cand] = read_payload(cand)

        # 4. Cập nhật index.json và resource-selection.json.sfgz
        catalog["symbols"] = selected_sorted
        selection["flippableVariants"] = sorted(
            x for x in selection.get("flippableVariants", []) if x in selected_canon
        )
        selection["rightToLeftNames"] = {
            k: v for k, v in sorted(rtl_map.items()) if k in selected_canon and v in selected_canon
        }
        kept_payloads[INDEX_PATH] = encode_json(catalog)
        kept_payloads[SELECTION_PATH] = encode_json(selection)

        # 5. Đóng gói lại các shard (<= 1 MiB / shard) + index.sfc + names.sfc
        out_shards: list[bytes] = []
        buf = bytearray()
        new_records: list[str] = []
        shard_num = 0
        for path in sorted(kept_payloads.keys()):
            data = kept_payloads[path]
            assert 0 < len(data) <= SHARD_SIZE, f"Payload out of bounds: {path}"
            if len(buf) + len(data) > SHARD_SIZE:
                out_shards.append(bytes(buf))
                buf.clear()
                shard_num += 1
            new_records.append(f"{path}\t{shard_num}\t{len(buf)}\t{len(data)}")
            buf.extend(data)
        if buf:
            out_shards.append(bytes(buf))

        new_index_sfc = gz(("GSFC1\n" + "\n".join(new_records)).encode("utf-8"))
        new_names_lines = [
            k if k == v else f"{k}\t{v}"
            for k, v in sorted(names_map.items())
            if v in selected_canon
        ]
        new_names_sfc = gz("\n".join(new_names_lines).encode("utf-8"))

        orig_sfc_compress = zin.getinfo(SF_PREFIX + "0.sfc").compress_type

        # 6. Ghi sang APK mới (bỏ chữ ký META-INF cũ, nén classes.dex, căn lề chuẩn Android 15/16:
        #    .so STORED = 16384 bytes (16 KB), mọi file STORED khác như resources.arsc = 4 bytes)
        def write_aligned(zout: zipfile.ZipFile, zi: zipfile.ZipInfo, data: bytes, ct: int) -> None:
            if ct == zipfile.ZIP_STORED:
                align = 16384 if zi.filename.endswith(".so") else 4
                # Tính vị trí hiện tại trong file output
                zout.fp.flush()
                pos = zout.fp.tell()
                fn_len = len(zi.filename.encode("utf-8"))
                base = pos + 30 + fn_len
                pad = (align - (base % align)) % align
                zi.extra = b"\x00" * pad
            zout.writestr(zi, data, compress_type=ct, compresslevel=9 if ct == zipfile.ZIP_DEFLATED else None)

        with zipfile.ZipFile(out_apk, "w") as zout:
            for info in zin.infolist():
                fn = info.filename
                if fn.startswith("META-INF/") and (
                    fn.endswith(".SF") or fn.endswith(".RSA") or fn.endswith(".DSA")
                    or fn.endswith(".EC") or fn == "META-INF/MANIFEST.MF"
                ):
                    continue
                if fn.startswith(SF_PREFIX):
                    continue
                zi = zipfile.ZipInfo(fn, date_time=info.date_time)
                ct = zipfile.ZIP_DEFLATED if fn.endswith(".dex") else info.compress_type
                zi.compress_type = ct
                zi.external_attr = info.external_attr
                write_aligned(zout, zi, zin.read(fn), ct)

            for i, shard_bytes in enumerate(out_shards):
                zi = zipfile.ZipInfo(f"{SF_PREFIX}{i}.sfc", date_time=(1981, 1, 1, 1, 1, 0))
                write_aligned(zout, zi, shard_bytes, orig_sfc_compress)
            for name, payload in (("index.sfc", new_index_sfc), ("names.sfc", new_names_sfc)):
                zi = zipfile.ZipInfo(f"{SF_PREFIX}{name}", date_time=(1981, 1, 1, 1, 1, 0))
                write_aligned(zout, zi, payload, orig_sfc_compress)

    # 7. Tự kiểm chứng alignment + đọc lại SFCompose giống hệt GlasmioSfComposeAssets.kt
    with open(out_apk, "rb") as raw_fp, zipfile.ZipFile(out_apk, "r") as zchk:
        for info in zchk.infolist():
            if info.compress_type == zipfile.ZIP_STORED:
                raw_fp.seek(info.header_offset + 26)
                fn_len = int.from_bytes(raw_fp.read(2), "little")
                ex_len = int.from_bytes(raw_fp.read(2), "little")
                data_off = info.header_offset + 30 + fn_len + ex_len
                req = 16384 if info.filename.endswith(".so") else 4
                assert data_off % req == 0, f"Misaligned {info.filename}: offset={data_off} not %{req}"
        chk_idx = gzip.decompress(zchk.read(SF_PREFIX + "index.sfc")).decode("utf-8").splitlines()
        assert chk_idx[0] == "GSFC1"
        chk_slices = {p: (int(s), int(o), int(l)) for p, s, o, l in (ln.split("\t") for ln in chk_idx[1:])}
        chk_names = {}
        for ln in gzip.decompress(zchk.read(SF_PREFIX + "names.sfc")).decode("utf-8").splitlines():
            if "\t" in ln:
                a, b = ln.split("\t", 1)
                chk_names[a] = b
            else:
                chk_names[ln] = ln
        for sym in selected_sorted:
            s, o, l = chk_slices[f"symbols/{sym}.json"]
            blob = zchk.read(f"{SF_PREFIX}{s}.sfc")[o : o + l]
            doc = json.loads(gzip.decompress(blob))
            assert doc.get("name") == sym, f"Corrupted symbol {sym}"
        # Xác nhận alias quan trọng như battery.100 vẫn resolve được
        assert "battery.100" in chk_names, "Missing alias battery.100"
        assert f"symbols/{chk_names['battery.100']}.json" in chk_slices

    sf_total = sum(len(s) for s in out_shards) + len(new_index_sfc) + len(new_names_sfc)
    print(
        f"Pruned SFCompose: {len(selected_sorted)} symbols "
        f"({len(new_names_lines)} names/aliases, {len(out_shards)} shard(s), "
        f"{sf_total / 1024:.1f} KB) -> {out_apk} ({out_apk.stat().st_size / (1024*1024):.2f} MB)"
    )


if __name__ == "__main__":
    if len(sys.argv) != 4:
        print(f"Usage: {sys.argv[0]} <in.apk> <out_unsigned.apk> <src_dir>", file=sys.stderr)
        sys.exit(2)
    prune_apk(Path(sys.argv[1]), Path(sys.argv[2]), Path(sys.argv[3]))
