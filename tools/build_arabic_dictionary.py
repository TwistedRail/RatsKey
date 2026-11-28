#!/usr/bin/env python3
"""Build the RatsKey Arabic dictionary from pinned news and subtitle lists."""
import argparse
import hashlib
import re
import unicodedata
import urllib.request
from collections import Counter
from fractions import Fraction
from pathlib import Path
from xml.etree import ElementTree

PROJECT = Path(__file__).resolve().parents[1]
RES = PROJECT / "app/src/main/res"
NEWS = (
    "https://raw.githubusercontent.com/Luraty/language-packs/"
    "484cbaa9f9000b6948ab0d7c6b29a65918cd3b86/languages/ar/out/frequency.txt",
    "756156e0e1b518048bb887688a09509f020ca56d1fb13ef192db350748ae797d",
)
SUBTITLES = (
    "https://raw.githubusercontent.com/hermitdave/FrequencyWords/"
    "525f9b560de45753a5ea01069454e72e9aa541c6/content/2018/ar/ar_50k.txt",
    "bbe98b4b92902b392bdefa2e555a108fdb42a5dd79d261674be5ab666229e19f",
)
LETTERS = frozenset("ءآأؤإئابتثجحخدذرزسشصضطظعغفقكلمنهويىة")
HARAKAT = re.compile("[\u0640\u064b-\u0652\u0670]")


def read_source(source, directory):
    url, expected = source
    if directory:
        data = (directory / url.rsplit("/", 1)[-1]).read_bytes()
    else:
        with urllib.request.urlopen(url, timeout=60) as response:
            data = response.read()
    if hashlib.sha256(data).hexdigest() != expected:
        raise ValueError(f"Unexpected input checksum for {url}")
    return data.decode("utf-8").splitlines()


def normalize(token):
    word = HARAKAT.sub("", unicodedata.normalize("NFKC", token))
    if 0 < len(word) < 32 and set(word) <= LETTERS and (len(word) > 1 or word == "و"):
        return word
    return None


def build(news, subtitles):
    # Keep the first occurrence of news lemmas after spelling normalization.
    news_order = dict.fromkeys(word for token in news if (word := normalize(token)))
    counts = Counter()
    for line in subtitles:
        token, count = line.rsplit(" ", 1)
        if word := normalize(token):
            counts[word] += int(count)
    subtitle_order = sorted(counts, key=lambda word: (-counts[word], word))
    # Reciprocal-rank fusion preserves each corpus's scale-independent order.
    scores = Counter()
    for ranking in (news_order, subtitle_order):
        for rank, word in enumerate(ranking, start=1):
            scores[word] += Fraction(1, 60 + rank)
    return sorted(scores, key=lambda word: (-scores[word], word))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--source-dir", type=Path, help="read both pinned files locally")
    parser.add_argument("--check", action="store_true", help="verify existing output")
    args = parser.parse_args()
    words = build(read_source(NEWS, args.source_dir), read_source(SUBTITLES, args.source_dir))
    data = "\n".join(words) + "\n"
    config = RES / "xml/keyboard_ar.xml"
    config_text = config.read_text(encoding="utf-8")
    keyboard = ElementTree.fromstring(config_text).find("keyboard")
    mapping = keyboard.find("map")
    offset = int(mapping.get("offset"))
    tokens = mapping.get("chars")
    for char in LETTERS:
        index = ord(char) - offset
        if not (0 <= index < len(tokens) and 0 < ord(tokens[index]) < 128 and tokens[index] != "_"):
            raise ValueError(f"Missing trace token for {char}")
    # Accepted Arabic letters are BMP characters, so len(data) is the Java char count.
    path = RES / "raw/ar_frequency.dic"
    if args.check:
        if path.read_bytes() != data.encode() or int(keyboard.get("length")) != len(words) or int(keyboard.get("size")) != len(data):
            raise SystemExit("Dictionary or XML dimensions differ from the generated data")
    else:
        pattern = r'(<keyboard\b[^>]*?\blength=")\d+("[^>]*?\bsize=")\d+(")'
        config_text, n = re.subn(pattern, lambda m: f'{m[1]}{len(words)}{m[2]}{len(data)}{m[3]}', config_text, count=1)
        if n != 1:
            raise ValueError("Could not locate keyboard length and size in XML")
        path.write_bytes(data.encode())
        config.write_text(config_text, encoding="utf-8")
    print(f"{len(words)} words, {len(data)} Java characters, SHA-256 {hashlib.sha256(data.encode()).hexdigest()}")


if __name__ == "__main__":
    main()
