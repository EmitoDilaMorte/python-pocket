# Sliding Window

**Goal:** solve contiguous subarray or substring problems in O(n) by maintaining a "window" that expands and shrinks.

---

## 1. The idea

A window is a contiguous range `[left, right]`. Instead of recomputing everything for each range (O(n²)), you keep a state (sum, count, frequencies) and update only what enters and leaves.

There are two variants:

1. **Fixed window:** the size `k` is known. You advance `right` and remove `left` to keep the size.
2. **Variable window:** the size depends on a condition. You expand `right`; while the window is invalid, you advance `left`.

### Fixed window template

```python
def fixed_window(nums, k):
    total = sum(nums[:k])
    best = total
    for right in range(k, len(nums)):
        total += nums[right]          # the new one enters
        total -= nums[right - k]      # the old one leaves
        best = max(best, total)
    return best
```

### Variable window template

```python,no_run
def variable_window(nums):
    left = 0
    state = ...          # sum, frequency dict, etc.
    best = 0

    for right in range(len(nums)):
        # 1. Add nums[right] to the state
        # 2. While the window is invalid:
        #       remove nums[left] from the state
        #       left += 1
        # 3. Update the answer with right - left + 1
        pass

    return best
```

**Golden rule:** the `left` pointer never goes backwards. That is why the algorithm is O(n): each element enters and leaves the window at most once.

---

## 2. Solved problems

### Problem 1 — Maximum sum of a window of size `k`

```python
def max_window_sum(nums, k):
    if len(nums) < k:
        return None
    total = sum(nums[:k])
    best = total
    for right in range(k, len(nums)):
        total += nums[right] - nums[right - k]
        best = max(best, total)
    return best

print(max_window_sum([2, 1, 5, 1, 3, 2], 3))  # 9 (5+1+3)
```

- Time: O(n).
- Space: O(1).
- The initial sum is O(k), but the rest is O(n). Total O(n).

### Problem 2 — Longest substring without repeating characters

```python
def length_of_longest_substring(s):
    last_seen = {}
    left = 0
    best = 0
    for right, ch in enumerate(s):
        if ch in last_seen and last_seen[ch] >= left:
            left = last_seen[ch] + 1
        last_seen[ch] = right
        best = max(best, right - left + 1)
    return best

print(length_of_longest_substring("abcabcbb"))  # 3 ("abc")
print(length_of_longest_substring("bbbbb"))     # 1
print(length_of_longest_substring("pwwkew"))    # 3 ("wke")
print(length_of_longest_substring(""))          # 0
```

- Time: O(n).
- Space: O(min(n, alphabet)).
- `last_seen[ch] >= left` is the key: if the repeated character is **outside** the current window, you don't have to move `left`.
- Alternative with a `set`: if `ch in window`, advance `left` and remove characters until it is out.

### Problem 3 — Shortest subarray with sum ≥ target

```python
def min_subarray_len(target, nums):
    left = 0
    total = 0
    best = float("inf")
    for right, x in enumerate(nums):
        total += x
        while total >= target:
            best = min(best, right - left + 1)
            total -= nums[left]
            left += 1
    return 0 if best == float("inf") else best

print(min_subarray_len(7, [2, 3, 1, 2, 4, 3]))  # 2 (4+3)
print(min_subarray_len(4, [1, 4, 4]))            # 1
print(min_subarray_len(11, [1, 1, 1, 1]))        # 0
```

- Time: O(n).
- Space: O(1).
- It only works with positive numbers (with negatives the sum is not monotonic).
- Update `best` **before** removing `nums[left]`.

### Problem 4 — Character replacement to get the longest run

You may change at most `k` characters. Find the longest substring that consists of a single repeated character.

```python
def character_replacement(s, k):
    freq = {}
    left = 0
    max_freq = 0
    best = 0

    for right, ch in enumerate(s):
        freq[ch] = freq.get(ch, 0) + 1
        max_freq = max(max_freq, freq[ch])

        while (right - left + 1) - max_freq > k:
            freq[s[left]] -= 1
            left += 1

        best = max(best, right - left + 1)

    return best

print(character_replacement("AABABBA", 1))  # 4
```

- Time: O(n).
- Space: O(1) if the alphabet is fixed.
- `(window size) - (max frequency)` = characters you would have to change.
- `max_freq` is not reduced when the window shrinks; it is a valid optimization because we only care about the historical maximum.

### Problem 5 — Find all anagrams of a pattern

Given a string `s` and a pattern `p`, return the indices where an anagram of `p` starts.

```python
from collections import Counter

def find_anagrams(s, p):
    n, m = len(s), len(p)
    if m > n:
        return []

    need = Counter(p)
    window = Counter(s[:m])
    result = []

    if window == need:
        result.append(0)

    for right in range(m, n):
        window[s[right]] += 1
        left_ch = s[right - m]
        window[left_ch] -= 1
        if window[left_ch] == 0:
            del window[left_ch]

        if window == need:
            result.append(right - m + 1)

    return result

print(find_anagrams("cbaebabacd", "abc"))  # [0, 6]
```

