#!/usr/bin/env python3
"""Packs the traces of `iosApp/iosAppTests/RecitationEvalTests.swift` (testRecordPassages) for the Kotlin replay tests.

A trace there is: the words of the passage, then one line per tick `tick<TAB>audio seconds<TAB>tick ms<TAB>heard script`, then `final`.
The heard script grows at its end and changes only there, so the packed trace keeps, per tick, how many signs of the previous script
stay (`keep`) and what is appended: `tick<TAB>keep<TAB>append`. The audio is not kept (a recording of a reciter is not ours to ship);
what the replay needs is what the model heard.

    python3 scripts/voice_trace_pack.py TRACE_DIR OUT_DIR [name ...]
"""
import os
import sys


def pack(path):
    lines = open(path, encoding="utf8").read().split("\n")
    out = [lines[0]]
    previous = ""
    final = ""
    for line in lines[1:]:
        fields = line.split("\t")
        if len(fields) < 4:
            continue
        heard = fields[3]
        if fields[0] == "final":
            final = heard
            continue
        keep = 0
        while keep < len(previous) and keep < len(heard) and previous[keep] == heard[keep]:
            keep += 1
        out.append("%s\t%d\t%s" % (fields[0], keep, heard[keep:]))
        previous = heard
    out.append("final\t0\t%s" % final)
    return "\n".join(out) + "\n"


def main():
    source, target = sys.argv[1], sys.argv[2]
    names = sys.argv[3:] or sorted(f[: -len(".trace.tsv")] for f in os.listdir(source) if f.endswith(".trace.tsv"))
    os.makedirs(target, exist_ok=True)
    for name in names:
        packed = pack(os.path.join(source, name + ".trace.tsv"))
        with open(os.path.join(target, name + ".trace"), "w", encoding="utf8") as f:
            f.write(packed)
        print(name, len(packed))


if __name__ == "__main__":
    main()
