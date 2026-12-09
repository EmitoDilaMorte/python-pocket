# Arrays and Strings

**Goal:** solve the most common array and string problems with two base techniques: **two pointers** and **prefix sums**.

Arrays/strings are the most frequent topic in the OA. Many "hard" problems are actually one of these patterns with an Amazon story on top.

---

## 1. Refresher: lists and strings in Python

```python
nums = [3, 1, 4, 1, 5]
print(nums[0])        # 3
print(nums[-1])       # 5
print(len(nums))      # 5

s = "amazon"
print(s[2])           # a
print(len(s))         # 6
```

A string is immutable; a list is not. If you need to modify a string, convert it to a list:

```python
chars = list("amazon")
chars[0] = "A"
s = "".join(chars)    # "Amazon"
```

### Basic traversal

```python
def sum_all(nums):
    total = 0
    for x in nums:
        total += x
    return total

def count_greater(nums, limit):
    total = 0
    for x in nums:
        if x > limit:
            total += 1
    return total
```

Complexity: O(n) time, O(1) space.

---

## 2. Two pointers

The idea: instead of two nested loops, you move two indices cleverly. It reduces O(n²) to O(n).

### Variant A: pointers at opposite ends

Used when the list is **sorted** or when you want to compare from both sides.

```python
def is_palindrome(s):
    i, j = 0, len(s) - 1
    while i < j:
        if s[i] != s[j]:
            return False
        i += 1
        j -= 1
    return True

print(is_palindrome("racecar"))  # True
print(is_palindrome("amazon"))   # False
```

### Variant B: pointers in the same direction

Used to "write" into the list while you "read" with another index. Typical for removing duplicates or moving zeroes.

```python
def remove_duplicates(nums):
    if not nums:
        return 0
    write = 1
    for read in range(1, len(nums)):
        if nums[read] != nums[write - 1]:
            nums[write] = nums[read]
            write += 1
    return write
```

### Variant C: slow and fast pointer

To detect cycles or find the middle (you will see it in linked lists and in some arrays).

```python
def middle(nums):
    slow = fast = 0
    while fast < len(nums) and fast + 1 < len(nums):
        slow += 1
        fast += 2
    return nums[slow]
```

---

## 3. Prefix sums

If you are going to compute many range sums `[l, r]`, precompute the cumulative sums once:

```python
nums = [2, 4, 1, 3]

prefix = [0] * (len(nums) + 1)
for i, x in enumerate(nums):
    prefix[i + 1] = prefix[i] + x

print(prefix)  # [0, 2, 6, 7, 10]

def range_sum(l, r):   # inclusive
    return prefix[r + 1] - prefix[l]

print(range_sum(1, 2))  # 4 + 1 = 5
```

- Build: O(n).
- Each query: O(1).
- Space: O(n).

Without prefix sums, each query would be O(n); with many queries, the difference is huge.

### Variant with a hash map

For "how many subarrays sum to `k`?", you combine prefix sums with a dictionary of frequencies. You see it in problem 9 and in the hashing lesson.

---

## 4. Solved problems

### Problem 1 — Reverse a string in place

Given an array of characters `s`, reverse it by modifying it in place.

```python
def reverse_string(s):
    left, right = 0, len(s) - 1
    while left < right:
        s[left], s[right] = s[right], s[left]
        left += 1
        right -= 1

chars = list("amazon")
reverse_string(chars)
print("".join(chars))  # "nozama"
```

- Time: O(n).
- Space: O(1).
- Common mistake: using `for i in range(len(s))` and forgetting that you are swapping twice.

### Problem 2 — Valid palindrome

Ignore spaces, punctuation and case. Return `True` if it reads the same forwards and backwards.

```python
def is_palindrome(s):
    i, j = 0, len(s) - 1
    while i < j:
        while i < j and not s[i].isalnum():
            i += 1
        while i < j and not s[j].isalnum():
            j -= 1
        if s[i].lower() != s[j].lower():
            return False
        i += 1
        j -= 1
    return True

print(is_palindrome("A man, a plan, a canal: Panama"))  # True
print(is_palindrome("race a car"))                       # False
```

- Time: O(n).
- Space: O(1).
- Simple alternative: clean the string with a comprehension and compare with `[::-1]`, O(n) space.

### Problem 3 — Two Sum II (sorted list)

