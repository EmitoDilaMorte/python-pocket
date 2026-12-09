# Graphs

**Goal:** represent graphs and solve the most frequent problems: BFS, DFS, components, islands and topological sort.

---

## 1. Representations

### Adjacency list (the most used one)

```python
n = 5
graph = {i: [] for i in range(n)}

edges = [(0, 1), (0, 2), (1, 3), (2, 4)]
for u, v in edges:
    graph[u].append(v)
    graph[v].append(u)   # remove this line if the graph is directed
```

- Space: O(n + m).
- Visiting the neighbors: O(degree of the node).
- Ideal for BFS/DFS.

### Adjacency matrix

```python
graph = [[0] * n for _ in range(n)]
for u, v in edges:
    graph[u][v] = 1
    graph[v][u] = 1   # if it is undirected
```

- Space: O(n²).
- Checking an edge: O(1).
- Useful if `n` is small or the problem already gives you a matrix.

### Edge list

```python
edges = [(0, 1), (1, 2), (2, 0)]
```

- Useful for union-find or Kruskal.
- For BFS/DFS, convert it to an adjacency list.

---

## 2. BFS (breadth-first search)

BFS explores level by level. It uses a queue. It is the tool for **shortest path in unweighted graphs**.

```python
from collections import deque

def bfs(graph, start):
    visited = {start}
    queue = deque([start])
    order = []

    while queue:
        node = queue.popleft()
        order.append(node)
        for neighbor in graph[node]:
            if neighbor not in visited:
                visited.add(neighbor)
                queue.append(neighbor)

    return order

print(bfs(graph, 0))  # [0, 1, 2, 3, 4] (the exact order depends on the neighbors)
```

- Time: O(n + m).
- Space: O(n).
- Mark a node as visited **when you enqueue it**, not when you dequeue it, to avoid duplicates in the queue.

### BFS with distances

```python
def distances(graph, start):
    dist = {start: 0}
    queue = deque([start])

    while queue:
        node = queue.popleft()
        for neighbor in graph[node]:
            if neighbor not in dist:
                dist[neighbor] = dist[node] + 1
                queue.append(neighbor)

    return dist
```

---

## 3. DFS (depth-first search)

DFS goes as deep as it can and then backtracks. It can be recursive or iterative.

```python
def dfs(graph, node, visited=None):
    if visited is None:
        visited = set()
    visited.add(node)
    for neighbor in graph[node]:
        if neighbor not in visited:
            dfs(graph, neighbor, visited)
    return visited

print(dfs(graph, 0))  # {0, 1, 2, 3, 4}
```

Iterative:

```python
def dfs_iter(graph, start):
    visited = set()
    stack = [start]

    while stack:
        node = stack.pop()
        if node in visited:
            continue
        visited.add(node)
        for neighbor in graph[node]:
            if neighbor not in visited:
                stack.append(neighbor)

    return visited
```

- Time: O(n + m).
- Space: O(n).
- DFS does not guarantee the shortest path.

---

## 4. Connected components

```python
def count_components(n, edges):
    graph = {i: [] for i in range(n)}
    for u, v in edges:
        graph[u].append(v)
        graph[v].append(u)

    visited = set()
    components = 0

    def dfs(node):
        visited.add(node)
        for neighbor in graph[node]:
            if neighbor not in visited:
                dfs(neighbor)

    for node in range(n):
        if node not in visited:
            components += 1
            dfs(node)

    return components

print(count_components(5, [(0, 1), (1, 2), (3, 4)]))  # 2
```

- Time: O(n + m).
- Space: O(n).

---

## 5. Solved problems

### Problem 1 — Number of islands (grid)

`'1'` is land, `'0'` is water. Count the groups connected in 4 directions.

```python
def num_islands(grid):
    if not grid:
        return 0

    rows, cols = len(grid), len(grid[0])

    def dfs(r, c):
        if (r < 0 or r >= rows or c < 0 or c >= cols or grid[r][c] != "1"):
            return
        grid[r][c] = "0"          # mark as visited
        dfs(r + 1, c)
        dfs(r - 1, c)
        dfs(r, c + 1)
        dfs(r, c - 1)

    islands = 0
    for r in range(rows):
        for c in range(cols):
            if grid[r][c] == "1":
                islands += 1
                dfs(r, c)

    return islands

grid = [
    ["1", "1", "0", "0"],
    ["1", "0", "0", "1"],
    ["0", "0", "1", "1"],
]
print(num_islands(grid))  # 2
```

