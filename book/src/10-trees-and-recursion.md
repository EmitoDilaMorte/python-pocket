# Trees and Recursion

**Goal:** understand recursion for real and apply it to tree traversals (DFS/BFS), BSTs and depth problems.

---

## 1. Recursion: the idea

A recursive function calls itself with a **smaller** problem. It needs:

1. **Base case:** when to stop.
2. **Recursive case:** how to shrink the problem.
3. **Progress:** every call must move closer to the base case.

```python
def factorial(n):
    if n <= 1:          # base case
        return 1
    return n * factorial(n - 1)   # recursive case
```

### The call stack

For `factorial(4)`:

```text
factorial(4)
  factorial(3)
    factorial(2)
      factorial(1) → 1
    2 * 1 = 2
  3 * 2 = 6
4 * 6 = 24
```

Every pending call takes up space. The recursion depth is the height of the call tree. For large `n` you can exceed Python's limit (about 1000 by default). In the OA, avoid deep recursion on large grids or use the iterative version.

```python
import sys
sys.setrecursionlimit(10**6)   # use it with care; it can exhaust memory
```

### When to use recursion

- Trees (naturally recursive).
- Divide and conquer.
- Backtracking.
- Graphs (DFS), if the depth is manageable.

---

## 2. The tree node

```python
class TreeNode:
    def __init__(self, val=0, left=None, right=None):
        self.val = val
        self.left = left
        self.right = right
```

Example:

```python
#       4
#      / \
#     2   7
#    / \ / \
#   1  3 6  9
root = TreeNode(4)
root.left = TreeNode(2, TreeNode(1), TreeNode(3))
root.right = TreeNode(7, TreeNode(6), TreeNode(9))
```

---

## 3. DFS traversals

### Preorder: root → left → right

```python
def preorder(root):
    if not root:
        return []
    return [root.val] + preorder(root.left) + preorder(root.right)
```

### Inorder: left → root → right

On a BST, it returns the values in sorted order.

```python
def inorder(root):
    if not root:
        return []
    return inorder(root.left) + [root.val] + inorder(root.right)
```

### Postorder: left → right → root

```python
def postorder(root):
    if not root:
        return []
    return postorder(root.left) + postorder(root.right) + [root.val]
```

These versions build new lists and are O(n²) in the worst case because of the concatenation. In the OA that is usually fine for small n; if you want O(n), use an auxiliary list or `yield`.

### Iterative inorder

```python
def inorder_iter(root):
    result = []
    stack = []
    current = root
    while current or stack:
        while current:
            stack.append(current)
            current = current.left
        current = stack.pop()
        result.append(current.val)
        current = current.right
    return result
```

---

## 4. BFS traversal (level by level)

```python
from collections import deque

def level_order(root):
    if not root:
        return []
    result = []
    queue = deque([root])

    while queue:
        level = []
        for _ in range(len(queue)):
            node = queue.popleft()
            level.append(node.val)
            if node.left:
                queue.append(node.left)
            if node.right:
                queue.append(node.right)
        result.append(level)

    return result

print(level_order(root))  # [[4], [2, 7], [1, 3, 6, 9]]
```

- Time: O(n).
- Space: O(width of the tree).
- `for _ in range(len(queue))` processes one complete level before moving on to the next.

---

## 5. Solved problems

### Problem 1 — Maximum depth

```python
def max_depth(root):
    if not root:
        return 0
    return 1 + max(max_depth(root.left), max_depth(root.right))
```

- Time: O(n).
- Space: O(height) because of the stack.
- If the tree is balanced, O(log n); if it is degenerate, O(n).

### Problem 2 — Invert the tree

```python
def invert_tree(root):
    if not root:
        return None
    root.left, root.right = invert_tree(root.right), invert_tree(root.left)
    return root
```

- Time: O(n).
- Space: O(height).
- The swap happens after inverting the children; it works before as well.

### Problem 3 — Symmetric tree

```python
def is_symmetric(root):
    def mirror(a, b):
        if not a and not b:
            return True
        if not a or not b:
            return False
        return (a.val == b.val and
                mirror(a.left, b.right) and
                mirror(a.right, b.left))

    return mirror(root, root)
```

- Time: O(n).
- Space: O(height).

### Problem 4 — Validate a BST

A valid BST satisfies: every node in the left subtree is smaller, and every node in the right subtree is larger.

