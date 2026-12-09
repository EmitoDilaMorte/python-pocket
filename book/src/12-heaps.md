# Heaps

**Goal:** use `heapq` to keep the minimum/maximum of a dynamic set and solve Top K, kth largest, merge k lists and median problems.

---

## 1. What a heap is

A **heap** is a partially ordered binary tree that lets you:

- See the minimum (or maximum) in O(1).
- Insert in O(log n).
- Extract the minimum (or maximum) in O(log n).

In Python, `heapq` implements a **min-heap** on top of a list. It is not a separate class: you use a list and the `heapq` functions.

```python
import heapq

nums = [5, 1, 3]
heapq.heapify(nums)      # O(n), turns the list into a heap
print(nums[0])           # 1, the minimum

heapq.heappush(nums, 2)  # O(log n)
print(heapq.heappop(nums))  # 1, extracts the minimum
print(heapq.heappop(nums))  # 2
```

> `nums[0]` is the minimum, but the rest of the list is **not fully sorted**. Don't read `nums[1]` expecting the second smallest.

### Max-heap with negatives

Python has no max-heap. Store the negated values:

```python,no_run
max_heap = []
for x in [5, 1, 3]:
    heapq.heappush(max_heap, -x)

print(-heapq.heappop(max_heap))  # 5
print(-heapq.heappop(max_heap))  # 3
```

### Top K with `nlargest` / `nsmallest`

```python,no_run
nums = [5, 1, 9, 3, 7]
print(heapq.nlargest(2, nums))   # [9, 7]
print(heapq.nsmallest(2, nums))  # [1, 3]
```

For small `k` and large `n`, `nlargest`/`nsmallest` use a heap of size `k`: O(n log k).

---

## 2. When to use a heap

- "The k-th largest/smallest".
- "The k most frequent / closest / largest".
- "Merge k sorted lists".
- "Median of a stream".
- "Next most prioritized task".
- Dijkstra (shortest path with weights).

**Don't** use a heap if you only need to sort once: `sorted()` is O(n log n) and simpler. A heap shines when the data arrives a little at a time or you only need the first `k`.

---

## 3. Solved problems

### Problem 1 — Kth largest

```python
import heapq

def find_kth_largest(nums, k):
    heap = []   # min-heap of size k
    for x in nums:
        heapq.heappush(heap, x)
        if len(heap) > k:
            heapq.heappop(heap)
    return heap[0]

print(find_kth_largest([3, 2, 1, 5, 6, 4], 2))  # 5
print(find_kth_largest([3, 2, 3, 1, 2, 4, 5, 5, 6], 4))  # 4
```

- Time: O(n log k).
- Space: O(k).
- You keep the `k` largest; the smallest of them is the kth largest.
- Alternative: `heapq.nlargest(k, nums)[-1]`, also O(n log k).

### Problem 2 — Top K frequent

```python
from collections import Counter
import heapq

def top_k_frequent(nums, k):
    freq = Counter(nums)
    heap = []

    for value, count in freq.items():
        heapq.heappush(heap, (count, value))
        if len(heap) > k:
            heapq.heappop(heap)

    return [value for _, value in heap]

print(top_k_frequent([1, 1, 1, 2, 2, 3], 2))  # [2, 1] (order may vary)
```

- Time: O(n log k).
- Space: O(n) for the `Counter` + O(k) for the heap.
- The heap stores `(frequency, value)`; the minimum is the least frequent one, and you evict it once you exceed `k`.
- If the order of the answer matters, sort at the end.

### Problem 3 — Merge k sorted lists

> Reuse the `ListNode` class from lesson 09.

```python,no_run
import heapq

def merge_k_lists(lists):
    heap = []
    for i, node in enumerate(lists):
        if node:
            heapq.heappush(heap, (node.val, i, node))

    dummy = ListNode(0)
    tail = dummy

    while heap:
        value, i, node = heapq.heappop(heap)
        tail.next = node
        tail = tail.next
        if node.next:
            heapq.heappush(heap, (node.next.val, i, node.next))

    return dummy.next
```

- Time: O(N log k), where `N` is the total number of nodes and `k` the number of lists.
- Space: O(k).
- The index `i` breaks ties between equal values; otherwise Python would try to compare nodes and fail.
- This pattern also works for merging k arrays.

### Problem 4 — Median of a stream

```python
import heapq

class MedianFinder:
    def __init__(self):
        self.small = []   # max-heap (negated)
        self.large = []   # min-heap

    def add_num(self, num):
        heapq.heappush(self.small, -num)
        heapq.heappush(self.large, -heapq.heappop(self.small))

        if len(self.large) > len(self.small):
            heapq.heappush(self.small, -heapq.heappop(self.large))

    def find_median(self):
        if len(self.small) > len(self.large):
            return -self.small[0]
        return (-self.small[0] + self.large[0]) / 2

mf = MedianFinder()
for x in [1, 2, 3]:
    mf.add_num(x)
    print(mf.find_median())  # 1, 1.5, 2
```

