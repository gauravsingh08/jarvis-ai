"""
Live ComfyUI generation progress in the console (WebSocket /ws).
Run while Image Studio / Quick Generator is generating.
"""

from __future__ import annotations

import argparse
import asyncio
import json
import sys
import time


def bar(value: int, maximum: int, width: int = 28) -> str:
    if maximum <= 0:
        return "[" + (" " * width) + "]"
    filled = int(width * min(value, maximum) / maximum)
    return "[" + ("#" * filled) + ("-" * (width - filled)) + "]"


async def watch(base: str, client_id: str) -> int:
    try:
        import aiohttp
    except ImportError:
        print("aiohttp missing — install in ComfyUI venv: pip install aiohttp", file=sys.stderr)
        return 1

    ws_url = base.rstrip("/").replace("http://", "ws://").replace("https://", "wss://")
    ws_url = f"{ws_url}/ws?clientId={client_id}"
    print(f"ComfyUI progress monitor")
    print(f"Connecting to {ws_url}")
    print("Leave this window open. Generate an image in Image Studio to see steps.")
    print("-" * 60)

    backoff = 1.0
    while True:
        try:
            timeout = aiohttp.ClientTimeout(total=None, sock_connect=10)
            async with aiohttp.ClientSession(timeout=timeout) as session:
                async with session.ws_connect(ws_url, heartbeat=30) as ws:
                    print(f"[{time.strftime('%H:%M:%S')}] Connected.")
                    backoff = 1.0
                    async for msg in ws:
                        if msg.type == aiohttp.WSMsgType.TEXT:
                            try:
                                payload = json.loads(msg.data)
                            except json.JSONDecodeError:
                                continue
                            handle_event(payload)
                        elif msg.type in (aiohttp.WSMsgType.CLOSED, aiohttp.WSMsgType.ERROR):
                            break
        except asyncio.CancelledError:
            raise
        except Exception as ex:
            print(f"[{time.strftime('%H:%M:%S')}] Disconnected ({ex}). Reconnecting in {backoff:.0f}s...")
            await asyncio.sleep(backoff)
            backoff = min(backoff * 2, 15.0)


def handle_event(payload: dict) -> None:
    kind = payload.get("type")
    data = payload.get("data") or {}
    ts = time.strftime("%H:%M:%S")

    if kind == "progress":
        value = int(data.get("value") or 0)
        maximum = int(data.get("max") or 0)
        pct = int(100 * value / maximum) if maximum else 0
        print(f"\r[{ts}] Sampling {bar(value, maximum)} {value}/{maximum} ({pct}%)   ", end="", flush=True)
        if maximum and value >= maximum:
            print()
    elif kind == "executing":
        node = data.get("node")
        if node is None:
            print(f"\n[{ts}] Queue item finished.")
        else:
            print(f"\n[{ts}] Executing node: {node}")
    elif kind == "execution_start":
        print(f"\n[{ts}] Execution started  prompt_id={data.get('prompt_id')}")
    elif kind == "execution_success":
        print(f"\n[{ts}] Execution success.")
    elif kind == "execution_error":
        print(f"\n[{ts}] Execution ERROR: {data.get('exception_message') or data}")
    elif kind == "execution_interrupted":
        print(f"\n[{ts}] Execution interrupted.")
    elif kind == "status":
        status = (data.get("status") or {}).get("exec_info") or {}
        remaining = status.get("queue_remaining")
        if remaining is not None:
            print(f"[{ts}] Queue remaining: {remaining}")
    elif kind == "progress_state":
        # Newer ComfyUI aggregate progress — optional brief line
        pass


def main() -> int:
    parser = argparse.ArgumentParser(description="Watch ComfyUI image generation progress")
    parser.add_argument("--base", default="http://127.0.0.1:8188", help="ComfyUI base URL")
    parser.add_argument("--client-id", default="jarvis-progress-monitor", help="WebSocket clientId")
    args = parser.parse_args()
    try:
        return asyncio.run(watch(args.base, args.client_id))
    except KeyboardInterrupt:
        print("\nStopped.")
        return 0


if __name__ == "__main__":
    raise SystemExit(main())
