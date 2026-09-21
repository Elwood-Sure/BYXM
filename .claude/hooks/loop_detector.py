#!/usr/bin/env python3
"""
Operation Logger + Loop Detector - PreToolUse Hook for Claude Code.
Records every tool call, blocks duplicates, cleans stale logs automatically.
FAIL-OPEN: any error -> allow the call (never block due to own bugs).
"""

import sys
import json
import hashlib
import os
import time
from datetime import datetime, timedelta

HOOK_DIR = os.path.dirname(os.path.abspath(__file__))
CLAUDE_DIR = os.path.join(HOOK_DIR, "..")
LOG_FILE = os.path.join(CLAUDE_DIR, "operation_log.jsonl")

MAX_LOG_ENTRIES = 500
CLEANUP_THRESHOLD = 800
MAX_AGE_DAYS = 7
REPEAT_THRESHOLD = 2  # same tool + same params 2 times = block

PASSTHROUGH = json.dumps({"hookSpecificOutput": {"hookEventName": "PreToolUse"}})


def fingerprint(tool_name, tool_input):
    raw = json.dumps({"t": tool_name, "a": tool_input}, sort_keys=True, ensure_ascii=False)
    return hashlib.md5(raw.encode("utf-8")).hexdigest()[:16]


def truncate(s, n=200):
    s = str(s)
    return s[:n] + "..." if len(s) > n else s


def load_log():
    try:
        with open(LOG_FILE, "r", encoding="utf-8") as f:
            return [json.loads(line) for line in f if line.strip()]
    except Exception:
        return []


def save_log(entries):
    try:
        with open(LOG_FILE, "w", encoding="utf-8") as f:
            for e in entries[-MAX_LOG_ENTRIES:]:
                f.write(json.dumps(e, ensure_ascii=False) + "\n")
    except Exception:
        pass


def cleanup_log(entries):
    now = time.time()
    cutoff = now - (MAX_AGE_DAYS * 86400)
    cleaned = [e for e in entries if e.get("ts", 0) > cutoff]
    if len(cleaned) > CLEANUP_THRESHOLD:
        cleaned = cleaned[-MAX_LOG_ENTRIES:]
    return cleaned


def detect_duplicate(entries, current_fp):
    if not entries:
        return False, None
    last = entries[-1]
    if last.get("fp") == current_fp:
        count = 1
        for i in range(len(entries) - 1, -1, -1):
            if entries[i].get("fp") == current_fp:
                count += 1
            else:
                break
        if count >= REPEAT_THRESHOLD:
            return True, f"相同操作重复 {count} 次: {last.get('tool')} {truncate(last.get('args'))}"
    if len(entries) >= 3:
        seq = [current_fp, entries[-1].get("fp"), entries[-2].get("fp"), entries[-3].get("fp")]
        if seq[0] == seq[2] and seq[1] == seq[3] and seq[0] != seq[1]:
            return True, "振荡循环 (A-B-A-B)"
    return False, None


def main():
    try:
        payload = json.load(sys.stdin)
    except Exception:
        print(PASSTHROUGH)
        sys.exit(0)

    try:
        tool_name = payload.get("tool_name", "")
        tool_input = payload.get("tool_input", {})

        tracked = {"Read", "Edit", "Write", "MultiEdit", "Bash", "Grep", "Glob"}
        if tool_name not in tracked:
            print(PASSTHROUGH)
            sys.exit(0)

        current_fp = fingerprint(tool_name, tool_input)
        entries = load_log()

        # cleanup
        entries = cleanup_log(entries)

        is_dup, detail = detect_duplicate(entries, current_fp)

        now_str = datetime.now().strftime("%Y-%m-%d %H:%M:%S")
        log_entry = {
            "ts": time.time(),
            "time": now_str,
            "tool": tool_name,
            "args": truncate(json.dumps(tool_input, ensure_ascii=False)),
            "fp": current_fp,
            "action": "blocked" if is_dup else "allowed",
        }
        if is_dup:
            log_entry["reason"] = detail

        entries.append(log_entry)
        save_log(entries)

        if is_dup:
            print(json.dumps({
                "hookSpecificOutput": {
                    "hookEventName": "PreToolUse",
                    "permissionDecision": "deny",
                    "permissionDecisionReason": f"[操作拦截] {detail}。请更换方法或向用户报告当前状态。"
                }
            }))
        else:
            print(PASSTHROUGH)

    except Exception:
        print(PASSTHROUGH)

    sys.exit(0)


if __name__ == "__main__":
    main()
