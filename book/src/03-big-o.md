# Big-O and Constraints

**Goal:** know whether your solution will pass the tests given the input size, and be able to say "my algorithm is O(n log n) in time and O(n) in space" without hesitating.

Big-O is language independent. Even so, the examples in this lesson are written in Python: if a line confuses you because of its syntax, go back to lesson 02 and focus first on the idea of how much work grows as the input grows.

---

## 1. What Big-O measures

Big-O describes **how** the time (or the memory) grows when the input size `n` grows. It does not measure exact seconds; it ignores constants and small terms.

- `O(1)` — constant time.
- `O(log n)` — it halves at every step (binary search).
- `O(n)` — you traverse the input once.
- `O(n log n)` — sorting, or divide and combine.
- `O(n²)` — two nested loops over the input.
- `O(2ⁿ)` — you try every combination of take/not take (subsets).
- `O(n!)` — every permutation.

Growth example:

| n | O(1) | O(log n) | O(n) | O(n log n) | O(n²) | O(2ⁿ) |
|---|------|----------|------|------------|-------|-------|
| 10 | 1 | ~3 | 10 | ~33 | 100 | 1,024 |
| 100 | 1 | ~7 | 100 | ~664 | 10,000 | huge |
| 1,000 | 1 | ~10 | 1,000 | ~10,000 | 1,000,000 | impossible |
| 100,000 | 1 | ~17 | 100,000 | ~1,700,000 | 10,000,000,000 | impossible |

> In Python, a "simple" operation can take on the order of 10⁻⁷ to 10⁻⁶ seconds. As a practical rule, **more than ~10⁷ operations** in the OA starts to be risky. If your solution is O(n²) with `n = 10⁵`, it will not pass.

---

## 2. Rules for calculating

### Rule 1: drop constants

`O(2n)` → `O(n)`. `O(n/2)` → `O(n)`. `O(100)` → `O(1)`.

### Rule 2: keep the dominant term

`O(n² + n)` → `O(n²)`. `O(n log n + n)` → `O(n log n)`.

### Rule 3: sequential loops add up

```python,no_run
for x in nums:      # O(n)
    print(x)
for y in nums:      # O(n)
    print(y)
```

Total: `O(n + n) = O(2n) = O(n)`.

### Rule 4: nested loops multiply

```python,no_run
for x in nums:          # n times
    for y in nums:      # n times each
        print(x, y)
```

Total: `O(n * n) = O(n²)`.

### Rule 5: divide and conquer

If at every step you split the problem in half and do O(n) work to combine, you have `O(n log n)` (merge sort).

### Rule 6: the complexity can depend on two variables

```python,no_run
for a in list_a:        # n
    for b in list_b:    # m
        print(a, b)
```

Total: `O(n * m)`, not necessarily `O(n²)`.

---

## 3. Space complexity

Count the **extra memory** you use, not counting the input (although in practice the output is sometimes included).

- Standalone variables: `O(1)`.
- List/dict/set of `n` elements: `O(n)`.
- `n × m` grid: `O(n * m)`.
- Recursion: count the **stack depth**. A recursion of depth `n` uses `O(n)` space.
- Sorting a list in place: `O(1)` extra in Python (Timsort uses O(n) in the worst case, but for the OA it is usually considered O(1) or O(n)).

```python
def copy_list(nums):
    return nums[:]          # O(n) space

def count_frequencies(nums):
    freq = {}
    for x in nums:
        freq[x] = freq.get(x, 0) + 1
    return freq             # O(n) space
```

---

## 4. Cost of the operations you use all the time

| Operation | Time |
|-----------|--------|
| Accessing `nums[i]` | O(1) |
| `nums.append(x)` | O(1) amortized |
| `nums.pop()` | O(1) |
| `nums.pop(0)` | O(n) |
| `nums.insert(0, x)` | O(n) |
| `x in nums` (list) | O(n) |
| `nums.sort()` | O(n log n) |
| `x in d` / `x in s` | O(1) average |
| `d[x] = v` | O(1) average |
| `deque.append` / `deque.popleft` | O(1) |
| `heapq.heappush` / `heappop` | O(log n) |
| `bisect_left` | O(log n) |
| `s[a:b]` | O(b-a) |
| `"".join(parts)` | O(total characters) |

That is why a common pattern is: traverse the list once and use a `set` or `dict` to avoid a second O(n) traversal. You go from O(n²) to O(n).

---

## 5. How to read the problem constraints

The constraints tell you which complexity you need. Look at the maximum value of `n`:

| If `n` is... | You can afford... | Typical pattern |
|--------------|----------------------|---------------|
| ≤ 10 | O(n!), O(2ⁿ) | backtracking, permutations |
| ≤ 20 | O(2ⁿ) | subsets, bitmask |
| ≤ 100 | O(n³) | Floyd-Warshall, 3D DP |
| ≤ 500 | O(n²) | interval DP, pairs |
| ≤ 5,000 | O(n²) maybe | optimized brute force |
| ≤ 100,000 | O(n log n) | sorting, binary search, heap |
| ≤ 1,000,000 | O(n) | hash map, two pointers |
| ≤ 10⁹ | O(log n) or O(1) | math, binary search on the answer |

**Example:** if `n = 200,000`, an O(n²) solution will not pass. You need O(n) or O(n log n). If `n = 20`, the problem is probably backtracking or DP over bitmasks.

---

## 6. Solved examples

### Example 1

