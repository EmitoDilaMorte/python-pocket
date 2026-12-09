# Sorting and Binary Search

**Goal:** sort with custom criteria and write correct binary searches, including "search for the answer".

---

## 1. Sorting in Python

```python
nums = [3, 1, 4, 1, 5]
nums.sort()                 # in place
ordered = sorted(nums)      # new list
```

Complexity: O(n log n). It is one of the best "first steps" for many problems: sorting simplifies searching, intervals and duplicates.

### Sorting with a custom key

```python
words = ["bbb", "a", "cc"]
words.sort(key=len)                     # by length
words.sort(key=lambda w: -len(w))       # length descending
words.sort(key=lambda w: (len(w), w))   # length, then alphabetical
```

### Sorting tuples / intervals

```python
intervals = [[5, 7], [1, 3], [2, 6]]
intervals.sort(key=lambda x: x[0])   # by start
intervals.sort(key=lambda x: x[1])   # by end
```

### Stability

If two elements tie on the `key`, they keep their original order. That lets you sort by one criterion and then by another in a stable way.

---

## 2. Binary search

It only works if the sequence is **sorted** (or if the condition is monotonic). At each step you discard half.

### Template 1: exact search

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

print(binary_search([1, 3, 5, 7, 9], 7))  # 3
print(binary_search([1, 3, 5, 7, 9], 4))  # -1
```

- Time: O(log n).
- Space: O(1).
- `lo <= hi` because the range is inclusive.

### Template 2: lower bound (first index ≥ target)

```python
def lower_bound(nums, target):
    lo, hi = 0, len(nums)          # hi is exclusive
    while lo < hi:
        mid = (lo + hi) // 2
        if nums[mid] < target:
            lo = mid + 1
        else:
            hi = mid
    return lo

print(lower_bound([1, 3, 3, 5, 7], 3))  # 1
print(lower_bound([1, 3, 3, 5, 7], 4))  # 3
print(lower_bound([1, 3, 3, 5, 7], 8))  # 5
```

- `hi` is exclusive, which is why you use `lo < hi` and `hi = len(nums)`.
- It returns `len(nums)` if every element is smaller than `target`.

### Template 3: upper bound (first index > target)

```python
def upper_bound(nums, target):
    lo, hi = 0, len(nums)
    while lo < hi:
        mid = (lo + hi) // 2
        if nums[mid] <= target:
            lo = mid + 1
        else:
            hi = mid
    return lo

print(upper_bound([1, 3, 3, 5, 7], 3))  # 3
```

The only difference from lower bound is `<=` instead of `<`.

### Template 4: search the answer space

You are not looking for an index in an array; you are looking for the **minimum value** that satisfies a monotonic condition.

```python
def binary_search_answer(lo, hi, feasible):
    while lo < hi:
        mid = (lo + hi) // 2
        if feasible(mid):
            hi = mid       # mid can be the answer
        else:
            lo = mid + 1   # mid does not work
    return lo
```

This is the template that shows up most in "minimize the maximum" or "maximize the minimum" problems.

---

## 3. Solved problems

### Problem 1 — Merge Intervals

Merge overlapping intervals.

```python
def merge(intervals):
    intervals.sort(key=lambda x: x[0])
    result = []

    for start, end in intervals:
        if not result or start > result[-1][1]:
            result.append([start, end])
        else:
            result[-1][1] = max(result[-1][1], end)

    return result

print(merge([[1, 3], [2, 6], [8, 10], [15, 18]]))
# [[1, 6], [8, 10], [15, 18]]
print(merge([[1, 4], [4, 5]]))
# [[1, 5]]
```

- Time: O(n log n) because of the sort.
- Space: O(n) for the output.
- Sort by start; if the next one starts before the last one ends, they overlap.
- `start > last_end` means there is a gap; if it is `<=`, they merge (this includes the case where they touch at a single point).

### Problem 2 — Insert Interval

Insert an interval into a sorted list and merge if needed.

```python
def insert(intervals, new_interval):
    result = []
    i = 0
    n = len(intervals)

    # 1. Intervals that end before the new one starts
    while i < n and intervals[i][1] < new_interval[0]:
        result.append(intervals[i])
        i += 1

    # 2. Merge the ones that overlap with the new one
    start, end = new_interval
    while i < n and intervals[i][0] <= end:
        start = min(start, intervals[i][0])
        end = max(end, intervals[i][1])
        i += 1
    result.append([start, end])

    # 3. Append the rest
    while i < n:
        result.append(intervals[i])
        i += 1

    return result

