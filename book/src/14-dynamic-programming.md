# Dynamic Programming

**Goal:** recognize problems with repeated subproblems and solve them with memoization or tabulation, starting with the classics that show up most often.

---

## 1. When is it DP

DP works when the problem has:

1. **Overlapping subproblems:** the same calls repeat.
2. **Optimal substructure:** the optimal solution is built from optimal solutions to subproblems.

Example: Fibonacci.

```python
def fib(n):
    if n <= 1:
        return n
    return fib(n - 1) + fib(n - 2)
```

`fib(5)` calls `fib(3)` several times. Without memoization, O(2ⁿ). With memoization, O(n).

### Signals that it might be DP

- "Number of ways to..."
- "Minimum/maximum cost..."
- "Can you reach...?"
- "The best decision depends on previous decisions."
- Moderate constraints (`n` up to 10³–10⁴, not 10⁵ for O(n²) DP).
- You can define a state with a few parameters.

---

## 2. The 5 steps

1. **State:** what information do I need to solve the subproblem? (`dp[i]`, `dp[i][j]`).
2. **Base:** what are the trivial cases?
3. **Transition:** how do I go from small states to large ones?
4. **Order:** what do I compute first?
5. **Answer:** where is the result? (`dp[n]`, `max(dp)`, `dp[m][n]`).

---

## 3. Memoization (top-down)

You start from the big problem and recurse; you store the results in a dictionary or with `lru_cache`.

```python
from functools import lru_cache

@lru_cache(maxsize=None)
def fib(n):
    if n <= 1:
        return n
    return fib(n - 1) + fib(n - 2)

print(fib(50))  # 12586269025
```

Without the decorator:

```python
def fib_memo(n, memo=None):
    if memo is None:
        memo = {}
    if n in memo:
        return memo[n]
    if n <= 1:
        return n
    memo[n] = fib_memo(n - 1, memo) + fib_memo(n - 2, memo)
    return memo[n]
```

**Advantage:** easy to write, it follows the recurrence.
**Disadvantage:** it uses the recursion stack; it can fail with a large `n`.

---

## 4. Tabulation (bottom-up)

You fill a table from the base cases up to the answer. It avoids recursion.

```python
def fib(n):
    if n <= 1:
        return n
    dp = [0] * (n + 1)
    dp[1] = 1
    for i in range(2, n + 1):
        dp[i] = dp[i - 1] + dp[i - 2]
    return dp[n]
```

**Advantage:** no stack, easy to optimize space.
**Disadvantage:** you have to think through the order and the table.

---

## 5. Solved problems

### Problem 1 — Climbing stairs

You can climb 1 or 2 steps. How many different ways are there to reach step `n`?

```python
def climb_stairs(n):
    if n <= 2:
        return n
    a, b = 1, 2
    for _ in range(3, n + 1):
        a, b = b, a + b
    return b

print(climb_stairs(3))  # 3
print(climb_stairs(5))  # 8
```

- State: `dp[i]` = ways to reach step `i`.
- Transition: `dp[i] = dp[i-1] + dp[i-2]`.
- Base: `dp[1] = 1`, `dp[2] = 2`.
- Time: O(n). Space: O(1) with two variables.

### Problem 2 — House Robber

You cannot rob two adjacent houses. Maximize the loot.

```python
def rob(nums):
    prev2 = 0
    prev1 = 0
    for x in nums:
        prev2, prev1 = prev1, max(prev1, prev2 + x)
    return prev1

print(rob([2, 7, 9, 3, 1]))  # 12
```

- State: `dp[i]` = maximum loot up to house `i`.
- Transition: `dp[i] = max(dp[i-1], dp[i-2] + nums[i])`.
- Base: `dp[0] = 0`, `dp[1] = nums[0]`.
- Time: O(n). Space: O(1).

### Problem 3 — Coin Change

Coins of given denominations, a target `amount`. What is the minimum number of coins? If it is impossible, `-1`.

```python
def coin_change(coins, amount):
    dp = [float("inf")] * (amount + 1)
    dp[0] = 0

    for coin in coins:
        for x in range(coin, amount + 1):
            dp[x] = min(dp[x], dp[x - coin] + 1)

    return -1 if dp[amount] == float("inf") else dp[amount]

print(coin_change([1, 2, 5], 11))  # 3 (5 + 5 + 1)
print(coin_change([2], 3))          # -1
```

- State: `dp[x]` = minimum number of coins to make `x`.
- Transition: `dp[x] = min(dp[x], dp[x - coin] + 1)`.
- Base: `dp[0] = 0`.
- Time: O(amount * len(coins)). Space: O(amount).
- The loop order (coin on the outside) lets you reuse coins; for combinations where order does not matter, it gives the same minimum.

### Problem 4 — Longest Increasing Subsequence (LIS)

Length of the longest strictly increasing subsequence (not necessarily contiguous).

```python
def length_of_lis(nums):
    if not nums:
        return 0
    dp = [1] * len(nums)

    for i in range(len(nums)):
        for j in range(i):
            if nums[j] < nums[i]:
                dp[i] = max(dp[i], dp[j] + 1)

    return max(dp)

print(length_of_lis([10, 9, 2, 5, 3, 7, 101, 18]))  # 4
```

- State: `dp[i]` = length of the LIS that ends at `i`.
- Transition: if `nums[j] < nums[i]`, `dp[i] = max(dp[i], dp[j] + 1)`.
- Base: every element on its own is an LIS of length 1.
- Time: O(n²). Space: O(n).
- There is an O(n log n) version with binary search; it is not necessary to get started.

