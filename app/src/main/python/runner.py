import sys
import traceback

_STOP = False
_INPUT_QUEUE = []

class StreamProxy:
    def __init__(self, callback):
        self.callback = callback

    def write(self, text):
        if text:
            self.callback(text)

    def flush(self):
        pass


def stop():
    global _STOP
    _STOP = True


def should_stop():
    return _STOP


def push_input(text):
    _INPUT_QUEUE.append(text)


def _read_input():
    while not _INPUT_QUEUE:
        if should_stop():
            return ""
    return _INPUT_QUEUE.pop(0)


def run_file(path, on_stdout, on_stderr):
    global _STOP
    _STOP = False

    sys.stdout = StreamProxy(on_stdout)
    sys.stderr = StreamProxy(on_stderr)
    sys.stdin = type("", (), {"readline": _read_input})()

    try:
        with open(path, "r", encoding="utf-8") as f:
            code = f.read()

        exec(compile(code, path, "exec"), {
            "__name__": "__main__",
            "should_stop": should_stop
        })

    except Exception:
        traceback.print_exc()