```python
def is_valid_bst(root):
    def valid(node, low, high):
        if not node:
            return True
        if not (low < node.val < high):
            return False
        return (valid(node.left, low, node.val) and
                valid(node.right, node.val, high))

    return valid(root, float("-inf"), float("inf"))
```

- Time: O(n).
- Space: O(height).
- Comparing each node only with its immediate children is not enough; you have to propagate the bounds.
- This definition does not accept duplicates in a BST; adjust it to the problem statement.

### Problem 5 — Lowest common ancestor in a BST

```python
def lowest_common_ancestor_bst(root, p, q):
    current = root
    while current:
        if p.val < current.val and q.val < current.val:
            current = current.left
        elif p.val > current.val and q.val > current.val:
            current = current.right
        else:
            return current
    return None
```

- Time: O(height).
- Space: O(1).
- In a BST, the LCA is the first node whose value lies between `p` and `q`.

### Problem 6 — Diameter of the tree

The diameter is the longest path between two nodes (it does not have to pass through the root).

```python
def diameter_of_binary_tree(root):
    best = 0

    def depth(node):
        nonlocal best
        if not node:
            return 0
        left = depth(node.left)
        right = depth(node.right)
        best = max(best, left + right)
        return 1 + max(left, right)

    depth(root)
    return best
```

- Time: O(n).
- Space: O(height).
- `nonlocal` lets you modify `best` from the inner function.

### Problem 7 — Path with a target sum

```python
def has_path_sum(root, target):
    if not root:
        return False
    if not root.left and not root.right:      # leaf
        return root.val == target
    remaining = target - root.val
    return has_path_sum(root.left, remaining) or has_path_sum(root.right, remaining)
```

- Time: O(n).
- Space: O(height).
- Subtracting the node value instead of accumulating a sum avoids passing an extra variable.

---

## 6. Common mistakes

| Mistake | Consequence | Fix |
|-------|--------------|------------|
| Forgetting the base case | Infinite recursion | `if not root: return ...` |
| Not returning on one branch | Unexpected `None` | Make sure every path has a `return` |
| Using `root.left.val` without checking `root.left` | `AttributeError` | Check `if root.left` |
| Comparing only with the parent in a BST | An invalid BST is accepted | Propagate minimums and maximums |
| Deep recursion on a list/grid | `RecursionError` | Iterative version or raise the limit carefully |
| Modifying the tree by accident | Wrong results | Work on copies or document the effect |

---

## 7. Exercises

### Exercise 1 — Same tree?

<details>
<summary>Show solution</summary>

```python
def is_same_tree(p, q):
    if not p and not q:
        return True
    if not p or not q:
        return False
    return (p.val == q.val and
            is_same_tree(p.left, q.left) and
            is_same_tree(p.right, q.right))
```

- Time: O(n).
- Space: O(height).

</details>

### Exercise 2 — Convert a sorted array into a balanced BST

<details>
<summary>Show solution</summary>

```python
def sorted_array_to_bst(nums):
    if not nums:
        return None
    mid = len(nums) // 2
    root = TreeNode(nums[mid])
    root.left = sorted_array_to_bst(nums[:mid])
    root.right = sorted_array_to_bst(nums[mid + 1:])
    return root
```

- Time: O(n).
- Space: O(n) because of the slices; it can be done in O(log n) with indices.
- Picking the middle guarantees the tree ends up balanced.

</details>

### Exercise 3 — Sum of root-to-leaf paths

Return the sum of all the numbers formed by the root-to-leaf paths. For example, `1→2` and `1→3` form 12 + 13 = 25.

<details>
<summary>Show solution</summary>

```python
def sum_numbers(root):
    def dfs(node, current):
        if not node:
            return 0
        current = current * 10 + node.val
        if not node.left and not node.right:
            return current
        return dfs(node.left, current) + dfs(node.right, current)

    return dfs(root, 0)
```

- Time: O(n).
- Space: O(height).

</details>

---

## 8. Summary

- Recursion = base case + recursive case + progress.
- DFS: preorder, inorder, postorder.
- BFS: level by level, with `deque`.
- The height determines the space used by the recursion.
- In a BST, propagate bounds; do not compare only with the parent.
- `nonlocal` for accumulators in inner functions.
- Always check `None` before accessing `.left` or `.right`.

Next: **[11 — Graphs](./11-graphs.md)**

{{#quiz ../quizzes/10-trees-and-recursion.toml}}
