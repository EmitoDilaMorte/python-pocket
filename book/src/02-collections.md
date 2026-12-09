# Collections

**Goal:** learn the Python collections you need for coding: first `list`, `dict` and `set`; then `Counter`, `deque`, `heapq` and `bisect`. Start this lesson after practicing variables, conditionals, loops and functions in lesson 01.

> **Recommended path:** start with sections 1, 3 and 4. Then learn `Counter` (9) and sorting (6). Leave `deque`, `heapq`, `bisect`, `defaultdict` and the advanced details for when a pattern in the plan needs them. You don't need to memorize every method.

Read each example as a sequence of instructions: what value the collection holds before, which operation runs, and what it contains after. If the syntax feels new, go back to lesson 01 before moving on.

---

## 1. Lists (`list`)

A list is a **mutable**, ordered sequence.

```python
nums = [3, 1, 4]
nums.append(1)        # [3, 1, 4, 1]
nums.pop()            # removes the last one: [3, 1, 4]
nums.pop(0)           # removes the first one: [1, 4]
nums.insert(1, 9)     # [1, 9, 4]
nums.remove(9)        # removes the first occurrence of 9: [1, 4]
nums[0] = 7           # [7, 4]
print(len(nums))      # 2
print(4 in nums)      # True
```

### Slicing

```python
nums = [10, 20, 30, 40, 50]
print(nums[1:4])    # [20, 30, 40]
print(nums[:2])     # [10, 20]
print(nums[2:])     # [30, 40, 50]
print(nums[::-1])   # [50, 40, 30, 20, 10]
print(nums[::2])    # [10, 30, 50]
```

### Copying lists

```python
a = [1, 2, 3]
b = a           # b points to the SAME list
b.append(4)
print(a)        # [1, 2, 3, 4]

c = a[:]        # shallow copy
c.append(5)
print(a)        # [1, 2, 3, 4]
```

For lists of lists, `[:]` is not enough:

```python
grid = [[1, 2], [3, 4]]
grid_copy = [row[:] for row in grid]
```

### Beware of `[[0] * n] * m`!

```python
# BAD: every row is the same list
grid = [[0] * 3] * 2
grid[0][0] = 1
print(grid)  # [[1, 0, 0], [1, 0, 0]]

# GOOD
grid = [[0] * 3 for _ in range(2)]
grid[0][0] = 1
print(grid)  # [[1, 0, 0], [0, 0, 0]]
```

This mistake shows up all the time in matrix problems. Memorize it.

---

## 2. Tuples (`tuple`)

A tuple is like a list but **immutable**. It is used to represent pairs or as a dictionary key.

```python
point = (3, 5)
x, y = point
print(x, y)          # 3 5

distances = {(0, 0): 10, (1, 2): 5}
print(distances[(1, 2)])  # 5

# point[0] = 9  # TypeError
```

A tuple with a single element needs a comma: `(5,)`, not `(5)`.

---

## 3. Dictionaries (`dict`)

A dictionary stores **key → value** pairs. Keys must be hashable (int, str, tuple of hashables); lists cannot be used as keys.

```python
ages = {"Ana": 25, "Luis": 30}
print(ages["Ana"])          # 25
ages["Eva"] = 22            # add
print("Luis" in ages)       # True
del ages["Luis"]            # delete
```

### Safe access with `.get()`

```python
print(ages.get("Pedro"))        # None
print(ages.get("Pedro", 0))     # 0
```

### Traversing

```python
for name in ages:
    print(name)

for name, age in ages.items():
    print(name, age)

for age in ages.values():
    print(age)
```

### Frequency counting

```python
text = "amazon"
frequencies = {}
for ch in text:
    frequencies[ch] = frequencies.get(ch, 0) + 1
print(frequencies)
# {'a': 2, 'm': 1, 'z': 1, 'o': 1, 'n': 1}
```

In Python 3.7+ dictionaries keep insertion order.

---

## 4. Sets (`set`)