```python
def sum_list(nums):
    result = 0
    for x in nums:
        result += x
    return result
```

- Time: O(n).
- Space: O(1).

### Example 2

```python
def print_pairs(nums):
    for x in nums:
        for y in nums:
            print(x, y)
```

- Time: O(n²).
- Space: O(1).

### Example 3

```python
def print_and_sum(nums):
    for x in nums:
        print(x)
    result = 0
    for y in nums:
        result += y
    return result
```

- Time: O(n) (two traversals, not n²).
- Space: O(1).

### Example 4

```python
def sort_and_traverse(nums):
    nums.sort()
    for x in nums:
        print(x)
```

- Time: O(n log n) (the sort dominates).
- Space: O(1) extra (or O(n) depending on the implementation).

### Example 5

```python
def find(nums, target):
    for x in nums:
        if x == target:
            return True
    return False
```

- Time: O(n) in the worst case; O(1) in the best.
- Space: O(1).

### Example 6

```python
def has_duplicates(nums):
    seen = set()
    for x in nums:
        if x in seen:
            return True
        seen.add(x)
    return False
```

- Time: O(n) average.
- Space: O(n).

### Example 7

```python
def pairs_with_sum(nums, target):
    for i in range(len(nums)):
        for j in range(i + 1, len(nums)):
            if nums[i] + nums[j] == target:
                return True
    return False
```

- Time: O(n²). The inner loop does not traverse the whole list, but it is still quadratic: n(n-1)/2.
- Space: O(1).

### Example 8

```python
def fibonacci(n):
    if n <= 1:
        return n
    return fibonacci(n - 1) + fibonacci(n - 2)
```

- Time: O(2ⁿ). Each call spawns two calls.
- Space: O(n) because of the stack depth.
- With memoization: O(n) time and O(n) space.

### Example 9

```python
def binary_search(nums, target):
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

- Time: O(log n).
- Space: O(1).

### Example 10

```python
def count_substrings(s):
    total = 0
    for i in range(len(s)):
        for j in range(i, len(s)):
            total += 1
    return total
```

- Time: O(n²).
- Space: O(1).

---

## 7. Amortized: the case of `append`

`list.append` sometimes has to reserve more memory and copy, which would cost O(n). But that happens once in a while, and the average cost per operation is O(1). It is called **amortized O(1)**. Don't worry about it in the OA: treat `append` as O(1).

---

## 8. How to choose the structure based on what you need

| You need... | Use... | Cost |
|--------------|--------|-------|
| Index access | `list` | O(1) |
| Add/remove at the end | `list` | O(1) |
| Add/remove at the front | `deque` | O(1) |
| Fast lookup by key | `dict` | O(1) average |
| Know whether you have seen something | `set` | O(1) average |
| Keep it sorted and search | `sorted list` + `bisect` | O(log n) search |
| Repeated min/max | `heapq` | O(log n) |
| Sort | `sorted` / `.sort()` | O(n log n) |
| Count frequencies | `Counter` / `dict` | O(n) |

---

## 9. Exercises

Analyze time and space. Then open the answer.

### Exercise 1

```python
def f(nums):
    total = 0
    for i in range(len(nums)):
        for j in range(i):
            total += nums[j]
    return total
```

<details>
<summary>Show answer</summary>

Time: O(n²). The inner loop runs 0 + 1 + 2 + ... + (n-1) = n(n-1)/2.
Space: O(1).

</details>

### Exercise 2

```python
def f(nums):
    i, j = 0, len(nums) - 1
    while i < j:
        nums[i], nums[j] = nums[j], nums[i]
        i += 1
        j -= 1
    return nums
```

<details>
<summary>Show answer</summary>

Time: O(n). Each step moves two pointers toward the center.
Space: O(1).

</details>

### Exercise 3

```python
def f(words):
    words.sort(key=len)
    result = []
    for word in words:
        result.append(word.upper())
    return result
```

<details>
<summary>Show answer</summary>

Time: O(n log n + n) = O(n log n).
Space: O(n) because of the `result` list.

</details>

### Exercise 4

```python
def f(nums, target):
    seen = set()
    for x in nums:
        if target - x in seen:
            return True
        seen.add(x)
    return False
```

<details>
<summary>Show answer</summary>

Time: O(n) average.
Space: O(n).

</details>

### Exercise 5

```python
def f(s):
    for i in range(len(s)):
        if s[i] in "aeiou":
            for j in range(len(s)):
                print(s[j])
```

<details>
<summary>Show answer</summary>

Time: O(n²) in the worst case (if every letter is a vowel). If there are only vowels, the inner loop runs n times for every vowel.
Space: O(1).

</details>

### Exercise 6

If `n = 100,000`, which complexities are acceptable and which are not?

<details>
<summary>Show answer</summary>

Acceptable: O(1), O(log n), O(n), O(n log n).
Risky: O(n²) (10¹⁰ operations, too many).
Impossible: O(2ⁿ), O(n!).

</details>

---

## 10. Summary

- Big-O measures growth, not seconds.
- Drop constants and smaller terms.
- Nested loops multiply; sequential loops add up.
- With `n = 10⁵`, aim for O(n) or O(n log n).
- Use `set`/`dict` to avoid linear searches inside loops.
- Recursion consumes stack space.
- Knowing the complexity helps you pick the structure before you code.

Next: **[04 — Arrays and Strings](./04-arrays-and-strings.md)**

{{#quiz ../quizzes/03-big-o.toml}}
