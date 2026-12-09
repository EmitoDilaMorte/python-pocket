# Hashing

**Goal:** use `dict` and `set` to go from O(n²) to O(n) in search, counting and grouping problems.

---

## 1. The idea

A **hash map** (in Python, `dict`) stores key-value pairs and lets you search, insert and delete in **O(1) average**. A **hash set** (`set`) stores only keys.

Without a hash map:

```python
# O(n²): for each number, scan the whole list looking for its complement
def two_sum_slow(nums, target):
    for i in range(len(nums)):
        for j in range(i + 1, len(nums)):
            if nums[i] + nums[j] == target:
                return [i, j]
    return []
```

With a hash map:

```python
# O(n): remember what you have already seen
def two_sum(nums, target):
    seen = {}
    for i, x in enumerate(nums):
        complement = target - x
        if complement in seen:
            return [seen[complement], i]
        seen[x] = i
    return []
```

The key to the pattern: **replace repeated searches with a structure that remembers**.

### When to think about hashing

- "Have I seen this element already?"
- "How many times does it appear?"
- "Is there a pair that satisfies X?"
- "Group by some characteristic."
- "Find the first one that does not repeat."
- "Does a subarray with sum k exist?"

---

## 2. Essential operations

```python
# Dictionary
d = {}
d["a"] = 1
print(d["a"])              # 1
print(d.get("b", 0))       # 0
print("a" in d)            # True
del d["a"]

# Set
s = set()
s.add(1)
print(1 in s)              # True
s.discard(1)               # does not fail if missing
```

### Manual counting

```python
def frequencies(nums):
    freq = {}
    for x in nums:
        freq[x] = freq.get(x, 0) + 1
    return freq
```

### With `Counter`

```python,no_run
from collections import Counter
freq = Counter(nums)
print(freq[10])            # 0 if missing
print(freq.most_common(3)) # top 3
```

---

## 3. Solved problems

### Problem 1 — Contains duplicate

Return `True` if some element appears at least twice.

```python
def contains_duplicate(nums):
    seen = set()
    for x in nums:
        if x in seen:
            return True
        seen.add(x)
    return False

print(contains_duplicate([1, 2, 3, 1]))  # True
print(contains_duplicate([1, 2, 3]))     # False
```

- Time: O(n).
- Space: O(n).
- Alternative: `len(set(nums)) < len(nums)`, but it builds the whole set even if the duplicate is at the start.

### Problem 2 — Two Sum

Given an unordered list and a target, return the indices of two numbers that add up to the target.

```python
def two_sum(nums, target):
    seen = {}
    for i, x in enumerate(nums):
        complement = target - x
        if complement in seen:
            return [seen[complement], i]
        seen[x] = i
    return []

print(two_sum([2, 7, 11, 15], 9))  # [0, 1]
print(two_sum([3, 3], 6))          # [0, 1]
```

- Time: O(n).
- Space: O(n).
- Store the index, not just the value, because you need to return positions.
- It works with duplicates too: you store one first and then find the other.

### Problem 3 — Valid anagram

Two strings are anagrams if they have the same letters with the same frequencies.

```python
from collections import Counter

def is_anagram(a, b):
    return Counter(a) == Counter(b)

print(is_anagram("amazon", "nozama"))  # True
print(is_anagram("amazon", "amazn"))   # False
```

Without `Counter`:

```python
def is_anagram_manual(a, b):
    if len(a) != len(b):
        return False
    freq = {}
    for ch in a:
        freq[ch] = freq.get(ch, 0) + 1
    for ch in b:
        if freq.get(ch, 0) == 0:
            return False
        freq[ch] -= 1
    return True
```

- Time: O(n).
- Space: O(1) if the alphabet is fixed; O(n) in general.
- `Counter` compares frequencies; the zeros do not matter.

### Problem 4 — Group anagrams

Given a list of strings, group the ones that are anagrams of each other.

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

- Time: O(n * k log k), where `k` is the length of the longest word (because of the sort).
- Space: O(n * k).
- `tuple(sorted(word))` is hashable; `sorted(word)` (a list) is not.
- O(n * k) alternative: a key built from the count of the 26 letters, `tuple(count)`.

### Problem 5 — First non-repeating character

Return the index of the first character that appears only once, or `-1`.

```python
from collections import Counter

def first_uniq_char(s):
    freq = Counter(s)
    for i, ch in enumerate(s):
        if freq[ch] == 1:
            return i
    return -1

print(first_uniq_char("amazon"))  # 1 ('m' is the first character that appears only once)
print(first_uniq_char("aabb"))    # -1
```

- Time: O(n).
- Space: O(1) if the alphabet is fixed.
- Counting is not enough; you have to scan in order to find the first one.

### Problem 6 — Longest consecutive sequence

Given an unordered list, find the length of the longest run of consecutive integers.

```python
def longest_consecutive(nums):
    values = set(nums)
    best = 0
    for x in values:
        if x - 1 not in values:      # x is the start of a sequence
            current = x
            length = 1
            while current + 1 in values:
                current += 1
                length += 1
            best = max(best, length)
    return best

print(longest_consecutive([100, 4, 200, 1, 3, 2]))  # 4 (1,2,3,4)
print(longest_consecutive([0, 3, 7, 2, 5, 8, 4, 6, 0, 1]))  # 9
```

- Time: O(n) average. Even though there is a `while` inside a `for`, each element is visited only once as part of a sequence.
- Space: O(n).
- The condition `x - 1 not in values` avoids starting in the middle.