A set stores **unique** elements and gives average O(1) lookups. It is the tool for "have I seen this before?".

```python
seen = set()
seen.add(3)
seen.add(3)
print(seen)          # {3}
print(3 in seen)     # True
seen.discard(3)      # removes it if present (does not fail)
print(len(seen))     # 0
```

Set operations:

```python
a = {1, 2, 3}
b = {3, 4, 5}
print(a | b)   # union: {1, 2, 3, 4, 5}
print(a & b)   # intersection: {3}
print(a - b)   # difference: {1, 2}
print(a ^ b)   # symmetric difference: {1, 2, 4, 5}
```

Use `set()` for an empty set, not `{}` (that creates a dictionary).

A `set` cannot hold lists, but it can hold tuples:

```python
pairs = {(1, 2), (3, 4)}
```

---

## 5. List comprehensions

They are a compact way to create lists.

```python
nums = [1, 2, 3, 4, 5]

squares = [x * x for x in nums]
evens = [x for x in nums if x % 2 == 0]
even_squares = [x * x for x in nums if x % 2 == 0]

print(squares)          # [1, 4, 9, 16, 25]
print(evens)            # [2, 4]
print(even_squares)     # [4, 16]
```

There are also dictionary and set comprehensions:

```python
squares = {x: x * x for x in range(4)}
print(squares)  # {0: 0, 1: 1, 2: 4, 3: 9}

unique = {x % 3 for x in range(10)}
print(unique)    # {0, 1, 2}
```

Don't overuse nested comprehensions: if they are hard to read, use a normal loop.

---

## 6. Sorting

### `sorted()` vs `.sort()`

```python
nums = [3, 1, 2]

new_list = sorted(nums)   # returns a new list
print(new_list)           # [1, 2, 3]
print(nums)               # [3, 1, 2]

nums.sort()               # sorts in place, returns None
print(nums)               # [1, 2, 3]
```

### Descending order

```python
nums.sort(reverse=True)
```

### With `key`

```python
words = ["bbb", "a", "cc"]
print(sorted(words, key=len))          # ['a', 'cc', 'bbb']
print(sorted(words, key=lambda w: -len(w)))  # ['bbb', 'cc', 'a']
```

### Multiple criteria with tuples

```python
people = [("Ana", 30), ("Luis", 25), ("Eva", 30)]
people.sort(key=lambda p: (p[1], p[0]))
print(people)  # [('Luis', 25), ('Ana', 30), ('Eva', 30)]
```

The first element of the tuple is the main criterion; the second one breaks ties.

### Sorting strings

```python
print(sorted(["banana", "apple", "cherry"]))
# ['apple', 'banana', 'cherry']
```

### Stability

Python guarantees that ties keep their original order. This is useful when you sort twice by different criteria.

---

## 7. `enumerate`, `zip`, `range`

```python
nums = [10, 20, 30]

for i, x in enumerate(nums):
    print(i, x)

for i, x in enumerate(nums, start=1):
    print(i, x)

names = ["Ana", "Luis"]
ages = [25, 30]
for name, age in zip(names, ages):
    print(name, age)

print(list(zip(names, ages)))  # [('Ana', 25), ('Luis', 30)]
```

`zip` stops at the shortest list. If you need to fill in the missing values, use `itertools.zip_longest`.

---

## 8. `deque`: double-ended queue

A list is O(n) for `pop(0)`. For a queue, use `collections.deque`, which is O(1) at both ends.

```python
from collections import deque

q = deque([1, 2, 3])
q.append(4)        # [1, 2, 3, 4]
q.appendleft(0)    # [0, 1, 2, 3, 4]
print(q.popleft()) # 0
print(q.pop())     # 4
print(q)           # deque([1, 2, 3])
```

`deque` is the standard structure for **BFS**.

---

## 9. `Counter`: counting in one line