- `add_num`: O(log n).
- `find_median`: O(1).
- Space: O(n).
- `small` holds the lower half (max-heap via negation); `large` holds the upper half.
- The size difference is at most 1.

### Problem 5 — Points closest to the origin

```python
import heapq

def k_closest(points, k):
    heap = []   # max-heap of size k, using negative distance

    for x, y in points:
        distance = x * x + y * y
        heapq.heappush(heap, (-distance, x, y))
        if len(heap) > k:
            heapq.heappop(heap)

    return [[x, y] for _, x, y in heap]

print(k_closest([[1, 3], [-2, 2]], 1))  # [[-2, 2]]
```

- Time: O(n log k).
- Space: O(k).
- No square root needed: comparing squared distances is enough.

---

## 4. Common mistakes

| Mistake | Consequence | Fix |
|---------|-------------|-----|
| Treating `heapq` as a max-heap | You extract the minimum | Use negatives |
| Assuming the heap is sorted | `heap[1]` is not the second smallest | Use `heappop` or `nlargest` |
| Pushing nodes/objects blindly | `TypeError` when comparing | Use `(value, index, object)` tuples |
| `heapq.heapify` on a tuple | It doesn't work | Use a list |
| Changing the first element without `heapify` | The property breaks | Rebuild it or use `heappush/pop` |
| Using a heap for everything | Slower and more complex | If you sort once, use `sorted` |

---

## 5. Exercises

### Exercise 1 — Last stone weight

You have stones with weights. In each round you take the two heaviest and smash them together: if they are equal, they disappear; otherwise the difference remains. Return the weight of the last stone (or 0).

<details>
<summary>Show solution</summary>

```python
import heapq

def last_stone_weight(stones):
    heap = [-s for s in stones]
    heapq.heapify(heap)

    while len(heap) > 1:
        a = -heapq.heappop(heap)
        b = -heapq.heappop(heap)
        if a != b:
            heapq.heappush(heap, -(a - b))

    return -heap[0] if heap else 0

print(last_stone_weight([2, 7, 4, 1, 8, 1]))  # 1
```

- Time: O(n log n).
- Space: O(n).

</details>

### Exercise 2 — Sort by frequency

Sort a string by the descending frequency of its characters.

<details>
<summary>Show solution</summary>

```python
from collections import Counter
import heapq

def frequency_sort(s):
    freq = Counter(s)
    heap = [(-count, ch) for ch, count in freq.items()]
    heapq.heapify(heap)

    parts = []
    while heap:
        count, ch = heapq.heappop(heap)
        parts.append(ch * -count)

    return "".join(parts)

print(frequency_sort("tree"))  # "eert" or "eetr"
```

- Time: O(n + m log m), where `m` is the number of distinct characters.
- Space: O(n).

</details>

### Exercise 3 — K pairs with the smallest sums

Given two sorted arrays, return the `k` pairs `(u, v)` with the smallest sums.

<details>
<summary>Show solution</summary>

```python
import heapq

def k_smallest_pairs(nums1, nums2, k):
    if not nums1 or not nums2 or k == 0:
        return []

    heap = [(nums1[0] + nums2[0], 0, 0)]
    visited = {(0, 0)}
    result = []

    while heap and len(result) < k:
        total, i, j = heapq.heappop(heap)
        result.append([nums1[i], nums2[j]])

        if i + 1 < len(nums1) and (i + 1, j) not in visited:
            visited.add((i + 1, j))
            heapq.heappush(heap, (nums1[i + 1] + nums2[j], i + 1, j))
        if j + 1 < len(nums2) and (i, j + 1) not in visited:
            visited.add((i, j + 1))
            heapq.heappush(heap, (nums1[i] + nums2[j + 1], i, j + 1))

    return result

print(k_smallest_pairs([1, 7, 11], [2, 4, 6], 3))
# [[1, 2], [1, 4], [1, 6]]
```

- Time: O(k log k).
- Space: O(k).
- It is a BFS over the implicit grid of sums; the heap always pops the smallest one.

</details>

---

## 6. Summary

- `heapq` is a min-heap; for a maximum, use negatives.
- `heapify` is O(n); `heappush`/`heappop` are O(log n).
- Top K: keep a heap of size `k`, O(n log k).
- Kth largest: min-heap of size `k`; `heap[0]` is the answer.
- Merge k lists: heap with `(value, index, node)`.
- Median: two heaps, one for the lower half and one for the upper half.
- Don't assume the heap is sorted.

Next: **[13 — Greedy](./13-greedy.md)**

{{#quiz ../quizzes/12-heaps.toml}}
