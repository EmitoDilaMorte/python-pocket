# Cheat Sheet

**What it's for:** a quick review over the last 2–3 days. Don't learn anything new here; refresh what you have already practiced.

---

## 1. Essential Python syntax

```python,no_run
# Variables and types
x = 10
s = "amazon"
b = True
n = None

# Conditionals
if x > 0:
    ...
elif x == 0:
    ...
else:
    ...

# Loops
for i in range(n):          # 0..n-1
    ...
for i, x in enumerate(nums):
    ...
while condition:
    ...

# Functions
def f(a, b=0):
    return a + b

# Strings
s[0], s[-1], s[1:4], s[::-1]
s.lower(), s.upper(), s.strip(), s.split(","), "-".join(parts)
s.isalnum(), s.isdigit(), s.isalpha()

# Lists
nums.append(x)
nums.pop()
nums.pop(0)          # O(n)
nums.insert(i, x)
nums.sort(key=lambda x: x[1])
sorted(nums, reverse=True)
nums[1:4]
[x * x for x in nums if x % 2 == 0]

# Dictionaries
d = {}
d[key] = value
d.get(key, 0)
key in d
for k, v in d.items():
    ...

# Sets
s = set()
s.add(x)
x in s
s.discard(x)
a & b, a | b, a - b

# Tuples
p = (x, y)
x, y = p

# Deque
from collections import deque
q = deque()
q.append(x)
q.popleft()

# Counter
from collections import Counter
Counter(nums).most_common(k)

# Heap
import heapq
heapq.heapify(h)
heapq.heappush(h, x)
heapq.heappop(h)
heapq.nlargest(k, nums)

# Bisect
import bisect
bisect.bisect_left(nums, x)
bisect.bisect_right(nums, x)
```

---

## 2. Complexities you must know

| Structure / operation | Time |
|-----------------------|------|
| Access `list[i]` | O(1) |
| `append` / `pop()` | O(1) amortized |
| `pop(0)` / `insert(0)` | O(n) |
| `x in list` | O(n) |
| `sort` | O(n log n) |
| `dict` / `set` lookup | O(1) average |
| `deque` at both ends | O(1) |
| `heapq` push/pop | O(log n) |
| `bisect` | O(log n) |

### Constraint rule

| Max `n` | Target complexity |
|---------|-------------------|
| ≤ 10 | O(n!), O(2ⁿ) |
| ≤ 20 | O(2ⁿ) |
| ≤ 500 | O(n²) |
| ≤ 10⁵ | O(n log n) or O(n) |
| ≤ 10⁹ | O(log n) or O(1) |

---

## 3. Pattern templates

### Two pointers (opposite ends)

```python,no_run
i, j = 0, len(nums) - 1
while i < j:
    # compare nums[i] and nums[j]
    i += 1
    j -= 1
```

### Two pointers (same direction)

```python,no_run
write = 0
for read in range(len(nums)):
    if condition(nums[read]):
        nums[write] = nums[read]
        write += 1
```

### Variable sliding window

```python,no_run
left = 0
state = ...
best = 0

for right in range(len(nums)):
    # add nums[right]
    while not is_valid(state):
        # remove nums[left]
        left += 1
    best = max(best, right - left + 1)
```

### Prefix sums

```python,no_run
prefix = [0] * (len(nums) + 1)
for i, x in enumerate(nums):
    prefix[i + 1] = prefix[i] + x

total = prefix[r + 1] - prefix[l]   # [l, r]
```

### Hashing (two sum)

```python,no_run
seen = {}
for i, x in enumerate(nums):
    if target - x in seen:
        return [seen[target - x], i]
    seen[x] = i
```

### Stack

```python,no_run
stack = []
for x in data:
    while stack and condition(stack[-1], x):
        stack.pop()
    stack.append(x)
```

### BFS

```python,no_run
from collections import deque

visited = {start}
queue = deque([start])

while queue:
    node = queue.popleft()
    for neighbor in graph[node]:
        if neighbor not in visited:
            visited.add(neighbor)
            queue.append(neighbor)
```

### DFS (recursive)

```python,no_run
def dfs(node):
    visited.add(node)
    for neighbor in graph[node]:
        if neighbor not in visited:
            dfs(neighbor)
```

### Exact binary search

```python,no_run
lo, hi = 0, len(nums) - 1
while lo <= hi:
    mid = (lo + hi) // 2
    if nums[mid] == target:
        return mid
    elif nums[mid] < target:
        lo = mid + 1
    else:
        hi = mid - 1
return -1
```

