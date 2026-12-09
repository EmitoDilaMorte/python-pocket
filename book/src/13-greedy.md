# Greedy

**Goal:** recognize when picking the best local option produces the best global solution, and when it does **not** work.

---

## 1. The idea

A greedy algorithm makes the decision that looks best **right now**, without looking at all combinations. It is fast and simple, but it is only correct when the problem has certain properties.

Everyday example: to pay 87 with the fewest coins in a system with coins of 50, 20, 10, 5, 1, you take 50 + 20 + 10 + 5 + 1 + 1. It works because the system is "canonical".

**But** with coins of 1, 3, 4 and a target of 6:

- Greedy: 4 + 1 + 1 = 3 coins.
- Optimal: 3 + 3 = 2 coins.

That is why greedy is not "always pick the largest". You have to justify it.

### When it usually works

- Intervals (sort by end).
- Selecting the maximum number of activities.
- Covering with the fewest resources.
- Problems where a local choice does not make future options worse.

### How to justify it (exchange argument)

Suppose an optimal solution exists that does not include your greedy choice. Show that you can swap it for the greedy choice without making things worse. If you can, greedy is correct.

In the OA you do not always need a formal proof, but you should be able to explain why your strategy does not break on edge cases.

---

## 2. Pattern: sort by end

The most common greedy pattern: to maximize the number of non-overlapping intervals, sort by **end time** and take the next one that starts at or after the last end.

```python
def max_activities(intervals):
    intervals.sort(key=lambda x: x[1])   # by end
    count = 0
    last_end = float("-inf")

    for start, end in intervals:
        if start >= last_end:
            count += 1
            last_end = end

    return count

print(max_activities([(1, 4), (3, 5), (0, 6), (5, 7), (3, 9), (5, 9), (6, 10), (8, 11), (8, 12), (2, 14), (12, 16)]))
# 4
```

- Time: O(n log n) because of the sort.
- Space: O(1).
- Choosing the one that ends earliest leaves more room for the rest. Sorting by start does **not** work.

---

## 3. Solved problems

### Problem 1 — Non-overlapping intervals (erase overlap)

Remove the fewest intervals so that none overlap.

```python
def erase_overlap_intervals(intervals):
    intervals.sort(key=lambda x: x[1])
    removed = 0
    last_end = float("-inf")

    for start, end in intervals:
        if start >= last_end:
            last_end = end
        else:
            removed += 1

    return removed

print(erase_overlap_intervals([[1, 2], [2, 3], [3, 4], [1, 3]]))  # 1
```

- Time: O(n log n).
- Space: O(1).
- It is the same pattern: you keep the interval that ends earliest.

### Problem 2 — Jump Game

Each element tells you the maximum jump from that position. Can you reach the end?

```python
def can_jump(nums):
    reach = 0
    for i, jump in enumerate(nums):
        if i > reach:
            return False
        reach = max(reach, i + jump)
    return True

print(can_jump([2, 3, 1, 1, 4]))  # True
print(can_jump([3, 2, 1, 0, 4]))  # False
```

- Time: O(n).
- Space: O(1).
- `reach` is the farthest position you can get to. If you arrive at an index beyond `reach`, you cannot continue.
- You don't need to know **how** you got there, only how far you can go.

### Problem 3 — Jump Game II (minimum jumps)

```python
def jump(nums):
    jumps = 0
    current_end = 0
    farthest = 0

    for i in range(len(nums) - 1):
        farthest = max(farthest, i + nums[i])
        if i == current_end:
            jumps += 1
            current_end = farthest

    return jumps

print(jump([2, 3, 1, 1, 4]))  # 2
```

- Time: O(n).
- Space: O(1).
- `current_end` is the end of the range covered by the current jump; when you reach it, you need another jump.

### Problem 4 — Gas Station

There is gas at each station and a cost to drive to the next one. From which station can you complete the full loop? If there is none, `-1`.

```python
def can_complete_circuit(gas, cost):
    if sum(gas) < sum(cost):
        return -1

    start = 0
    tank = 0

    for i in range(len(gas)):
        tank += gas[i] - cost[i]
        if tank < 0:
            start = i + 1
            tank = 0

    return start

print(can_complete_circuit([1, 2, 3, 4, 5], [3, 4, 5, 1, 2]))  # 3
```

- Time: O(n).
- Space: O(1).
- If total gas is less than total cost, it is impossible.
- If the tank goes negative, no station from `start` through `i` can be the start; begin at `i + 1`.
- A second pass is not needed because the total guarantees that the start you found works.

### Problem 5 — Partition Labels

Split a string into as many parts as possible so that each letter appears in only one part.