print(insert([[1, 3], [6, 9]], [2, 5]))
# [[1, 5], [6, 9]]
```

- Time: O(n).
- Space: O(n).

### Problem 3 — Search Insert Position

Return the index where `target` should be inserted to keep the order.

```python
def search_insert(nums, target):
    lo, hi = 0, len(nums)
    while lo < hi:
        mid = (lo + hi) // 2
        if nums[mid] < target:
            lo = mid + 1
        else:
            hi = mid
    return lo

print(search_insert([1, 3, 5, 6], 5))  # 2
print(search_insert([1, 3, 5, 6], 2))  # 1
print(search_insert([1, 3, 5, 6], 7))  # 4
```

- It is exactly `lower_bound`.

### Problem 4 — First and last position of an element

```python
def search_range(nums, target):
    def bound(target, first):
        lo, hi = 0, len(nums)
        while lo < hi:
            mid = (lo + hi) // 2
            if nums[mid] < target or (not first and nums[mid] == target):
                lo = mid + 1
            else:
                hi = mid
        return lo

    start = bound(target, True)
    if start == len(nums) or nums[start] != target:
        return [-1, -1]

    end = bound(target, False) - 1
    return [start, end]

print(search_range([5, 7, 7, 8, 8, 10], 8))  # [3, 4]
print(search_range([5, 7, 7, 8, 8, 10], 6))  # [-1, -1]
```

- Time: O(log n).
- Space: O(1).

### Problem 5 — Search in a rotated array

```python
def search_rotated(nums, target):
    lo, hi = 0, len(nums) - 1
    while lo <= hi:
        mid = (lo + hi) // 2
        if nums[mid] == target:
            return mid

        if nums[lo] <= nums[mid]:          # left half is sorted
            if nums[lo] <= target < nums[mid]:
                hi = mid - 1
            else:
                lo = mid + 1
        else:                               # right half is sorted
            if nums[mid] < target <= nums[hi]:
                lo = mid + 1
            else:
                hi = mid - 1

    return -1

print(search_rotated([4, 5, 6, 7, 0, 1, 2], 0))  # 4
print(search_rotated([4, 5, 6, 7, 0, 1, 2], 3))  # -1
```

- Time: O(log n).
- Space: O(1).
- At each step at least one half is sorted. Decide which half to search.

### Problem 6 — Koko Eating Bananas (binary search on the answer)

Koko has `piles` of bananas and `h` hours. She eats at a speed of `k` bananas per hour; in each hour she picks one pile and eats up to `k`. What is the minimum speed to finish within `h` hours?

```python
def min_eating_speed(piles, h):
    def hours_needed(speed):
        total = 0
        for p in piles:
            total += (p + speed - 1) // speed   # ceil(p / speed)
        return total

    lo, hi = 1, max(piles)
    while lo < hi:
        mid = (lo + hi) // 2
        if hours_needed(mid) <= h:
            hi = mid          # mid works; try slower
        else:
            lo = mid + 1      # mid is too slow
    return lo

print(min_eating_speed([3, 6, 7, 11], 8))  # 4
print(min_eating_speed([30, 11, 23, 4, 20], 5))  # 30
```

- Time: O(n log(max(piles))).
- Space: O(1).
- The condition is monotonic: if a speed works, any higher speed works too.
- `(p + k - 1) // k` is the ceiling of `p / k` using integers.

### Problem 7 — Ship Packages Within D Days

