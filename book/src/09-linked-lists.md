# Linked Lists

**Goal:** manipulate pointers without losing the list, using `dummy` nodes and the reverse, merge and fast/slow patterns.

> On the Amazon OA they appear less often than arrays/graphs, but they are a classic interview topic and they force you to reason with pointers. If you are short on time, do this lesson after the arrays, hashing and trees lessons.

---

## 1. The node

```python
class ListNode:
    def __init__(self, val=0, next=None):
        self.val = val
        self.next = next
```

Building a list `1 → 2 → 3`:

```python
head = ListNode(1)
head.next = ListNode(2)
head.next.next = ListNode(3)
```

Traverse it:

```python
def print_list(head):
    current = head
    while current:
        print(current.val, end=" ")
        current = current.next
    print()

print_list(head)  # 1 2 3
```

- Index access: O(n).
- Insert/delete at the front: O(1) if you already hold the reference.
- You cannot go backwards: store `prev` if you need it.

---

## 2. Dummy node (sentinel node)

A `dummy` is a fake node placed before `head`. It avoids special cases when the list may end up empty or when `head` may change.

```python,no_run
dummy = ListNode(0)
dummy.next = head
tail = dummy
# ... you build the list ...
return dummy.next
```

Use it in merge, remove, partition and add.

---

## 3. Solved problems

### Problem 1 — Reverse a list

```python
def reverse_list(head):
    prev = None
    current = head
    while current:
        next_node = current.next
        current.next = prev
        prev = current
        current = next_node
    return prev
```

Visualization for `1 → 2 → 3`:

```text
prev=None  current=1
1.next = None   → 1
prev=1     current=2
2.next = 1      → 2 → 1
prev=2     current=3
3.next = 2      → 3 → 2 → 1
prev=3     current=None
return 3
```

- Time: O(n).
- Space: O(1).
- Save `next_node` before changing `current.next`; otherwise you lose the rest of the list.

### Problem 2 — Merge two sorted lists

```python
def merge_two_lists(l1, l2):
    dummy = ListNode(0)
    tail = dummy

    while l1 and l2:
        if l1.val <= l2.val:
            tail.next = l1
            l1 = l1.next
        else:
            tail.next = l2
            l2 = l2.next
        tail = tail.next

    tail.next = l1 if l1 else l2
    return dummy.next
```

- Time: O(n + m).
- Space: O(1) (it reuses the nodes).
- `tail.next = l1 or l2` also works, but be explicit so it reads better.

### Problem 3 — Detect a cycle (fast/slow)

```python
def has_cycle(head):
    slow = fast = head
    while fast and fast.next:
        slow = slow.next
        fast = fast.next.next
        if slow is fast:
            return True
    return False
```

- Time: O(n).
- Space: O(1).
- If there is a cycle, the fast pointer catches the slow one. If not, it reaches `None`.
- Compare with `is`, not with `==` (although in this case it would work; `is` expresses the intent).

### Problem 4 — Find the middle

```python
def middle_node(head):
    slow = fast = head
    while fast and fast.next:
        slow = slow.next
        fast = fast.next.next
    return slow
```

- If there are two middles, return the second one.
- Time: O(n), space O(1).

### Problem 5 — Remove the n-th node from the end

```python
def remove_nth_from_end(head, n):
    dummy = ListNode(0, head)
    fast = slow = dummy

    for _ in range(n + 1):
        fast = fast.next

    while fast:
        slow = slow.next
        fast = fast.next

    slow.next = slow.next.next
    return dummy.next
```

- Time: O(n).
- Space: O(1).
- `fast` moves ahead by `n + 1` so that `slow` ends up right before the node to remove.
- The `dummy` handles the case of removing `head`.

### Problem 6 — Add two numbers

Each list represents a number reversed: `2 → 4 → 3` is 342. Return the sum as a list.

```python
def add_two_numbers(l1, l2):
    dummy = ListNode(0)
    tail = dummy
    carry = 0

    while l1 or l2 or carry:
        v1 = l1.val if l1 else 0
        v2 = l2.val if l2 else 0
        total = v1 + v2 + carry

        carry = total // 10
        tail.next = ListNode(total % 10)
        tail = tail.next

        l1 = l1.next if l1 else None
        l2 = l2.next if l2 else None

    return dummy.next
```

- Time: O(max(n, m)).
- Space: O(max(n, m)) because of the new list.
- Don't forget the final `carry`.

---

## 4. Common mistakes

| Mistake | Consequence | Fix |
|-------|--------------|------------|
| Losing `current.next` before changing it | The list breaks | Save `next_node` first |
| Not using `dummy` | Code full of special cases | Use a sentinel node |
| Returning `head` when it changes | You return the wrong list | Return `dummy.next` or `prev` |
| Comparing nodes with `==` | It may compare values, not identity | Use `is` for identity |
| Advancing `fast` without checking `fast.next` | `AttributeError` | `while fast and fast.next` |
| Infinite loop while traversing | The list has a cycle | Use fast/slow or a visited set |

---

## 5. Exercises

### Exercise 1 — Is it a palindrome?

<details>
<summary>Show solution</summary>

```python
def is_palindrome(head):
    # 1. Find the middle
    slow = fast = head
    while fast and fast.next:
        slow = slow.next
        fast = fast.next.next

    # 2. Reverse the second half
    prev = None
    while slow:
        next_node = slow.next
        slow.next = prev
        prev = slow
        slow = next_node

    # 3. Compare
    left, right = head, prev
    while right:
        if left.val != right.val:
            return False
        left = left.next
        right = right.next
    return True
```

- Time: O(n).
- Space: O(1).
- If you want to restore the list, reverse the second half again at the end.

</details>

### Exercise 2 — Remove duplicates from a sorted list

<details>
<summary>Show solution</summary>

```python
def delete_duplicates(head):
    current = head
    while current and current.next:
        if current.val == current.next.val:
            current.next = current.next.next
        else:
            current = current.next
    return head
```

- Time: O(n).
- Space: O(1).
- Don't advance `current` when you delete, because the new `next` may hold the same value.

</details>

### Exercise 3 — Intersection of two lists

Return the node where they cross, or `None`.

<details>
<summary>Show solution</summary>

```python
def get_intersection_node(headA, headB):
    a, b = headA, headB
    while a is not b:
        a = a.next if a else headB
        b = b.next if b else headA
    return a
```

- Time: O(n + m).
- Space: O(1).
- Each pointer walks its own list and then the other one; if there is an intersection, they meet.

</details>

---

## 6. Summary

- Save `next` before modifying a pointer.
- `dummy` simplifies insertions and deletions.
- Reverse: `prev → current → next_node`.
- Merge: pick the smaller value and advance.
- Fast/slow: cycle, middle, n-th from the end.
- Always test the empty list, one node, two nodes and cycles.

Next: **[10 — Trees and Recursion](./10-trees-and-recursion.md)**

{{#quiz ../quizzes/09-linked-lists.toml}}
