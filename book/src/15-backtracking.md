# Backtracking

**Goal:** explore every possible solution in an orderly way, choosing, recursing and undoing the choice.

---

## 1. The idea

Backtracking is a systematic search in a **decision tree**:

1. **Choose** an option.
2. **Explore** recursively with that choice.
3. **Undo** the choice (backtrack) and try the next one.

```text
backtrack(state):
    if the state is a solution:
        save it
        return
    for each valid option:
        apply the option
        backtrack(new state)
        undo the option
```

The key is **undoing**: if you add an element to `path`, you remove it on the way back. If you mark a cell as visited, you restore it.

### When to use it

- "All the combinations/permutations/subsets".
- "Is there any way to...?"
- Sudoku, N-Queens, mazes.
- Partitioning a string.
- Problems with constraints and a small `n` (≤ 20–25).

The complexity is usually exponential. If `n` is large, it is probably not backtracking.

---

## 2. General template

```python,no_run
def backtrack(index, path, result):
    if is_solution(path):
        result.append(path[:])   # copy, not the reference
        return

    for option in valid_options(index):
        path.append(option)                   # choose
        backtrack(next_index, path, result)   # explore
        path.pop()                            # undo
```

`path[:]` is extremely important: if you store `path` directly, every solution points to the same list and it ends up empty.

### Pruning

If a branch cannot lead to a valid solution, cut it before exploring it. Example: in combinations, if there are not enough numbers left to complete `k`, break the loop.

---

## 3. Solved problems

### Problem 1 — Subsets

Given a set of distinct numbers, return all the subsets.

```python
def subsets(nums):
    result = []

    def backtrack(start, path):
        result.append(path[:])          # every node is a subset
        for i in range(start, len(nums)):
            path.append(nums[i])
            backtrack(i + 1, path)
            path.pop()

    backtrack(0, [])
    return result

print(subsets([1, 2, 3]))
# [[], [1], [1, 2], [1, 2, 3], [1, 3], [2], [2, 3], [3]]
```

- Time: O(n * 2ⁿ). There are 2ⁿ subsets and copying each one costs O(n).
- Space: O(n) for the depth, plus the output.
- `start` avoids duplicates and combinations in a different order.

### Problem 2 — Permutations

```python
def permute(nums):
    result = []

    def backtrack(path, remaining):
        if not remaining:
            result.append(path[:])
            return

        for i in range(len(remaining)):
            path.append(remaining[i])
            backtrack(path, remaining[:i] + remaining[i + 1:])
            path.pop()

    backtrack([], nums)
    return result

print(permute([1, 2, 3]))
# [[1, 2, 3], [1, 3, 2], [2, 1, 3], [2, 3, 1], [3, 1, 2], [3, 2, 1]]
```

- Time: O(n * n!).
- Space: O(n) for the stack; the `remaining` lists create O(n²) copies in total.
- Alternative with `used = [False] * n` to avoid the copies.

### Problem 3 — Combination Sum

Positive numbers without duplicates; you can reuse each number. Find the combinations that sum to `target`.

```python
def combination_sum(candidates, target):
    result = []

    def backtrack(start, path, remaining):
        if remaining == 0:
            result.append(path[:])
            return
        if remaining < 0:
            return

        for i in range(start, len(candidates)):
            path.append(candidates[i])
            backtrack(i, path, remaining - candidates[i])  # i, not i + 1: reuse
            path.pop()

    backtrack(0, [], target)
    return result

print(combination_sum([2, 3, 6, 7], 7))
# [[2, 2, 3], [7]]
```

- Time: exponential in the worst case.
- Space: O(target / min(candidates)) for the depth.
- `i` in the call allows reuse; `i + 1` would not.

### Problem 4 — Generate parentheses

Given `n` pairs of parentheses, generate all well-formed combinations.

```python
def generate_parenthesis(n):
    result = []

    def backtrack(path, opened, closed):
        if len(path) == 2 * n:
            result.append("".join(path))
            return

        if opened < n:
            path.append("(")
            backtrack(path, opened + 1, closed)
            path.pop()

        if closed < opened:
            path.append(")")
            backtrack(path, opened, closed + 1)
            path.pop()

    backtrack([], 0, 0)
    return result

print(generate_parenthesis(3))
# ['((()))', '(()())', '(())()', '()(())', '()()()']
```

- Time: O(Cₙ), where Cₙ is the Catalan number (roughly 4ⁿ / n^(3/2)); in practice, exponential.
- Space: O(n).
- Never close more than you have opened.

### Problem 5 — Word Search

Does the word exist in a grid, moving in 4 directions without reusing cells?

```python
def exist(board, word):
    rows, cols = len(board), len(board[0])

    def dfs(r, c, i):
        if i == len(word):
            return True
        if (r < 0 or r >= rows or c < 0 or c >= cols or
                board[r][c] != word[i]):
            return False

        temp = board[r][c]
        board[r][c] = "#"        # mark visited

        found = (dfs(r + 1, c, i + 1) or
                 dfs(r - 1, c, i + 1) or
                 dfs(r, c + 1, i + 1) or
                 dfs(r, c - 1, i + 1))

        board[r][c] = temp       # undo
        return found

    for r in range(rows):
        for c in range(cols):
            if dfs(r, c, 0):
                return True
    return False

board = [
    ["A", "B", "C", "E"],
    ["S", "F", "C", "S"],
    ["A", "D", "E", "E"],
]
print(exist(board, "ABCCED"))  # True
print(exist(board, "ABCB"))    # False
```

