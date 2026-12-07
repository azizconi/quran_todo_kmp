#!/usr/bin/env python3
"""A tiny model server for JVM tests of the live voice check (see FatihaTickScheduleEvalTest).

stdin:  int32 LE frames, then 80 * frames float32 LE (the log-mel, row-major, as `Hearing.logProbs` takes it); frames = -1 ends it.
stdout: int32 LE rows, then rows * 43 float32 LE (the model's log-probabilities), exactly what the app's OnnxHearing returns.
Results are cached on disk by the hash of the input (QH_CACHE, default next to the model), so a schedule that hears the same audio again
costs nothing.  Needs numpy + onnxruntime.  Usage: voice_model_server.py MODEL.onnx
"""
import hashlib
import os
import pickle
import struct
import sys

import numpy as np
import onnxruntime as ort


def read_exact(n):
    buf = sys.stdin.buffer.read(n)
    if len(buf) != n:
        sys.exit(0)
    return buf


def main():
    options = ort.SessionOptions()
    options.intra_op_num_threads = 2
    session = ort.InferenceSession(sys.argv[1], options, providers=["CPUExecutionProvider"])
    cache_path = os.environ.get("QH_CACHE", sys.argv[1] + ".cache.pkl")
    cache = pickle.load(open(cache_path, "rb")) if os.path.exists(cache_path) else {}
    dirty = 0
    while True:
        (frames,) = struct.unpack("<i", read_exact(4))
        if frames < 0:
            break
        raw = read_exact(80 * frames * 4)
        key = hashlib.sha1(raw).hexdigest()
        if key not in cache:
            mel = np.frombuffer(raw, dtype="<f4").reshape(80, frames)
            lp = session.run(None, {"mel": mel[None].astype(np.float32), "riwaya": np.array([0], np.int64)})[0][0]
            cache[key] = np.ascontiguousarray(lp, dtype="<f4")
            dirty += 1
        lp = cache[key]
        sys.stdout.buffer.write(struct.pack("<i", lp.shape[0]) + lp.tobytes())
        sys.stdout.buffer.flush()
    if dirty:
        pickle.dump(cache, open(cache_path, "wb"))


if __name__ == "__main__":
    main()
