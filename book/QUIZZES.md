# Writing quizzes

Each chapter ends with a `mdbook-quiz` TOML file. The renderer supports
`MultipleChoice` and `ShortAnswer`; `Tracing` is Rust-only and cannot be used
here.

## File shape

```toml
[[questions]]
id = "0f6c2f4e-6d0a-4a3e-9c1b-2f7a9d1c5e11"
type = "MultipleChoice"
prompt.prompt = """
What does this print?

```python
print(7 // 2)
```
"""
answer.answer = "3"
prompt.distractors = ["3.5", "4", "2"]
context = """
`//` is floor division, so it rounds down and returns an int.
"""

[[questions]]
id = "b1f0d7a2-4c55-4f0e-8a6d-6f2a3c9e7b42"
type = "ShortAnswer"
prompt.prompt = "Which built-in returns the number of items in a list?"
answer.answer = "len"
context = "`len(lista)` is O(1) for Python lists."
```

## Rules

- 3–5 questions per chapter.
- `id` must be a unique UUID (generate with `python -c "import uuid; print(uuid.uuid4())"`).
- Both `prompt.prompt` and `answer.answer` are required.
- `MultipleChoice` needs at least two distractors.
- Test understanding (predict the output, choose the right complexity, spot the
  bug), not trivia or exact wording from the prose.
- Use fenced `python` blocks inside the prompt for code. They are display-only.
- Put the explanation in `context`; it appears after the answer.
- Add the reference at the end of the chapter:

```markdown
{{#quiz ../quizzes/01-python-basics.toml}}
```

Run `python scripts/check-content.py` after editing.