### Problem 7 — Subarrays that sum to `k`

```python
def subarray_sum(nums, k):
    count = 0
    prefix = 0
    seen = {0: 1}
    for x in nums:
        prefix += x
        count += seen.get(prefix - k, 0)
        seen[prefix] = seen.get(prefix, 0) + 1
    return count

print(subarray_sum([1, 1, 1], 2))  # 2
print(subarray_sum([1, -1, 0], 0)) # 3
```

- Time: O(n).
- Space: O(n).
- The dictionary stores how many times you have seen each running sum.
- It works with negatives, unlike sliding window.

### Problem 8 — Top K frequent elements

```python
from collections import Counter

def top_k_frequent(nums, k):
    return [x for x, _ in Counter(nums).most_common(k)]

print(top_k_frequent([1, 1, 1, 2, 2, 3], 2))  # [1, 2]
```

- Time: O(n + m log m), where `m` is the number of distinct values.
- Space: O(m).
- If `k` is small and `m` is large, a heap of size `k` is more efficient: O(n log k). You'll see it in lesson 12.

### Problem 9 — Pairs with difference `k`

Count how many pairs `(i, j)` satisfy `|nums[i] - nums[j]| == k`, with `i < j`.

```python
def count_pairs_with_diff(nums, k):
    freq = {}
    for x in nums:
        freq[x] = freq.get(x, 0) + 1
    count = 0
    for x in freq:
        if k > 0 and x + k in freq:
            count += freq[x] * freq[x + k]
        elif k == 0:
            count += freq[x] * (freq[x] - 1) // 2
    return count

print(count_pairs_with_diff([1, 2, 2, 1], 1))  # 4
print(count_pairs_with_diff([1, 4], 3))        # 1
print(count_pairs_with_diff([1, 1, 1], 0))     # 3
```

- Time: O(n).
- Space: O(n).
- The `k = 0` case is special: you count combinations within the same value.

---

## 4. Common mistakes

### Using a list as a key

```python,no_run
# d[[1, 2]] = 3   # TypeError: unhashable type: 'list'
d[(1, 2)] = 3      # fine
```

### Modifying a dictionary while iterating over it

```python,no_run
# WRONG
# for key in d:
#     if d[key] == 0:
#         del d[key]   # RuntimeError

# RIGHT
for key in list(d):
    if d[key] == 0:
        del d[key]
```

### Confusing `dict.get` with direct access

```python
d = {}
# print(d["x"])        # KeyError
print(d.get("x"))      # None
print(d.get("x", 0))   # 0
```

### Using `set` when you need indices

A set stores neither positions nor order. If you need the index, use a dict `value → index` or iterate with `enumerate`.

### Assuming absolute O(1)

The O(1) of a hash map is **average**. In the worst case (many collisions) it can degrade, but in Python and in the OA you can assume O(1) average.

---

## 5. Exercises

### Exercise 1 — Intersection with order

Return the intersection of two lists, keeping the order of the first one and without duplicates.

<details>
<summary>Show solution</summary>

```python
def ordered_intersection(a, b):
    set_b = set(b)
    seen = set()
    result = []
    for x in a:
        if x in set_b and x not in seen:
            result.append(x)
            seen.add(x)
    return result

print(ordered_intersection([4, 9, 5, 4], [9, 4, 9, 8, 4]))  # [4, 9]
```

- Time: O(n + m).
- Space: O(n + m).

</details>

### Exercise 2 — Are all the characters unique?

Without extra structures if you can; otherwise, use a set.

<details>
<summary>Show solution</summary>

```python
def all_unique(s):
    seen = set()
    for ch in s:
        if ch in seen:
            return False
        seen.add(ch)
    return True

print(all_unique("amazon"))  # False
print(all_unique("world"))   # True
```

- Time: O(n).
- Space: O(min(n, alphabet)).

</details>

### Exercise 3 — Maximum-sum subarray of length `k` (sliding window preview)

<details>
<summary>Show solution</summary>

```python
def max_window_sum(nums, k):
    if len(nums) < k:
        return None
    total = sum(nums[:k])
    best = total
    for i in range(k, len(nums)):
        total += nums[i] - nums[i - k]
        best = max(best, total)
    return best

print(max_window_sum([2, 1, 5, 1, 3, 2], 3))  # 9
```

- Time: O(n).
- Space: O(1).

</details>

### Exercise 4 — Count pairs with sum `k`

Count how many pairs of indices `(i, j)` with `i < j` add up to `k`.

<details>
<summary>Show solution</summary>

```python
def count_pairs_with_sum(nums, k):
    freq = {}
    count = 0
    for x in nums:
        count += freq.get(k - x, 0)
        freq[x] = freq.get(x, 0) + 1
    return count

print(count_pairs_with_sum([1, 2, 3, 4], 5))  # 2: (1,4), (2,3)
print(count_pairs_with_sum([1, 1, 1], 2))     # 3
```

- Time: O(n).
- Space: O(n).
- You count before adding the current element so you don't count a pair with itself.

</details>

---

## 6. Summary

- `dict` and `set` give O(1) average lookups.
- Key pattern: store what you have already seen to avoid a second pass.
- For frequencies: `Counter` or `dict.get`.
- For grouping: a hashable key that represents the group (`tuple(sorted(...))`).
- For subarrays with a given sum: prefix sum + a frequency dictionary.
- Careful: lists are not hashable; do not modify a dict while iterating over it.

Next: **[06 — Sliding Window](./06-sliding-window.md)**

{{#quiz ../quizzes/05-hashing.toml}}