### Problem 5 — Unique Paths

In an `m × n` grid, from top-left to bottom-right, moving only right or down. How many paths are there?

```python
def unique_paths(m, n):
    dp = [1] * n
    for _ in range(1, m):
        for j in range(1, n):
            dp[j] += dp[j - 1]
    return dp[-1]

print(unique_paths(3, 7))  # 28
```

- State: `dp[i][j]` = paths to `(i, j)`.
- Transition: `dp[i][j] = dp[i-1][j] + dp[i][j-1]`.
- Base: first row and first column = 1.
- Time: O(m * n). Space: O(n) with a single row.

### Problem 6 — 0/1 Knapsack

Maximum weight `capacity`; each item has a weight and a value. You cannot split items. Maximize the value.

```python
def knapsack(weights, values, capacity):
    dp = [0] * (capacity + 1)
    for i in range(len(weights)):
        for c in range(capacity, weights[i] - 1, -1):
            dp[c] = max(dp[c], dp[c - weights[i]] + values[i])
    return dp[capacity]

print(knapsack([1, 3, 4, 5], [1, 4, 5, 7], 7))  # 9
```

- State: `dp[c]` = maximum value with capacity `c`.
- Transition: `dp[c] = max(dp[c], dp[c - weight] + value)`.
- **Iterate the capacity backwards** so you do not use the same item twice.
- Time: O(n * capacity). Space: O(capacity).

### Problem 7 (challenge) — Edit Distance

Minimum number of insertions, deletions and replacements to turn `word1` into `word2`.

```python
def edit_distance(word1, word2):
    m, n = len(word1), len(word2)
    dp = [[0] * (n + 1) for _ in range(m + 1)]

    for i in range(m + 1):
        dp[i][0] = i
    for j in range(n + 1):
        dp[0][j] = j

    for i in range(1, m + 1):
        for j in range(1, n + 1):
            if word1[i - 1] == word2[j - 1]:
                dp[i][j] = dp[i - 1][j - 1]
            else:
                dp[i][j] = 1 + min(
                    dp[i - 1][j],      # delete
                    dp[i][j - 1],      # insert
                    dp[i - 1][j - 1]   # replace
                )

    return dp[m][n]

print(edit_distance("horse", "ros"))  # 3
```

- Time: O(m * n). Space: O(m * n).
- It is a classic 2D problem; understand the table, do not memorize it.

---

## 6. Common mistakes

| Mistake | Consequence | Fix |
|---------|-------------|-----|
| Not defining the state properly | Wrong transition | Ask: "what do I need to know to solve the subproblem?" |
| Incomplete base case | `IndexError` or a wrong answer | Initialize row/column 0 |
| Iterating knapsack forward | You use an item several times | Iterate the capacity backwards |
| Forgetting `lru_cache` or the memo | Exponential | Store the results |
| Using DP when greedy is enough | Slower and more complex | Check whether there is a greedy rule |
| Not testing `amount = 0` | Edge case | Define `dp[0] = 0` |

---

## 7. Exercises

### Exercise 1 — Minimum cost of climbing stairs

`cost[i]` is the cost of stepping on stair `i`. You can start at 0 or 1 and climb 1 or 2 steps. Return the minimum cost to reach the top.

<details>
<summary>Show solution</summary>

```python
def min_cost_climbing_stairs(cost):
    prev2 = prev1 = 0
    for i in range(2, len(cost) + 1):
        current = min(prev1 + cost[i - 1], prev2 + cost[i - 2])
        prev2, prev1 = prev1, current
    return prev1

print(min_cost_climbing_stairs([10, 15, 20]))  # 15
print(min_cost_climbing_stairs([1, 100, 1, 1, 1, 100, 1, 1, 100, 1]))  # 6
```

- Time: O(n). Space: O(1).

</details>

### Exercise 2 — Longest Common Subsequence

<details>
<summary>Show solution</summary>

```python
def longest_common_subsequence(text1, text2):
    m, n = len(text1), len(text2)
    dp = [[0] * (n + 1) for _ in range(m + 1)]

    for i in range(1, m + 1):
        for j in range(1, n + 1):
            if text1[i - 1] == text2[j - 1]:
                dp[i][j] = dp[i - 1][j - 1] + 1
            else:
                dp[i][j] = max(dp[i - 1][j], dp[i][j - 1])

    return dp[m][n]

print(longest_common_subsequence("abcde", "ace"))  # 3
```

- Time: O(m * n). Space: O(m * n).

</details>

### Exercise 3 — Maximum product subarray

<details>
<summary>Show solution</summary>

```python
def max_product(nums):
    max_prod = min_prod = result = nums[0]

    for x in nums[1:]:
        candidates = (x, max_prod * x, min_prod * x)
        max_prod = max(candidates)
        min_prod = min(candidates)
        result = max(result, max_prod)

    return result

print(max_product([2, 3, -2, 4]))  # 6
print(max_product([-2, 0, -1]))    # 0
```

- Time: O(n). Space: O(1).
- You have to keep the minimum because a negative times another negative gives a positive.

</details>

---

## 8. Summary

- DP = overlapping subproblems + optimal substructure.
- Define state, base, transition, order and answer.
- Memoization: top-down, easy to write.
- Tabulation: bottom-up, no recursion.
- Optimize space when you only need the previous row.
- In 0/1 knapsack, iterate the capacity backwards.
- Start with the classics: stairs, rob, coin change, LIS, unique paths.

Next: **[15 — Backtracking](./15-backtracking.md)**

{{#quiz ../quizzes/14-dynamic-programming.toml}}