```python
def partition_labels(s):
    last = {ch: i for i, ch in enumerate(s)}
    result = []
    start = end = 0

    for i, ch in enumerate(s):
        end = max(end, last[ch])
        if i == end:
            result.append(end - start + 1)
            start = i + 1

    return result

print(partition_labels("ababcbacadefegdehijhklij"))  # [9, 7, 8]
```

- Time: O(n).
- Space: O(1) if the alphabet is fixed.
- You extend the part to the last index of every letter that appears in it.

### Problem 6 — Assign cookies

Each child has a hunger level `g`; each cookie has size `s`. A cookie satisfies a child if `s >= g`. Maximize how many children you satisfy.

```python
def find_content_children(g, s):
    g.sort()
    s.sort()
    i = j = 0

    while i < len(g) and j < len(s):
        if s[j] >= g[i]:
            i += 1
        j += 1

    return i

print(find_content_children([1, 2, 3], [1, 1]))  # 1
print(find_content_children([1, 2], [1, 2, 3]))  # 2
```

- Time: O(n log n + m log m).
- Space: O(1).
- Use the smallest cookie that satisfies the least demanding child; don't waste large cookies.

---

## 4. When **not** to use greedy

- When a local decision can block a better global solution.
- When you need to explore combinations (use DP or backtracking).
- When the problem asks for "all the ways" or the "exact minimum/maximum" with interdependent decisions.

Example: coin change with arbitrary coins. Greedy fails; you need DP.

```python,no_run
# Counterexample: coins [1, 3, 4], amount 6
# Greedy: 4 + 1 + 1 = 3 coins
# Optimal: 3 + 3 = 2 coins
```

---

## 5. Common mistakes

| Mistake | Consequence | Fix |
|---------|-------------|-----|
| Sorting intervals by start | You don't maximize the count | Sort by end |
| Assuming "largest first" always wins | Suboptimal | Test against examples and look for counterexamples |
| Not justifying the strategy | It may fail on a hidden case | Think about the exchange |
| Ignoring ties | Wrong result | Define a clear tie-break |
| Using greedy with dependencies | Suboptimal solution | Consider DP |

---

## 6. Exercises

### Exercise 1 — Lemonade Change

Each customer pays with 5, 10 or 20. You must give correct change. Can you serve everyone?

<details>
<summary>Show solution</summary>

```python
def lemonade_change(bills):
    fives = tens = 0

    for bill in bills:
        if bill == 5:
            fives += 1
        elif bill == 10:
            if fives == 0:
                return False
            fives -= 1
            tens += 1
        else:  # 20
            if tens > 0 and fives > 0:
                tens -= 1
                fives -= 1
            elif fives >= 3:
                fives -= 3
            else:
                return False

    return True

print(lemonade_change([5, 5, 5, 10, 20]))  # True
print(lemonade_change([5, 5, 10, 10, 20])) # False
```

- Time: O(n).
- Space: O(1).
- For 20, prefer giving 10 + 5 over 5 + 5 + 5: keep the 5s, which are more useful.

</details>

### Exercise 2 — Best time to buy and sell stock II

You can buy and sell multiple times, but you can never hold more than one share at a time. Maximize the profit.

<details>
<summary>Show solution</summary>

```python
def max_profit(prices):
    profit = 0
    for i in range(1, len(prices)):
        if prices[i] > prices[i - 1]:
            profit += prices[i] - prices[i - 1]
    return profit

print(max_profit([7, 1, 5, 3, 6, 4]))  # 7
```

- Time: O(n).
- Space: O(1).
- You capture every rise; it is equivalent to buying before each rise and selling after it.

</details>

### Exercise 3 — Minimum number of arrows to burst balloons

Each balloon is an interval `[start, end]`. An arrow at `x` bursts every balloon that contains `x`. Minimize the number of arrows.

<details>
<summary>Show solution</summary>

```python
def find_min_arrow_shots(points):
    if not points:
        return 0
    points.sort(key=lambda x: x[1])
    arrows = 1
    position = points[0][1]

    for start, end in points[1:]:
        if start > position:
            arrows += 1
            position = end

    return arrows

print(find_min_arrow_shots([[10, 16], [2, 8], [1, 6], [7, 12]]))  # 2
```

- Time: O(n log n).
- Space: O(1).
- It is the same interval pattern: shoot at the end of the first balloon and cover as many as you can.

</details>

---

## 7. Summary

- Greedy picks the local best; it only works if the problem allows it.
- Interval pattern: sort by end and take the next compatible one.
- Jump Game: track the farthest reach.
- Gas Station: if the tank runs dry, restart the start after that point.
- Always look for a counterexample before trusting greedy.
- If decisions are interdependent, use DP.

Next: **[14 — Dynamic programming](./14-dynamic-programming.md)**

{{#quiz ../quizzes/13-greedy.toml}}