Given a **sorted** list and a target, return the indices of the two numbers that sum to the target.

```python
def two_sum_sorted(nums, target):
    left, right = 0, len(nums) - 1
    while left < right:
        total = nums[left] + nums[right]
        if total == target:
            return [left, right]
        elif total < target:
            left += 1
        else:
            right -= 1
    return []

print(two_sum_sorted([2, 7, 11, 15], 9))  # [0, 1]
```

- Time: O(n).
- Space: O(1).
- Why does it work? If the sum is too small, you move the left pointer right (increasing). If it is too large, you move the right one left (decreasing).

### Problem 4 — Remove duplicates from a sorted list

Return `k`, the number of unique elements, and leave the first `k` elements of `nums` holding the unique values.

```python
def remove_duplicates(nums):
    if not nums:
        return 0
    write = 1
    for read in range(1, len(nums)):
        if nums[read] != nums[write - 1]:
            nums[write] = nums[read]
            write += 1
    return write

nums = [1, 1, 2, 2, 3]
k = remove_duplicates(nums)
print(k, nums[:k])  # 3 [1, 2, 3]
```

- Time: O(n).
- Space: O(1).
- `write` points to the next free position; `read` looks for the next different value.

### Problem 5 — Move zeroes to the end

Move every `0` to the end while keeping the order of the other elements, in place.

```python
def move_zeroes(nums):
    write = 0
    for x in nums:
        if x != 0:
            nums[write] = x
            write += 1
    while write < len(nums):
        nums[write] = 0
        write += 1

nums = [0, 1, 0, 3, 12]
move_zeroes(nums)
print(nums)  # [1, 3, 12, 0, 0]
```

- Time: O(n).
- Space: O(1).
- Don't use `remove(0)` inside a loop: it is O(n) each time and it can skip elements.

### Problem 6 — Running Sum

Return a list where `result[i] = sum(nums[0..i])`.

```python
def running_sum(nums):
    total = 0
    result = []
    for x in nums:
        total += x
        result.append(total)
    return result

print(running_sum([1, 2, 3, 4]))  # [1, 3, 6, 10]
```

- Time: O(n).
- Space: O(n) because of the output; O(1) extra.

### Problem 7 — Pivot Index

Find the index where the sum of the left side equals the sum of the right side. If it does not exist, return `-1`.

```python
def pivot_index(nums):
    total = sum(nums)
    left = 0
    for i, x in enumerate(nums):
        if left == total - left - x:
            return i
        left += x
    return -1

print(pivot_index([1, 7, 3, 6, 5, 6]))  # 3
print(pivot_index([1, 2, 3]))            # -1
```

- Time: O(n).
- Space: O(1).
- Don't compute the right sum with an inner loop; use `total - left - x`.

### Problem 8 — Product except self

Return an array where `result[i]` is the product of all the elements except `nums[i]`, without using division.

```python
def product_except_self(nums):
    n = len(nums)
    result = [1] * n

    left = 1
    for i in range(n):
        result[i] = left
        left *= nums[i]

    right = 1
    for i in range(n - 1, -1, -1):
        result[i] *= right
        right *= nums[i]

    return result

print(product_except_self([1, 2, 3, 4]))  # [24, 12, 8, 6]
```

- Time: O(n).
- Space: O(n) because of the output; O(1) extra.
- First pass: product of everything to the left. Second: multiply by everything to the right.

### Problem 9 — Subarrays that sum to `k`

Count how many contiguous subarrays sum to exactly `k`.

```python
def subarray_sum(nums, k):
    count = 0
    prefix = 0
    seen = {0: 1}   # sum 0 seen once (empty subarray)
    for x in nums:
        prefix += x
        count += seen.get(prefix - k, 0)
        seen[prefix] = seen.get(prefix, 0) + 1
    return count

print(subarray_sum([1, 1, 1], 2))  # 2
print(subarray_sum([1, 2, 3], 3))  # 2
```

- Time: O(n).
- Space: O(n).
- Idea: if the cumulative sum up to `i` is `prefix`, a subarray ending at `i` sums to `k` if you have seen `prefix - k` before.
- This problem combines prefix sums + hash map. It is an Amazon classic.

### Problem 10 — Maximum subarray sum (Kadane)

Find the maximum sum of a non-empty contiguous subarray.