```python
def ship_within_days(weights, days):
    def can_ship(capacity):
        days_used = 1
        current = 0
        for w in weights:
            if current + w > capacity:
                days_used += 1
                current = 0
            current += w
        return days_used <= days

    lo, hi = max(weights), sum(weights)
    while lo < hi:
        mid = (lo + hi) // 2
        if can_ship(mid):
            hi = mid
        else:
            lo = mid + 1
    return lo

print(ship_within_days([1, 2, 3, 4, 5, 6, 7, 8, 9, 10], 5))  # 15
```

- Time: O(n log(sum(weights))).
- Space: O(1).
- The lower bound is the heaviest package (you cannot split it); the upper bound is the total sum (everything in one day).

---

## 4. Common mistakes

| Mistake | Consequence | Fix |
|-------|--------------|------------|
| `while lo < hi` with an inclusive range | You skip the last element | Use `<=` for exact search |
| `hi = mid` with `hi = len(nums) - 1` | Infinite loop | Use an exclusive `hi` or `mid - 1` |
| Not updating `lo`/`hi` | Infinite loop | Every branch must shrink the range |
| Searching in unsorted data | Wrong result | Sort first or use a hash map |
| `mid = (lo + hi) // 2` with huge integers | Not a problem in Python | In other languages, use `lo + (hi - lo) // 2` |
| Forgetting the case where `target` is out of range | Invalid index | Validate after `lower_bound` |
| Sorting and mutating the input by accident | Side effects | Use `sorted()` if you must not mutate |

---

## 5. Exercises

### Exercise 1 — Integer square root

Return the integer part of `sqrt(x)` without using `math.sqrt`.

<details>
<summary>Show solution</summary>

```python
def my_sqrt(x):
    if x < 2:
        return x
    lo, hi = 1, x // 2
    while lo <= hi:
        mid = (lo + hi) // 2
        if mid * mid == x:
            return mid
        elif mid * mid < x:
            lo = mid + 1
        else:
            hi = mid - 1
    return hi

print(my_sqrt(8))   # 2
print(my_sqrt(16))  # 4
```

- Time: O(log x).
- Space: O(1).

</details>

### Exercise 2 — Minimum in a rotated array

<details>
<summary>Show solution</summary>

```python
def find_min(nums):
    lo, hi = 0, len(nums) - 1
    while lo < hi:
        mid = (lo + hi) // 2
        if nums[mid] > nums[hi]:
            lo = mid + 1
        else:
            hi = mid
    return nums[lo]

print(find_min([4, 5, 6, 7, 0, 1, 2]))  # 0
print(find_min([3, 4, 5, 1, 2]))        # 1
```

- Time: O(log n).
- Space: O(1).
- Compare with `nums[hi]`: if the middle is greater, the minimum is on the right; otherwise it is on the left (including `mid`).

</details>

### Exercise 3 — Count occurrences

Count how many times `target` appears in a sorted list in O(log n).

<details>
<summary>Show solution</summary>

```python
def count_occurrences(nums, target):
    def lower(target):
        lo, hi = 0, len(nums)
        while lo < hi:
            mid = (lo + hi) // 2
            if nums[mid] < target:
                lo = mid + 1
            else:
                hi = mid
        return lo

    def upper(target):
        lo, hi = 0, len(nums)
        while lo < hi:
            mid = (lo + hi) // 2
            if nums[mid] <= target:
                lo = mid + 1
            else:
                hi = mid
        return lo

    return max(0, upper(target) - lower(target))

print(count_occurrences([1, 2, 2, 2, 3], 2))  # 3
print(count_occurrences([1, 2, 3], 4))        # 0
```

- Time: O(log n).
- Space: O(1).

</details>

---

## 6. Summary

- Sorting costs O(n log n) and simplifies many problems.
- Use `key=lambda` for custom criteria.
- Exact search: `lo <= hi`, `hi = mid - 1`.
- Lower/upper bound: `lo < hi`, exclusive `hi`, `hi = mid`.
- Binary search on the answer: look for the minimum value that satisfies a monotonic condition.
- Always define `lo`, `hi` and the stopping condition properly.

Next: **[09 — Linked Lists](./09-linked-lists.md)**

{{#quiz ../quizzes/08-sorting-and-binary-search.toml}}