- Time: O(rows * cols).
- Space: O(rows * cols) in the worst case because of the recursion stack.
- If the grid is huge, use iterative BFS to avoid `RecursionError`.

### Problem 2 — Maximum area of an island

```python
def max_area_of_island(grid):
    rows, cols = len(grid), len(grid[0])

    def dfs(r, c):
        if (r < 0 or r >= rows or c < 0 or c >= cols or grid[r][c] != 1):
            return 0
        grid[r][c] = 0
        return (1 + dfs(r + 1, c) + dfs(r - 1, c) +
                dfs(r, c + 1) + dfs(r, c - 1))

    best = 0
    for r in range(rows):
        for c in range(cols):
            if grid[r][c] == 1:
                best = max(best, dfs(r, c))
    return best
```

- Time: O(rows * cols).
- Space: O(rows * cols).

### Problem 3 — Shortest path in a grid

```python
from collections import deque

def shortest_path(grid, start, end):
    rows, cols = len(grid), len(grid[0])
    if grid[start[0]][start[1]] != 0 or grid[end[0]][end[1]] != 0:
        return -1

    queue = deque([(start[0], start[1], 0)])
    visited = {start}
    directions = [(1, 0), (-1, 0), (0, 1), (0, -1)]

    while queue:
        r, c, dist = queue.popleft()
        if (r, c) == end:
            return dist
        for dr, dc in directions:
            nr, nc = r + dr, c + dc
            if (0 <= nr < rows and 0 <= nc < cols and
                    (nr, nc) not in visited and grid[nr][nc] == 0):
                visited.add((nr, nc))
                queue.append((nr, nc, dist + 1))

    return -1

grid = [
    [0, 0, 0],
    [1, 1, 0],
    [0, 0, 0],
]
print(shortest_path(grid, (0, 0), (2, 2)))  # 4
```

- Time: O(rows * cols).
- Space: O(rows * cols).
- BFS gives the minimum distance because every edge "costs" 1.

### Problem 4 — Topological sort (Course Schedule)

Can you finish all the courses given the dependencies?

```python
from collections import deque

def can_finish(num_courses, prerequisites):
    graph = [[] for _ in range(num_courses)]
    indegree = [0] * num_courses

    for course, prereq in prerequisites:
        graph[prereq].append(course)
        indegree[course] += 1

    queue = deque([i for i in range(num_courses) if indegree[i] == 0])
    taken = 0

    while queue:
        course = queue.popleft()
        taken += 1
        for next_node in graph[course]:
            indegree[next_node] -= 1
            if indegree[next_node] == 0:
                queue.append(next_node)

    return taken == num_courses

print(can_finish(2, [[1, 0]]))          # True
print(can_finish(2, [[1, 0], [0, 1]]))  # False
```

- Time: O(n + m).
- Space: O(n + m).
- `indegree[v]` = how many prerequisites `v` is still missing.
- If you did not take all of them at the end, there is a cycle.
- Variant: return the order instead of `True/False`; just append the course to a list when you take it out of the queue.

### Problem 5 — Is the graph bipartite?

It can be colored with 2 colors so that no two neighbors share the same one.

```python
from collections import deque

def is_bipartite(graph):
    color = {}

    for start in range(len(graph)):
        if start in color:
            continue
        color[start] = 0
        queue = deque([start])

        while queue:
            node = queue.popleft()
            for neighbor in graph[node]:
                if neighbor not in color:
                    color[neighbor] = 1 - color[node]
                    queue.append(neighbor)
                elif color[neighbor] == color[node]:
                    return False

    return True

print(is_bipartite([[1, 3], [0, 2], [1, 3], [0, 2]]))  # True
print(is_bipartite([[1, 2, 3], [0, 2], [0, 1, 3], [0, 2]]))  # False
```

- Time: O(n + m).
- Space: O(n).

### Problem 6 — Multi-source infection (BFS with several origins)

A grid has zombies (`2`), humans (`1`) and empty cells (`0`). Every hour, a zombie infects the adjacent humans. How many hours until everyone is infected? If it is impossible, `-1`.