```python
def max_subarray(nums):
    best = current = nums[0]
    for x in nums[1:]:
        current = max(x, current + x)
        best = max(best, current)
    return best

print(max_subarray([-2, 1, -3, 4, -1, 2, 1, -5, 4]))  # 6
```

- Time: O(n).
- Space: O(1).
- `current` is the best sum that ends at the current position. If adding the previous one makes it worse, you start over at `x`.

---

## 5. Common mistakes

| Mistake | Example | Fix |
|-------|---------|------------|
| Index out of range | `while i <= len(nums)` | Use `< len(nums)` |
| Infinite loop | Not moving `i` or `j` | Make sure every iteration advances |
| Forgetting the empty case | `nums[0]` with `[]` | `if not nums: return ...` |
| Modifying the list while traversing it | `for x in nums: nums.remove(x)` | Use another index or build a new list |
| Confusing index with value | `for i in nums` | `for i in range(len(nums))` or `enumerate` |
| Wrong range sum | `prefix[r] - prefix[l]` | `prefix[r + 1] - prefix[l]` |
| Not considering negatives | Kadane with `best = 0` | Initialize with `nums[0]` |

---

## 6. Exercises

### Exercise 1 — Compress a string

Implement basic compression: `"aaabbbccc"` → `"a3b3c3"`. If the result is not shorter, return the original.

<details>
<summary>Show solution</summary>

```python
def compress(s):
    if not s:
        return s
    parts = []
    current = s[0]
    count = 1
    for ch in s[1:]:
        if ch == current:
            count += 1
        else:
            parts.append(current + str(count))
            current = ch
            count = 1
    parts.append(current + str(count))
    compressed = "".join(parts)
    return compressed if len(compressed) < len(s) else s

print(compress("aaabbbccc"))  # "a3b3c3"
print(compress("abc"))        # "abc"
```

- Time: O(n).
- Space: O(n).

</details>

### Exercise 2 — Intersection of two lists

Return the elements that appear in both lists, without duplicates.

<details>
<summary>Show solution</summary>

```python
def intersection(a, b):
    return list(set(a) & set(b))

print(intersection([1, 2, 2, 3], [2, 3, 4]))  # [2, 3] (order may vary)
```

- Time: O(n + m) on average.
- Space: O(n + m).
- If you need to preserve order, traverse one list and use a set of the other one.

</details>

### Exercise 3 — Check whether a list is a rotation of another

`"waterbottle"` is a rotation of `"erbottlewat"`. Solve it with strings.

<details>
<summary>Show solution</summary>

```python
def is_rotation(a, b):
    if len(a) != len(b):
        return False
    return b in (a + a)

print(is_rotation("waterbottle", "erbottlewat"))  # True
print(is_rotation("amazon", "amazno"))            # False
```

- Time: O(n) average (the substring search).
- Space: O(n) because of `a + a`.
- Idea: any rotation of `a` is a substring of `a + a`.

</details>

### Exercise 4 — Maximum product of two numbers

Return the largest possible product of two elements of a list.

<details>
<summary>Show solution</summary>

```python
def max_product(nums):
    if len(nums) < 2:
        return None
    max1 = max2 = float("-inf")
    min1 = min2 = float("inf")
    for x in nums:
        if x > max1:
            max2, max1 = max1, x
        elif x > max2:
            max2 = x
        if x < min1:
            min2, min1 = min1, x
        elif x < min2:
            min2 = x
    return max(max1 * max2, min1 * min2)

print(max_product([1, 10, 2, 6, 5]))   # 60
print(max_product([-10, -3, 5, 2]))    # 30
```

- Time: O(n).
- Space: O(1).
- The maximum product can come from the two largest positives or the two smallest negatives.

</details>

---

## 7. Summary

- Two pointers turns O(n²) into O(n) when there is order or a monotonic condition.
- Opposite pointers: palindromes, sorted two sum.
- Pointers in the same direction: remove duplicates, move zeroes.
- Prefix sums answer range queries in O(1).
- Prefix + hash map counts subarrays with sum `k`.
- Kadane finds the maximum subarray sum in O(n).
- Always test: empty, one element, all equal, negatives, duplicates.

Next: **[05 — Hashing](./05-hashing.md)**

{{#quiz ../quizzes/04-arrays-and-strings.toml}}