- Time: O(rows * cols * 4^L), where `L` is the length of the word.
- Space: O(L).
- Mark and unmark in place so you do not use extra memory.

### Problem 6 (challenge) — N-Queens

Place `n` queens on an `n × n` board so that they do not attack each other.

```python
def solve_n_queens(n):
    result = []
    cols = set()
    diagonal1 = set()   # r - c
    diagonal2 = set()   # r + c
    board = [["."] * n for _ in range(n)]

    def backtrack(row):
        if row == n:
            result.append(["".join(r) for r in board])
            return

        for col in range(n):
            if col in cols or (row - col) in diagonal1 or (row + col) in diagonal2:
                continue

            cols.add(col)
            diagonal1.add(row - col)
            diagonal2.add(row + col)
            board[row][col] = "Q"

            backtrack(row + 1)

            board[row][col] = "."
            cols.remove(col)
            diagonal1.remove(row - col)
            diagonal2.remove(row + col)

    backtrack(0)
    return result

print(len(solve_n_queens(4)))  # 2
```

- Time: O(n!). With pruning, much less in practice.
- Space: O(n).
- The diagonals are identified with `r - c` and `r + c`.

---

## 4. Common mistakes

| Mistake | Consequence | Fix |
|---------|-------------|-----|
| Storing `path` without copying | Every solution ends up empty/identical | `path[:]` or `list(path)` |
| Forgetting `pop()` | The state gets contaminated | Undo after recursing |
| Not marking visited cells in a grid | Infinite cycles | Mark and unmark |
| Passing `i` instead of `i + 1` | You reuse elements without meaning to | Depends on the problem |
| Not pruning | TLE on large cases | Break when there are not enough options left |
| Copying lists on every call | A lot of space/time | Use `path` + `pop` |
| Forgetting to restore the board | Wrong results | Restore the cell |

---

## 5. Exercises

### Exercise 1 — Combinations of `k` numbers

Return all the combinations of `k` numbers chosen from `1..n`.

<details>
<summary>Show solution</summary>

```python
def combine(n, k):
    result = []

    def backtrack(start, path):
        if len(path) == k:
            result.append(path[:])
            return

        # Pruning: if there are not enough numbers left, stop
        for i in range(start, n + 1):
            if n - i + 1 < k - len(path):
                break
            path.append(i)
            backtrack(i + 1, path)
            path.pop()

    backtrack(1, [])
    return result

print(combine(4, 2))
# [[1, 2], [1, 3], [1, 4], [2, 3], [2, 4], [3, 4]]
```

- Time: O(C(n, k) * k).
- Space: O(k).

</details>

### Exercise 2 — Letter combinations of a phone number

<details>
<summary>Show solution</summary>

```python
def letter_combinations(digits):
    if not digits:
        return []

    mapping = {
        "2": "abc", "3": "def", "4": "ghi", "5": "jkl",
        "6": "mno", "7": "pqrs", "8": "tuv", "9": "wxyz",
    }
    result = []

    def backtrack(i, path):
        if i == len(digits):
            result.append("".join(path))
            return
        for ch in mapping[digits[i]]:
            path.append(ch)
            backtrack(i + 1, path)
            path.pop()

    backtrack(0, [])
    return result

print(letter_combinations("23"))
# ['ad', 'ae', 'af', 'bd', 'be', 'bf', 'cd', 'ce', 'cf']
```

- Time: O(4ⁿ * n).
- Space: O(n).

</details>

### Exercise 3 — Partition a string into palindromes

<details>
<summary>Show solution</summary>

```python
def partition(s):
    result = []

    def is_palindrome(left, right):
        while left < right:
            if s[left] != s[right]:
                return False
            left += 1
            right -= 1
        return True

    def backtrack(start, path):
        if start == len(s):
            result.append(path[:])
            return

        for end in range(start, len(s)):
            if is_palindrome(start, end):
                path.append(s[start:end + 1])
                backtrack(end + 1, path)
                path.pop()

    backtrack(0, [])
    return result

print(partition("aab"))
# [['a', 'a', 'b'], ['aa', 'b']]
```

- Time: O(n * 2ⁿ) in the worst case.
- Space: O(n).

</details>

---

## 6. Summary

- Backtracking = choose, explore, undo.
- Store copies (`path[:]`) when you add a solution.
- `start` avoids duplicate permutations in combinations.
- Mark and unmark visited cells in grids.
- Prune the impossible branches.
- The complexity is exponential: use it with a small `n`.
- If the problem asks for "all the ways", think backtracking; if it asks for "the best", think DP.

Next: **[Cheat Sheet](./16-cheat-sheet.md)**

{{#quiz ../quizzes/15-backtracking.toml}}
