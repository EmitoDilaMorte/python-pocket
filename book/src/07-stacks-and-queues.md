# Stacks and Queues

**Goal:** use stacks (LIFO) and queues (FIFO) for parenthesis, monotonic stack, BFS and simulation problems.

---

## 1. Stack: LIFO

Last in, first out. In Python, a list is a perfect stack:

```python
stack = []
stack.append(1)     # push
stack.append(2)
print(stack[-1])    # 2 (top)
print(stack.pop())  # 2
print(stack.pop())  # 1
```

- `append` and `pop` at the end are O(1).
- `pop(0)` is O(n); don't use it as a queue.

### When to use a stack

- Balanced parentheses.
- Undo/roll back.
- Evaluating expressions.
- "The next greater/smaller" (monotonic stack).
- Traversing a tree depth-first, iteratively.
- Backtracking (recursion uses the call stack).

---

## 2. Queue: FIFO

First in, first out. Use `deque`:

```python
from collections import deque

queue = deque()
queue.append(1)       # enqueue
queue.append(2)
print(queue.popleft())  # 1
print(queue.popleft())  # 2
```

- `append` and `popleft` are O(1).
- A list with `pop(0)` is O(n) per extraction; avoid it.

### When to use a queue

- BFS (level-order traversal).
- Turn and arrival simulations.
- Sliding windows with deque (maximum/minimum).
- Processing in arrival order.

---

## 3. Solved problems

### Problem 1 — Balanced parentheses

```python
def is_valid(s):
    pairs = {")": "(", "]": "[", "}": "{"}
    stack = []

    for ch in s:
        if ch in pairs:                 # it is a closing bracket
            if not stack or stack[-1] != pairs[ch]:
                return False
            stack.pop()
        elif ch in "([{":               # it is an opening bracket
            stack.append(ch)

    return not stack

print(is_valid("()[]{}"))  # True
print(is_valid("([{}])"))  # True
print(is_valid("(]"))      # False
print(is_valid("("))       # False
```

- Time: O(n).
- Space: O(n).
- At the end, the stack must be empty.
- If the string can contain other characters, ignore them or validate according to the problem statement.

### Problem 2 — Min Stack

Design a stack that returns the minimum in O(1).

```python
class MinStack:
    def __init__(self):
        self.stack = []
        self.min_stack = []

    def push(self, x):
        self.stack.append(x)
        if not self.min_stack or x <= self.min_stack[-1]:
            self.min_stack.append(x)

    def pop(self):
        x = self.stack.pop()
        if x == self.min_stack[-1]:
            self.min_stack.pop()
        return x

    def top(self):
        return self.stack[-1]

    def get_min(self):
        return self.min_stack[-1]

ms = MinStack()
ms.push(5)
ms.push(2)
ms.push(7)
print(ms.get_min())  # 2
ms.pop()
print(ms.get_min())  # 2
ms.pop()
print(ms.get_min())  # 5
```

- All operations: O(1).
- Space: O(n).
- Use `<=` when pushing to handle duplicates of the minimum.

### Problem 3 — Daily temperatures (monotonic stack)

For each day, how many days do you have to wait until a warmer temperature?

```python
def daily_temperatures(temps):
    result = [0] * len(temps)
    stack = []   # indices with decreasing temperatures

    for i, t in enumerate(temps):
        while stack and temps[stack[-1]] < t:
            j = stack.pop()
            result[j] = i - j
        stack.append(i)

    return result

print(daily_temperatures([73, 74, 75, 71, 69, 72, 76, 73]))
# [1, 1, 4, 2, 1, 1, 0, 0]
```

- Time: O(n); each index enters and leaves once.
- Space: O(n).
- The stack stores indices, not values, because you need the distance in days.
- **Monotonic decreasing stack** pattern: we keep a stack of elements still waiting to find a greater one.

### Problem 4 — Next greater element

For each element, return the next element to the right that is greater; if it does not exist, `-1`.

```python
def next_greater(nums):
    result = [-1] * len(nums)
    stack = []

    for i, x in enumerate(nums):
        while stack and nums[stack[-1]] < x:
            j = stack.pop()
            result[j] = x
        stack.append(i)

    return result

print(next_greater([2, 1, 2, 4, 3]))  # [4, 2, 4, -1, -1]
```

- Time: O(n).
- Space: O(n).
- Circular variant: traverse the array twice with `i % n`.

### Problem 5 — Evaluate reverse Polish notation

