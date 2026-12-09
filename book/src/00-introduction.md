# Python Pocket

This is a small, offline reader for learning Python and the coding patterns that
show up in interviews. It contains sixteen lessons: two that start from the
language itself, thirteen pattern chapters, and a final cheat sheet.

Everything runs on the phone. There is no account, no server and no network
dependency: the book, the quizzes and the Python interpreter all travel inside
the app.

## Running an example

Every complete example has a **Run** button above it. Tap it and the output
appears below the block. The code runs with the bundled CPython 3.14, so the
result is the same as running it on a laptop.

Some blocks are marked as partial examples and have no Run button. They show a
syntax shape or a fragment of a larger program; running them alone would only
produce a syntax error.

**Edit** copies the block into the playground, where you can change it, add
`print` calls, and run it as many times as you want.

## The playground

The playground is a small terminal with a Python interpreter and a file editor.
It is deliberately not a shell: there are no pipes, globs, variables or `;`.
The commands are:

| Group | Commands |
|---|---|
| Files | `ls`, `cd`, `pwd`, `cat`, `mkdir`, `touch`, `rm`, `cp`, `mv` |
| Python | `python3 file.py`, `python3 -c "..."`, bare `python3` |
| Editor | `code file.py` |
| Terminal | `help`, `clear` |

The environment ships the full standard library (`collections`, `heapq`,
`bisect`, `math`, `itertools`, `functools`, `typing`, `json`, …) but no
third-party packages. `pip` is refused on purpose: the app is offline.

Programs that call `input()` can be answered from the prompt below the
terminal.

## Quizzes

Each chapter ends with a short quiz. Quizzes are inline, not timed, and the
answers are cached locally so you can close the app and come back. They are
there to check that a pattern stuck, not to grade you.

## How to study

1. Read the explanation and predict what each example will print.
2. Run it.
3. Change a value and run it again.
4. Do the exercises without looking at the solution. If you get stuck, read the
   hint, then try again from scratch.
5. Take the quiz at the end of the chapter.

The **Cheat Sheet** at the end compresses syntax, templates and complexity
tables into a few pages for a last-minute review.