```python
from collections import Counter

frequencies = Counter("amazon")
print(frequencies)              # Counter({'a': 2, 'm': 1, 'z': 1, 'o': 1, 'n': 1})
print(frequencies["a"])         # 2
print(frequencies["x"])         # 0 (does not raise KeyError)
print(frequencies.most_common(2))  # [('a', 2), ('m', 1)]
```

It also works with lists:

```python
Counter([1, 1, 2, 3, 3, 3]).most_common()
# [(3, 3), (1, 2), (2, 1)]
```

`Counter` is a specialized dictionary; you can iterate its `.items()`.

---

## 10. `defaultdict`: default values

```python
from collections import defaultdict

groups = defaultdict(list)
groups["fruits"].append("apple")
groups["fruits"].append("pear")
groups["vegetables"].append("carrot")
print(dict(groups))
# {'fruits': ['apple', 'pear'], 'vegetables': ['carrot']}

counts = defaultdict(int)
for ch in "amazon":
    counts[ch] += 1
print(dict(counts))
```

It saves you from checking `if key not in d` before adding.

---

## 11. `heapq`: priority queue (min-heap)

A heap lets you get the minimum in O(1) and add or remove in O(log n). Python only ships a **min-heap**.

```python
import heapq

nums = [5, 1, 3]
heapq.heapify(nums)       # turns the list into a heap, O(n)
print(nums[0])            # 1 (the minimum)
heapq.heappush(nums, 2)
print(heapq.heappop(nums))  # 1
print(heapq.heappop(nums))  # 2
```

### Max-heap with negatives

```python
max_heap = []
for x in [5, 1, 3]:
    heapq.heappush(max_heap, -x)

print(-heapq.heappop(max_heap))  # 5
print(-heapq.heappop(max_heap))  # 3
```

### The `k` largest / smallest

```python
nums = [5, 1, 9, 3, 7]
print(heapq.nlargest(2, nums))   # [9, 7]
print(heapq.nsmallest(2, nums))  # [1, 3]
```

You will see the full patterns in lesson 12.

---

## 12. `bisect`: binary search on sorted lists

```python
import bisect

nums = [1, 3, 3, 5, 7]

print(bisect.bisect_left(nums, 3))   # 1 (first position where 3 could go)
print(bisect.bisect_right(nums, 3))  # 3 (after the last 3)
print(bisect.bisect_left(nums, 4))   # 3

bisect.insort(nums, 4)  # inserts keeping the order
print(nums)             # [1, 3, 3, 4, 5, 7]
```

`bisect` only works if the list is sorted.

---

## 13. Python complexity table

| Operation | Complexity |
|-----------|-------------|
| `list[i]` | O(1) |
| `list.append(x)` | O(1) amortized |
| `list.pop()` | O(1) |
| `list.pop(0)` / `insert(0, x)` | O(n) |
| `x in list` | O(n) |
| `list.sort()` | O(n log n) |
| `sorted(list)` | O(n log n) |
| `len(list)` | O(1) |
| `dict[key]` / `key in dict` | O(1) average |
| `set.add(x)` / `x in set` | O(1) average |
| `deque.append` / `popleft` | O(1) |
| `heapq.heappush` / `heappop` | O(log n) |
| `bisect_left` | O(log n) |
| slicing `list[a:b]` | O(b-a) |
| concatenating strings in a loop | O(n²) total |

### Building strings in a loop

```python
# BAD for many characters: creates a new string every time
result = ""
for ch in "amazon":
    result += ch

# GOOD
parts = []
for ch in "amazon":
    parts.append(ch)
result = "".join(parts)
```

---

## 14. Exercises

### Exercise 1 — Frequencies with `Counter`

Count the words of a text (separated by spaces) and return the 2 most frequent ones.

<details>
<summary>Show solution</summary>

```python
from collections import Counter

def top_words(text, k=2):
    return Counter(text.split()).most_common(k)

print(top_words("amazon is amazon and amazon is great"))
# [('amazon', 3), ('is', 2)]
```

</details>

### Exercise 2 — Anagrams

