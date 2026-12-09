#!/usr/bin/env python3
"""Drives the running app's WebView over the Chrome DevTools protocol.

This is a development aid for checking the real device without tapping the
screen: it forwards the WebView debugging socket with `adb` and evaluates
JavaScript in the page.

    adb forward tcp:9222 localabstract:webview_devtools_remote_<pid>

Modes:

    # Run a snippet through the app's own bridge and print the payload.
    echo '{"code": "console.log(1 + 1)"}' | python scripts/device-inspect.py run

    # Evaluate an arbitrary expression and print its value.
    echo 'document.title' | python scripts/device-inspect.py eval

`run` accepts `bridge` to pick another app (`PythonPocket`), `language`
(`typescript` or `javascript`) and `port`.
"""

import argparse
import json
import sys
import time
import urllib.request

import websocket

DEFAULT_TIMEOUT_MS = 90_000


def page_target(port: int) -> dict:
    with urllib.request.urlopen(f"http://127.0.0.1:{port}/json") as response:
        targets = json.load(response)
    for target in targets:
        if target.get("type") == "page":
            return target
    raise SystemExit("no page target: open the app and wait for the book to load")


def evaluate(url: str, expression: str, timeout_ms: int):
    ws = websocket.create_connection(url, timeout=timeout_ms / 1000 + 30, suppress_origin=True)
    try:
        ws.send(
            json.dumps(
                {
                    "id": 1,
                    "method": "Runtime.evaluate",
                    "params": {
                        "expression": expression,
                        "awaitPromise": True,
                        "returnByValue": True,
                        "timeout": timeout_ms,
                    },
                }
            )
        )
        while True:
            message = json.loads(ws.recv())
            if message.get("id") != 1:
                continue
            result = message.get("result", {})
            if "exceptionDetails" in result:
                return {"exception": result["exceptionDetails"]}
            return result.get("result", {}).get("value")
    finally:
        ws.close()


def snippet_expression(code: str, language: str, bridge: str, timeout_ms: int) -> str:
    return """
    (function () {
      var code = %s;
      var language = %s;
      return new Promise(function (resolve) {
        var id = "devtest-" + Date.now();
        var previous = window.__pocketResolve;
        window.__pocketResolve = function (rid, payload) {
          if (rid === id) {
            window.__pocketResolve = previous;
            resolve(payload);
          } else if (previous) {
            previous(rid, payload);
          }
        };
        try {
          window.%s.runSnippet(id, JSON.stringify({ code: code, language: language }));
        } catch (error) {
          resolve("bridge error: " + error);
        }
        setTimeout(function () { resolve("timeout"); }, %d);
      });
    })()
    """ % (json.dumps(code), json.dumps(language), bridge, timeout_ms - 5000)


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("mode", choices=["run", "eval"])
    parser.add_argument("--port", type=int, default=9222)
    parser.add_argument("--bridge", default="PythonPocket")
    parser.add_argument("--language", default="typescript")
    parser.add_argument("--timeout", type=int, default=DEFAULT_TIMEOUT_MS)
    args = parser.parse_args()

    source = sys.stdin.read()
    target = page_target(args.port)

    if args.mode == "eval":
        value = evaluate(target["webSocketDebuggerUrl"], source, args.timeout)
    else:
        payload = json.loads(source) if source.strip().startswith("{") else {"code": source}
        code = payload["code"]
        expression = snippet_expression(
            code,
            payload.get("language", args.language),
            payload.get("bridge", args.bridge),
            args.timeout,
        )
        started = time.time()
        value = evaluate(target["webSocketDebuggerUrl"], expression, args.timeout)
        value = {"seconds": round(time.time() - started, 1), "result": value}
        if isinstance(value["result"], str):
            try:
                value["result"] = json.loads(value["result"])
            except ValueError:
                pass

    print(json.dumps(value, indent=2))
    return 0


if __name__ == "__main__":
    sys.exit(main())