### Lower bound

```python,no_run
lo, hi = 0, len(nums)
while lo < hi:
    mid = (lo + hi) // 2
    if nums[mid] < target:
        lo = mid + 1
    else:
        hi = mid
return lo
```

### Binary search on the answer

```python,no_run
lo, hi = lowest_possible, highest_possible
while lo < hi:
    mid = (lo + hi) // 2
    if feasible(mid):
        hi = mid
    else:
        lo = mid + 1
return lo
```

### Heap top K

```python,no_run
import heapq

heap = []
for x in nums:
    heapq.heappush(heap, x)
    if len(heap) > k:
        heapq.heappop(heap)
```

### DP (memoization)

```python,no_run
from functools import lru_cache

@lru_cache(maxsize=None)
def dp(state):
    if base_case:
        return value
    return transition(dp(smaller_state))
```

### DP (tabulation)

```python,no_run
dp = [0] * (n + 1)
dp[0] = base
for i in range(1, n + 1):
    dp[i] = transition(dp, i)
return dp[n]
```

### Backtracking

```python,no_run
def backtrack(start, path):
    if is_solution(path):
        result.append(path[:])
        return
    for i in range(start, len(nums)):
        path.append(nums[i])
        backtrack(i + 1, path)
        path.pop()
```

---

## 4. Pattern selector

| If the problem says... | Think of... |
|------------------------|-------------|
| "pair that sums to X" | hash map / two pointers if sorted |
| "contiguous subarray" | sliding window / prefix sums |
| "longest/shortest substring" | sliding window |
| "have you seen this before?" | set |
| "frequency" | dict / Counter |
| "the k-th / top k" | heap |
| "closest / smallest repeated" | heap |
| "intervals" | sort by start/end |
| "dependencies / order" | topological sort |
| "islands / regions / matrix" | BFS/DFS |
| "shortest path with no weights" | BFS |
| "all combinations" | backtracking |
| "minimum/maximum/number of ways" | DP |
| "can you reach the end" | greedy / DP |
| "it is sorted and you are searching" | binary search |
| "linked list" | dummy node / fast-slow |

---

## 5. Edge cases you must test

- [ ] Empty input.
- [ ] One element.
- [ ] Two elements.
- [ ] All equal.
- [ ] Duplicates.
- [ ] Negative numbers.
- [ ] Zero.
- [ ] Already sorted.
- [ ] Reverse order.
- [ ] `k = 0`, `k = 1`, `k > n`.
- [ ] No solution.
- [ ] Indices at the boundaries.
- [ ] Empty result.

---

## 6. How to explain your solution

1. "The idea is..."
2. "I use [structure] to..."
3. "The time complexity is O(...) because..."
4. "The space complexity is O(...) because..."
5. "One edge case is... and I handle it with..."

---

## 7. The last 3 days

### Day -3

- Review this cheat sheet.
- Solve 2 timed medium problems.
- Go over the mistakes in your log.

### Day -2

- Full mock interview (2 problems, 70 min).
- Review the templates you got wrong.
- Prepare your SBI stories.

### Day -1

- Light review: complexities, edge cases, templates.
- No new hard problems.
- Prepare your setup: laptop, charger, internet, water.
- Go to bed early.

### Exam day

- Eat well.
- Arrive 15 minutes early.
- Read every problem twice.
- Start with the easiest one.
- If you get stuck, move to the other one.
- Test edge cases.
- Submit both.

---

## 8. Emergency phrases

- "I'll start with a solution that works and then optimize it."
- "I assume the input is not empty; if it is, I return `[]`."
- "This solution is O(n²); with a hash map it can be reduced to O(n)."
- "Let me try a small case to verify the indices."
- "I'm not sure about this case; I handle it explicitly."

---

## 9. Resources

- Official test: <https://hr.gs/TheAmazonCodingDemo>
- Official internship course: <https://d1fkqbr9gy4tb4.cloudfront.net/index.html#/>
- Official topics: <https://atoz.amazon.work/en-us/jobs/hiring-process/interview-prep/software-development-topics>
- NeetCode: <https://neetcode.io/practice>
- LeetCode Amazon: <https://leetcode.com/problemset/>
- Python docs (es): <https://docs.python.org/es/3/>

---

## 10. The most important thing

> **Understand the problem, write a correct solution, test it with edge cases and explain its complexity.**
>
> You don't need to be an expert. You need to show that you can learn, think and communicate.

Good luck with your OA!

{{#quiz ../quizzes/16-cheat-sheet.toml}}
