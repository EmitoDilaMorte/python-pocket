# Translation guide (Spanish → English)

These lessons come from a Spanish Amazon-interview course. The app is in
English, so the prose, comments and *ordinary-word identifiers* are translated.

## Rules

1. Translate prose, headings, tables, blockquotes, `<details>` summaries, code
   comments and docstrings into natural technical English.
2. Keep Python syntax, numeric values, library names and algorithm-standard
   names (`nums`, `target`, `head`, `left`, `right`, `dp`, `memo`) unchanged.
3. Translate identifiers that are ordinary Spanish words:
   - `actual` → `current`, `siguiente` → `next_node`, `anterior` → `prev`
   - `izquierda` → `left`, `derecha` → `right`
   - `imprimir` → `print_list`, `recorrer` → `traverse`
   - `vistos` → `seen`, `frecuencia`/`frecuencias` → `counts`/`frequencies`
   - `resultado` → `result`, `suma` → `total`, `contador` → `count`
   - `matriz` → `grid`, `fila` → `row`, `columna` → `col`
   - `camino` → `path`, `visitados` → `visited`, `cola` → `queue`, `pila` → `stack`
   - `nodo` → `node`, `arbol`/`árbol` → `tree`, `raiz`/`raíz` → `root`
   - `izq`/`der` → `lo`/`hi` in binary-search bounds
4. Keep every example, exercise, hint, solution and expected output. Do not
   summarize or invent.
5. Fences:
   - complete Python → ` ```python `
   - partial snippets that cannot compile alone → ` ```python,no_run `
   - expected output / ASCII → ` ```text `
   - shell → ` ```bash `
6. Every `python` block without `no_run` must compile with Python 3.14.
7. Preserve markdown tables, bold, inline code, links and horizontal rules.
8. Drop the lesson-number prefix from the H1 (`# 02 — ...` → `# ...`).
9. Do not add quizzes; they are added separately.
10. Write UTF-8, LF-friendly.

## Voice

Direct, practical, second person. Short paragraphs. Keep the "why this pattern
matters" framing, but do not add new claims about Amazon or the OA.