Group a list of words by anagram.

<details>
<summary>Show solution</summary>

```python
def group_anagrams(words):
    groups = {}
    for word in words:
        key = tuple(sorted(word))
        groups.setdefault(key, []).append(word)
    return list(groups.values())

print(group_anagrams(["eat", "tea", "tan", "ate", "nat", "bat"]))
# [['eat', 'tea', 'ate'], ['tan', 'nat'], ['bat']]
```

`tuple(sorted(word))` is a hashable key that represents the sorted letters. Two anagrams produce the same key.

</details>

### Exercise 3 — Top K frequent

Given a list of numbers and an integer `k`, return the `k` most frequent numbers.

<details>
<summary>Show solution</summary>

```python
from collections import Counter
import heapq

def top_k_frequent(nums, k):
    frequencies = Counter(nums)
    return heapq.nlargest(k, frequencies.keys(), key=lambda x: frequencies[x])

print(top_k_frequent([1, 1, 1, 2, 2, 3], 2))  # [1, 2]
```

Alternative: `[x for x, _ in Counter(nums).most_common(k)]`.

</details>

### Exercise 4 — Sort by frequency

Sort a list of numbers by descending frequency; if they tie, by ascending value.

<details>
<summary>Show solution</summary>

```python
from collections import Counter

def sort_by_frequency(nums):
    frequencies = Counter(nums)
    return sorted(nums, key=lambda x: (-frequencies[x], x))

print(sort_by_frequency([4, 4, 2, 2, 2, 3]))
# [2, 2, 2, 4, 4, 3]
```

</details>

### Exercise 5 — Merge two sorted lists

Return a sorted list with the elements of two lists that are already sorted.

<details>
<summary>Show solution</summary>

```python
def merge(a, b):
    i = j = 0
    result = []
    while i < len(a) and j < len(b):
        if a[i] <= b[j]:
            result.append(a[i])
            i += 1
        else:
            result.append(b[j])
            j += 1
    result.extend(a[i:])
    result.extend(b[j:])
    return result

print(merge([1, 3, 5], [2, 4, 6]))  # [1, 2, 3, 4, 5, 6]
```

This is the heart of **merge sort** and of "merge two sorted lists".

</details>

### Exercise 6 — Rotate a list

Rotate a list `k` positions to the right, without creating a new list if you can.

<details>
<summary>Show solution</summary>

```python
def rotate(nums, k):
    n = len(nums)
    if n == 0:
        return
    k %= n
    nums[:] = nums[-k:] + nums[:-k] if k else nums

nums = [1, 2, 3, 4, 5]
rotate(nums, 2)
print(nums)  # [4, 5, 1, 2, 3]
```

The slicing version creates a temporary list, but it is clear. The O(1)-space version reverses three times: the whole list, the first `k`, and the rest.

</details>

### Exercise 7 — Balanced parentheses? (stack preview)

Given a string with `()[]{}`, determine whether it is balanced.

<details>
<summary>Show solution</summary>

```python
def is_balanced(s):
    pairs = {")": "(", "]": "[", "}": "{"}
    stack = []
    for ch in s:
        if ch in pairs:
            if not stack or stack[-1] != pairs[ch]:
                return False
            stack.pop()
        elif ch in "([{":
            stack.append(ch)
    return not stack

print(is_balanced("([{}])"))  # True
print(is_balanced("([)]"))    # False
```

</details>

---

## 15. Summary

- Use `dict`/`set` for average O(1) lookups; `list` for order and index access.
- `deque` for queues; `heapq` for repeated minima/maxima; `bisect` for sorted lists.
- `Counter` and `defaultdict` save code and mistakes.
- Sort with `key=lambda` and tuples for multiple criteria.
- Never create matrices with `[[0] * n] * m`.
- Build strings with `"".join(parts)`.

Next: **[03 — Big-O and Constraints](./03-big-o.md)**

{{#quiz ../quizzes/02-collections.toml}}