```python
from collections import deque

def hours_to_infect(grid):
    rows, cols = len(grid), len(grid[0])
    queue = deque()
    humans = 0

    for r in range(rows):
        for c in range(cols):
            if grid[r][c] == 2:
                queue.append((r, c))
            elif grid[r][c] == 1:
                humans += 1

    if humans == 0:
        return 0

    hours = 0
    directions = [(1, 0), (-1, 0), (0, 1), (0, -1)]

    while queue and humans > 0:
        for _ in range(len(queue)):
            r, c = queue.popleft()
            for dr, dc in directions:
                nr, nc = r + dr, c + dc
                if (0 <= nr < rows and 0 <= nc < cols and
                        grid[nr][nc] == 1):
                    grid[nr][nc] = 2
                    humans -= 1
                    queue.append((nr, nc))
        hours += 1

    return hours if humans == 0 else -1

grid = [
    [2, 1, 1],
    [1, 1, 0],
    [0, 1, 1],
]
print(hours_to_infect(grid))  # 4
```

- Time: O(rows * cols).
- Space: O(rows * cols).
- Multi-source BFS: all the origins enter the queue at the same time.
- `for _ in range(len(queue))` processes one complete "hour".

---

## 6. Common mistakes

| Mistake | Consequence | Fix |
|-------|--------------|------------|
| Marking visited when dequeuing | Duplicate nodes in the queue | Mark when enqueuing |
| Forgetting the symmetry line in an undirected graph | You only traverse one direction | Add `graph[v].append(u)` |
| Using DFS for the shortest path | Non-minimal result | Use BFS |
| Not resetting `visited` between components | Missing components | One global `visited` and a loop over the nodes |
| Mixing up 0-index and 1-index | Invalid indices | Adjust to the problem statement |
| Deep recursion on a large grid | `RecursionError` | Iterative BFS or raise the limit |

---

## 7. Exercises

### Exercise 1 — Flood Fill

Change the color of the connected region that contains `(sr, sc)`.

<details>
<summary>Show solution</summary>

```python
def flood_fill(image, sr, sc, color):
    original = image[sr][sc]
    if original == color:
        return image

    rows, cols = len(image), len(image[0])

    def dfs(r, c):
        if (r < 0 or r >= rows or c < 0 or c >= cols or
                image[r][c] != original):
            return
        image[r][c] = color
        dfs(r + 1, c)
        dfs(r - 1, c)
        dfs(r, c + 1)
        dfs(r, c - 1)

    dfs(sr, sc)
    return image

print(flood_fill([[1, 1, 1], [1, 1, 0], [1, 0, 1]], 1, 1, 2))
# [[2, 2, 2], [2, 2, 0], [2, 0, 1]]
```

- Time: O(rows * cols).
- Space: O(rows * cols).

</details>

### Exercise 2 — Number of provinces

`is_connected[i][j] == 1` means cities `i` and `j` are connected. Count the groups.

<details>
<summary>Show solution</summary>

```python
def find_circle_num(is_connected):
    n = len(is_connected)
    visited = [False] * n

    def dfs(i):
        visited[i] = True
        for j in range(n):
            if is_connected[i][j] == 1 and not visited[j]:
                dfs(j)

    provinces = 0
    for i in range(n):
        if not visited[i]:
            provinces += 1
            dfs(i)
    return provinces

print(find_circle_num([[1, 1, 0], [1, 1, 0], [0, 0, 1]]))  # 2
```

- Time: O(n²).
- Space: O(n).

</details>

### Exercise 3 — Is there a path between two nodes?

<details>
<summary>Show solution</summary>

```python
def has_path(graph, start, end):
    if start == end:
        return True

    visited = {start}
    stack = [start]

    while stack:
        node = stack.pop()
        for neighbor in graph[node]:
            if neighbor == end:
                return True
            if neighbor not in visited:
                visited.add(neighbor)
                stack.append(neighbor)

    return False

graph = {0: [1, 2], 1: [0, 3], 2: [0], 3: [1]}
print(has_path(graph, 0, 3))  # True
print(has_path(graph, 2, 3))  # True
```

- Time: O(n + m).
- Space: O(n).

</details>

---

## 8. Summary

- Adjacency list for BFS/DFS; matrix if the problem already gives you one.
- BFS: queue, shortest path without weights, level-by-level traversal.
- DFS: stack/recursion, components, cycles, backtracking.
- Mark nodes visited when enqueuing (BFS) to avoid duplicates.
- In grids, BFS/DFS with 4 directions.
- Topological sort (Kahn) for dependencies.
- Multi-source BFS for "infection" or the distance to several origins.

Next: **[12 — Heaps](./12-heaps.md)**

{{#quiz ../quizzes/11-graphs.toml}}
