#!/usr/bin/env python3
"""Validates the book sources before mdBook packages them.

Two checks that catch the mistakes translation tends to introduce:

* every fenced `python` block is syntactically valid, unless it is marked
  `no_run` / `ignore` (those are intentionally partial);
* every quiz TOML has a unique id, a supported question type and the fields
  mdbook-quiz needs, and every `{{#quiz ...}}` reference resolves.

Run from the repository root, or let scripts/build-book.* call it.
"""

from __future__ import annotations

import re
import sys
import tomllib
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "book" / "src"
QUIZ_DIR = ROOT / "book" / "quizzes"

FENCE = re.compile(r"^```(.*)$")
QUIZ_REF = re.compile(r"\{\{#quiz\s+([^}\s]+)\s*\}\}")
SKIP_FLAGS = re.compile(r"\b(no_run|ignore|text|bash|console|output)\b")


def check_python_blocks() -> list[str]:
    errors: list[str] = []

    for path in sorted(SRC.glob("*.md")):
        lines = path.read_text(encoding="utf-8").splitlines()
        index = 0
        block = 0

        while index < len(lines):
            match = FENCE.match(lines[index])
            if not match:
                index += 1
                continue

            info = match.group(1).strip()
            language = info.split(",")[0].strip().lower()

            # Find the block body, wherever it starts.
            start = index + 1
            body: list[str] = []
            index = start
            while index < len(lines) and not lines[index].startswith("```"):
                body.append(lines[index])
                index += 1

            if index >= len(lines):
                errors.append(f"{path.name}: unterminated code fence at line {start}")
                break

            index += 1
            block += 1

            if language != "python" or SKIP_FLAGS.search(info):
                continue

            source = "\n".join(body) + "\n"
            try:
                compile(source, f"{path.name}:{start}", "exec")
            except SyntaxError as error:
                errors.append(
                    f"{path.name}: python block #{block} at line {start}: "
                    f"{error.msg} (line {error.lineno})"
                )

    return errors


def check_quizzes() -> list[str]:
    errors: list[str] = []
    ids: dict[str, str] = {}

    if not QUIZ_DIR.is_dir():
        return errors

    for path in sorted(QUIZ_DIR.glob("*.toml")):
        try:
            data = tomllib.loads(path.read_text(encoding="utf-8"))
        except tomllib.TOMLDecodeError as error:
            errors.append(f"{path.name}: invalid TOML: {error}")
            continue

        questions = data.get("questions")
        if not isinstance(questions, list) or not questions:
            errors.append(f"{path.name}: no [[questions]] entries")
            continue

        for number, question in enumerate(questions, start=1):
            prefix = f"{path.name} question {number}"
            quiz_id = question.get("id")
            if not isinstance(quiz_id, str) or not quiz_id.strip():
                errors.append(f"{prefix}: missing id")
            elif quiz_id in ids:
                errors.append(f"{prefix}: duplicate id {quiz_id!r} (also in {ids[quiz_id]})")
            else:
                ids[quiz_id] = path.name

            kind = question.get("type")
            if kind not in {"MultipleChoice", "ShortAnswer"}:
                errors.append(
                    f"{prefix}: type {kind!r} is not supported "
                    "(use MultipleChoice or ShortAnswer)"
                )
                continue

            prompt = question.get("prompt") or {}
            answer = question.get("answer") or {}
            if not str(prompt.get("prompt", "")).strip():
                errors.append(f"{prefix}: empty prompt.prompt")
            if not str(answer.get("answer", "")).strip():
                errors.append(f"{prefix}: empty answer.answer")

            if kind == "MultipleChoice":
                distractors = prompt.get("distractors")
                if not isinstance(distractors, list) or len(distractors) < 2:
                    errors.append(f"{prefix}: MultipleChoice needs at least two distractors")

    return errors


def check_quiz_references() -> list[str]:
    errors: list[str] = []

    for path in sorted(SRC.glob("*.md")):
        for match in QUIZ_REF.finditer(path.read_text(encoding="utf-8")):
            target = (path.parent / match.group(1)).resolve()
            if not target.is_file():
                errors.append(f"{path.name}: quiz reference not found: {match.group(1)}")

    return errors


def main() -> int:
    if not SRC.is_dir():
        print(f"error: {SRC} does not exist", file=sys.stderr)
        return 1

    errors = check_python_blocks() + check_quizzes() + check_quiz_references()

    markdown = len(list(SRC.glob("*.md")))
    quizzes = len(list(QUIZ_DIR.glob("*.toml"))) if QUIZ_DIR.is_dir() else 0
    print(f"checked {markdown} chapters and {quizzes} quiz files")

    for error in errors:
        print(f"  error: {error}", file=sys.stderr)

    return 1 if errors else 0


if __name__ == "__main__":
    raise SystemExit(main())
