"""把 .i18n/*.json 里的"英文原文 → 中文"映射精确应用到 Kotlin 源码。

安全策略：
- 只替换以完整字符串字面量形式出现的 `"<en>"`（前后引号必须紧邻），因此不会误伤
  "Root" 作为 "Root Now" 前缀出现的情况。
- 若匹配位置的前一个字符是反斜杠（被转义），跳过。
- 默认 dry-run，只报告；加 --apply 才写文件。
"""

import json
import sys
from pathlib import Path

ROOT = Path(r"D:\DSH\eventhorizon")
I18N = ROOT / ".i18n"
SRC = ROOT / "app" / "src" / "main" / "java" / "com" / "veygax" / "eventhorizon"


def locate(rel: str) -> Path:
    p = ROOT / rel
    if p.exists():
        return p
    name = Path(rel).name
    hits = list(SRC.rglob(name))
    if len(hits) != 1:
        raise SystemExit(f"无法唯一定位 {rel}: {hits}")
    return hits[0]


def main() -> None:
    apply = "--apply" in sys.argv
    total, files_touched = 0, 0
    problems, missing = [], []

    for jf in sorted(I18N.glob("*.json")):
        data = json.loads(jf.read_text(encoding="utf-8"))
        pairs = data.get("replacements") or []
        if not pairs:
            continue
        path = locate(data.get("file", jf.stem))
        raw = path.read_bytes()
        text = raw.decode("utf-8")
        crlf = b"\r\n" in raw
        changed = 0

        for pair in pairs:
            en, zh = pair.get("en"), pair.get("zh")
            if not en or not zh or en == zh:
                continue
            # 允许译文中出现与原文数量相同的引号（例如 ${if (x) "a" else "b"} 模板内层字符串）
            def bare_quotes(s: str) -> int:
                return sum(1 for i, ch in enumerate(s) if ch == '"' and (i == 0 or s[i - 1] != "\\"))

            if bare_quotes(zh) > bare_quotes(en):
                problems.append(f"{path.name}: 译文含多余未转义双引号 {en!r} -> {zh!r}")
                continue
            needle = f'"{en}"'
            pos, hits = 0, 0
            while True:
                idx = text.find(needle, pos)
                if idx == -1:
                    break
                if idx > 0 and text[idx - 1] == "\\":
                    pos = idx + 1
                    continue
                text = text[:idx] + f'"{zh}"' + text[idx + len(needle):]
                hits += 1
                pos = idx + len(zh) + 2
            if hits == 0:
                missing.append(f"{path.name}: 未找到 {en!r}")
            else:
                changed += hits

        if changed:
            files_touched += 1
            total += changed
            print(f"{path.name:<32} {changed:>4} 处")
            if apply:
                out = text.replace("\r\n", "\n").replace("\n", "\r\n") if crlf else text
                path.write_bytes(out.encode("utf-8"))

    print(f"\n合计: {total} 处 / {files_touched} 个文件")
    if missing:
        print("\n未命中（需人工确认）:")
        for m in missing:
            print("  " + m)
    if problems:
        print("\n问题:")
        for p in problems:
            print("  " + p)
    if not apply:
        print("\n[dry-run] 未写入。加 --apply 应用。")


if __name__ == "__main__":
    main()