- Time: O(n) average, because comparing a fixed-size `Counter` is O(1) in practice (bounded alphabet).
- Space: O(1) for the alphabet.
- The window always has size `m`.

### Problem 6 — Longest run of ones with `k` zeros flipped

```python
def longest_ones(nums, k):
    left = 0
    zeros = 0
    best = 0
    for right, x in enumerate(nums):
        if x == 0:
            zeros += 1
        while zeros > k:
            if nums[left] == 0:
                zeros -= 1
            left += 1
        best = max(best, right - left + 1)
    return best

print(longest_ones([1, 1, 1, 0, 0, 0, 1, 1, 1, 1, 0], 2))  # 6
print(longest_ones([0, 0, 1, 1, 0, 0, 1, 1, 1, 0, 1, 1, 0, 0, 0, 1, 1, 1, 1], 3))  # 10
```

- Time: O(n).
- Space: O(1).
- The window is valid if it has at most `k` zeros.

### Problem 7 (challenge) — Minimum Window Substring

Find the shortest substring of `s` that contains every character of `t`.

```python
from collections import Counter

def min_window(s, t):
    if not s or not t:
        return ""

    need = Counter(t)
    missing = len(t)
    left = 0
    best_start = 0
    best_len = float("inf")

    for right, ch in enumerate(s):
        if need[ch] > 0:
            missing -= 1
        need[ch] -= 1

        while missing == 0:
            if right - left + 1 < best_len:
                best_start = left
                best_len = right - left + 1

            need[s[left]] += 1
            if need[s[left]] > 0:
                missing += 1
            left += 1

    return "" if best_len == float("inf") else s[best_start:best_start + best_len]

print(min_window("ADOBECODEBANC", "ABC"))  # "BANC"
```

- Time: O(n + m).
- Space: O(alphabet).
- `need[ch]` can go negative for characters you have in excess; that is fine.
- It is a hard problem; understand the idea, don't memorize it.

---

## 3. Common mistakes

| Mistake | Consequence | Fix |
|-------|--------------|------------|
| Using `if` instead of `while` to shrink | The window may stay invalid | Use `while` |
| Updating the answer before shrinking | Wrong size | Shrink first, then measure |
| Forgetting to remove the element leaving the window | Inflated counts | Update the state when you move `left` |
| Moving `left` backwards | O(n²) or an infinite loop | `left` only moves forward |
| Using sliding window with negatives | The sum stops being monotonic | Use prefix sums + hash map |
| Not handling `k > len(nums)` | Invalid index | Validate at the start |

---

## 4. Exercises

### Exercise 1 — Maximum average of a window of size `k`

<details>
<summary>Show solution</summary>

```python
def max_average(nums, k):
    total = sum(nums[:k])
    best = total / k
    for right in range(k, len(nums)):
        total += nums[right] - nums[right - k]
        best = max(best, total / k)
    return best

print(max_average([1, 12, -5, -6, 50, 3], 4))  # 12.75
```

- Time: O(n).
- Space: O(1).

</details>

### Exercise 2 — Longest subarray with sum ≤ target

(assumes positive numbers)

<details>
<summary>Show solution</summary>

```python
def longest_subarray_at_most(nums, target):
    left = 0
    total = 0
    best = 0
    for right, x in enumerate(nums):
        total += x
        while total > target:
            total -= nums[left]
            left += 1
        best = max(best, right - left + 1)
    return best

print(longest_subarray_at_most([1, 2, 1, 1, 1, 3, 2], 5))  # 4
```

- Time: O(n).
- Space: O(1).
- With negatives it does not work; use prefix sums and a hash map.

</details>

### Exercise 3 — Count subarrays with product < `k`

(assumes positive integers)

<details>
<summary>Show solution</summary>

```python
def num_subarrays_product_less_than_k(nums, k):
    if k <= 1:
        return 0
    left = 0
    product = 1
    count = 0
    for right, x in enumerate(nums):
        product *= x
        while product >= k:
            product //= nums[left]
            left += 1
        count += right - left + 1
    return count

print(num_subarrays_product_less_than_k([10, 5, 2, 6], 100))  # 8
```

- Time: O(n).
- Space: O(1).
- Each time the window is valid, every subarray that ends at `right` and starts anywhere from `left` to `right` is valid: `right - left + 1`.

</details>

---

## 5. Summary

- Fixed window: keep the size `k` by subtracting the one that leaves.
- Variable window: expand with `right`, shrink with `while` until it is valid.
- `left` never goes backwards → O(n).
- Sliding window requires monotonicity (positive sums, an accumulating condition).
- For negatives, or for "how many subarrays sum to k", use prefix sums + hash map.
- Update the answer after validating the window.

Next: **[07 — Stacks and Queues](./07-stacks-and-queues.md)**

{{#quiz ../quizzes/06-sliding-window.toml}}