```python
def eval_rpn(tokens):
    stack = []
    operators = {"+", "-", "*", "/"}

    for token in tokens:
        if token in operators:
            b = stack.pop()
            a = stack.pop()
            if token == "+":
                stack.append(a + b)
            elif token == "-":
                stack.append(a - b)
            elif token == "*":
                stack.append(a * b)
            else:
                stack.append(int(a / b))   # truncates toward zero
        else:
            stack.append(int(token))

    return stack[0]

print(eval_rpn(["2", "1", "+", "3", "*"]))  # 9
print(eval_rpn(["4", "13", "5", "/", "+"])) # 6
```

- Time: O(n).
- Space: O(n).
- Watch out: in Python `-7 // 2` is `-4`; RPN expects truncation toward zero (`-3`), which is why we use `int(a / b)`.

### Problem 6 — Maximum in a sliding window (monotonic deque)

```python
from collections import deque

def max_sliding_window(nums, k):
    dq = deque()   # indices, with decreasing values
    result = []

    for i, x in enumerate(nums):
        while dq and nums[dq[-1]] <= x:
            dq.pop()
        dq.append(i)

        if dq[0] <= i - k:
            dq.popleft()

        if i >= k - 1:
            result.append(nums[dq[0]])

    return result

print(max_sliding_window([1, 3, -1, -3, 5, 3, 6, 7], 3))
# [3, 3, 5, 5, 6, 7]
```

- Time: O(n); each index enters and leaves once.
- Space: O(k).
- The deque stores indices in decreasing value order. The front is the maximum of the window.

---

## 4. Common mistakes

| Mistake | Fix |
|-------|------------|
| `pop()` on an empty stack | Check `if stack:` first |
| Using `list.pop(0)` as a queue | Use `deque.popleft()` |
| Storing values instead of indices in a monotonic stack | Store indices if you need distances |
| Not emptying the stack at the end | For parentheses, return `not stack` |
| Confusing LIFO with FIFO | Stack: last in, first out; queue: first in, first out |
| Modifying the stack while iterating it with `for` | Use `while stack:` and `pop()` |

---

## 5. Exercises

### Exercise 1 — Remove adjacent duplicate letters

`"abbaca"` → `"ca"`.

<details>
<summary>Show solution</summary>

```python
def remove_duplicates(s):
    stack = []
    for ch in s:
        if stack and stack[-1] == ch:
            stack.pop()
        else:
            stack.append(ch)
    return "".join(stack)

print(remove_duplicates("abbaca"))  # "ca"
```

- Time: O(n).
- Space: O(n).

</details>

### Exercise 2 — Baseball Game

Process operations: a number (add its points), `"+"` (add the last two), `"D"` (double the last one), `"C"` (invalidate the last one). Return the total.

<details>
<summary>Show solution</summary>

```python
def cal_points(ops):
    stack = []
    for op in ops:
        if op == "C":
            stack.pop()
        elif op == "D":
            stack.append(2 * stack[-1])
        elif op == "+":
            stack.append(stack[-1] + stack[-2])
        else:
            stack.append(int(op))
    return sum(stack)

print(cal_points(["5", "2", "C", "D", "+"]))  # 30
```

- Time: O(n).
- Space: O(n).

</details>

### Exercise 3 — Implement a queue with two stacks

<details>
<summary>Show solution</summary>

```python
class MyQueue:
    def __init__(self):
        self.in_stack = []
        self.out_stack = []

    def push(self, x):
        self.in_stack.append(x)

    def pop(self):
        self._move()
        return self.out_stack.pop()

    def peek(self):
        self._move()
        return self.out_stack[-1]

    def empty(self):
        return not self.in_stack and not self.out_stack

    def _move(self):
        if not self.out_stack:
            while self.in_stack:
                self.out_stack.append(self.in_stack.pop())

q = MyQueue()
q.push(1)
q.push(2)
print(q.peek())  # 1
print(q.pop())   # 1
print(q.empty()) # False
```

- `push`: O(1).
- `pop`/`peek`: O(1) amortized.
- Space: O(n).
- The idea: `in_stack` receives; when you need to pop, move everything to `out_stack` (it ends up in FIFO order).

</details>

---

## 6. Summary

- Stack = LIFO, with `list.append` / `list.pop`.
- Queue = FIFO, with `collections.deque`.
- Monotonic stack solves "next greater/smaller" in O(n).
- Monotonic deque solves window maximums/minimums in O(n).
- In BFS use `deque`; in DFS, recursion or an explicit stack.
- Check for empty stacks before calling `pop`.

Next: **[08 — Sorting and Binary Search](./08-sorting-and-binary-search.md)**

{{#quiz ../quizzes/07-stacks-and-queues.toml}}
