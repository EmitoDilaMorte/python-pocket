# Python Basics

**Goal:** learn to read and write simple programs in Python 3. Programming logic and data-structure concepts come back throughout the rest of the course, but here we don't assume you already know Python syntax.

## How to study this lesson

1. Run the examples in a `.py` file, an online editor, or whatever environment you already have.
2. Before running, try to predict what the program will show.
3. Change a value and run it again to see what changes.
4. Write the exercises in your own words. If you get stuck, read a hint or the solution and then try again.

You don't need to memorize everything in one pass. It's normal to make mistakes with colons, indentation, indexes or `return`; fix the error and run it again.

---

## 1. Your first program

A `.py` file runs with:

```bash
python file.py
```

On Windows, if `python` doesn't work, try `py file.py`.

### If you don't have Python installed (Windows)

1. Download Python 3 from <https://www.python.org/downloads/windows/>.
2. In the installer, check **"Add python.exe to PATH"** before installing.
3. Open PowerShell and verify: `python --version`.
4. Install **VS Code** and the official Python extension (optional, but recommended for practice).
5. Create a file `test.py`, write `print("hello")` and run it with `python test.py`.

> The OA has its own environment; installing Python is only for practicing on your own computer.

Try this program first:

```python
print("Hello, Python")
print(2 + 3)
```

`print(...)` displays a value. Lines run from top to bottom.

Python uses **indentation** (4 spaces) to define blocks. There are no `{}` braces like in Java or C++. Comments start with `#`.

```python
# This is a comment
print("Hello, Amazon")   # print writes to the screen
```

---

## 2. Variables and types

In Python you don't declare the type; the variable takes it from the value.

```python
name = "Ana"           # str
age = 25               # int
height = 1.75          # float
is_student = True      # bool
nothing = None         # NoneType (absence of a value)
```

You can change a variable's type, although it's not a good idea to abuse it:

```python
x = 10
x = "ten"   # valid, but confusing
```

`=` assigns a value. To compare whether two values are equal, you use `==`:

```python
age = 20
print(age == 20)  # True
```

### Numbers

```python
print(7 + 3)    # 10
print(7 - 3)    # 4
print(7 * 3)    # 21
print(7 / 2)    # 3.5   (always float)
print(7 // 2)   # 3     (integer division, rounds down)
print(7 % 2)    # 1     (remainder)
print(2 ** 10)  # 1024  (power)
```

Watch out for negatives: `-7 // 2` is `-4` (it rounds down), not `-3`.

For infinity:

```python
INF = float("inf")
NEG_INF = float("-inf")
```

### Strings

A string is an immutable sequence of characters.

```python
s = "Amazon"
print(s[0])       # A
print(s[-1])      # n
print(s[1:4])     # maz  (indices 1, 2, 3; 4 is not included)
print(s[:3])      # Ama
print(s[3:])      # zon
print(s[::-1])    # nozamA
print(len(s))     # 6
```

Useful methods:

```python
s = "  Hello World  "
print(s.strip())                     # "Hello World"
print(s.lower())                     # "  hello world  "
print(s.upper())                     # "  HELLO WORLD  "
print(s.replace("World", "Python"))  # "  Hello Python  "
print("Hello".startswith("He"))      # True
print("Hello".endswith("lo"))        # True
print("a,b,c".split(","))            # ['a', 'b', 'c']
print("-".join(["a", "b"]))          # "a-b"
print("abc123".isalnum())            # True: letters and digits only
print("ma" in "Amazon")              # True
print("xyz" not in "Amazon")         # True
```

Strings are immutable:

```python
s = "abc"
# s[0] = "z"   # TypeError
s = "z" + s[1:]  # create a new one
```

`ord()` and `chr()` convert between a character and its numeric code (for common ASCII letters, it matches ASCII):

```python
print(ord("a"))  # 97
print(chr(97))   # a
```

### Booleans and truthiness

```python
print(True and False)  # False
print(True or False)   # True
print(not True)        # False
```

In a condition, these values are considered false:

- `False`, `None`, `0`, `0.0`, `""` and an empty list (`[]`)

Almost everything else is true. Careful: `bool("False")` is `True` because the string is not empty.
You'll see other empty collections, such as `{}` and `set()`, in the Collections lesson.

---

## 3. Conditionals

```python
age = 20

if age >= 18:
    print("adult")
elif age >= 13:
    print("teenager")
else:
    print("child")
```

You can chain comparisons:

```python
text = "Amazon"
i = 2
if 0 <= i < len(text):
    print("valid index")
```

Ternary operator:

```python
score = 80
status = "pass" if score >= 60 else "fail"
```

`match` exists in Python 3.10+, but on the OA use `if/elif` so you don't depend on the version.

---

## 4. Loops

### `for` over a sequence

```python
for ch in "abc":
    print(ch)

nums = [10, 20, 30]
for x in nums:
    print(x)
```

A list is written with square brackets. You'll see it in more detail in the Collections lesson.

```python
nums = []
nums.append(10)  # add an element at the end
print(nums)      # [10]
```

### `range`

```python
for i in range(5):       # 0, 1, 2, 3, 4
    print(i)

for i in range(2, 6):    # 2, 3, 4, 5
    print(i)

for i in range(10, 0, -2):  # 10, 8, 6, 4, 2
    print(i)
```

`range(n)` does not include `n`. It's the most common index mistake.

### `enumerate`

When you need both the index and the value:

```python
nums = [10, 20, 30]
for i, x in enumerate(nums):
    print(i, x)
```

### `while`

```python
n = 5
while n > 0:
    print(n)
    n -= 1
```

Make sure the condition changes; otherwise you get an infinite loop.

### `break` and `continue`

```python
for x in [1, 2, 3, 4]:
    if x == 3:
        break       # leave the loop
    print(x)

for x in [1, 2, 3, 4]:
    if x % 2 == 0:
        continue    # skip to the next iteration
    print(x)
```

---

## 5. Functions

```python
def add(a, b):
    return a + b

print(add(2, 3))  # 5
```

- `return` sends back a value and ends the function.
- Without a `return`, the function returns `None`.
- `print` only shows something on screen; it does not replace `return` when another part of the program needs to use the result.

```python
def double(number):
    return number * 2

result = double(4)
print(result)  # 8
```

- Parameters can have a default value:

```python
def greet(name, greeting="Hello"):
    return f"{greeting}, {name}"

print(greet("Ana"))          # Hello, Ana
print(greet("Ana", "Hi"))    # Hi, Ana
```

### f-strings

```python
name = "Ana"
age = 25
print(f"{name} is {age} years old")
print(f"The double is {age * 2}")
```

### Type annotations (optional)

They don't change how the program runs, but they document it:

```python
def add(a: int, b: int) -> int:
    return a + b
```

### Beware of mutable default values

This case is less common in the early exercises. Understand the warning, but you don't need to memorize it today.

```python
# BAD: the list is shared between calls
def add_item(x, items=[]):
    items.append(x)
    return items

# GOOD
def add_item(x, items=None):
    if items is None:
        items = []
    items.append(x)
    return items
```

### Scope

Variables created inside a function are local. If you need to modify a list, you can do it without `global`; if you need to reassign an outer variable, avoid it on the OA.

---

## 6. Reading input on an OA

On some platforms they give you a function and you only have to complete it. On others, the program reads text from the input. Always read the problem instructions.

### Case 1: they give you the function

```python
def solve(nums):
    return sum(nums)
```

Don't read anything. Just implement.

### Case 2: one line with several integers

Step-by-step version:

```python
line = input()                  # for example: "3 1 4"
parts = line.split()            # ["3", "1", "4"]
nums = []
for text in parts:
    nums.append(int(text))      # [3, 1, 4]
```

Once you understand each step, you can recognize this shorthand:

```python
nums = list(map(int, input().split()))
```

Example: if the user types `3 1 4 1 5`, `nums` ends up as `[3, 1, 4, 1, 5]`. You don't need to memorize `map` to get started.

### Case 3: first `n`, then `n` numbers

```python
n = int(input())
nums = list(map(int, input().split()))
```

### Case 4: several lines or an unknown format

```python
import sys

data = sys.stdin.read().strip().split()
if not data:
    sys.exit()

n = int(data[0])
nums = list(map(int, data[1:1 + n]))
```

### Case 5: a grid

Assume the first line contains `rows cols` and then there is one line per row. The step-by-step version uses loops and lists:

```python
dimensions = input().split()
rows = int(dimensions[0])
cols = int(dimensions[1])
grid = []
for _ in range(rows):
    parts = input().split()
    row = []
    for text in parts:
        row.append(int(text))
    grid.append(row)
```

Later you can recognize the compact form (in this example, `cols` says how many values each row must have):

```python
rows, cols = map(int, input().split())
grid = [list(map(int, input().split())) for _ in range(rows)]
```

You don't need to memorize this compact version to get started.

### Output

```python
print(result)
```

If they expect a space-separated list:

```python
print(" ".join(map(str, result)))
```

If they expect a list as in LeetCode, the function normally returns it; don't print.

---

## 7. Common mistakes when starting out

| Error | What it means | How to avoid it |
|-------|---------------|-----------------|
| `IndexError` | Index out of range | Check `range(len(nums))` and the bounds |
| `KeyError` | Key missing from a dict | Use `.get(key, default)` or `if key in d` |
| `TypeError` | Operation between incompatible types | Convert with `int()`, `str()`, etc. |
| `ValueError` | Invalid conversion, e.g. `int("abc")` | Validate the input |
| `IndentationError` | Inconsistent indentation | Always use 4 spaces |
| Infinite loop | The condition never changes | Update the variable inside the `while` |
| Unexpected `None` | Function without a `return` | Check that you return the value |

---

## 8. Exercises

Try each one before opening the solution. Write your own tests.

### Exercise 1 — Sum of evens

Return the sum of the even numbers from `0` to `n` (inclusive).

<details>
<summary>Show solution</summary>

```python
def sum_even(n):
    total = 0
    for i in range(n + 1):
        if i % 2 == 0:
            total += i
    return total

print(sum_even(10))  # 30
```

Alternative:

```python
def sum_even(n):
    return sum(i for i in range(0, n + 1, 2))
```

</details>

### Exercise 2 — Count vowels

Count the vowels (a, e, i, o, u) in a text, ignoring case.

<details>
<summary>Show solution</summary>

```python
def count_vowels(text):
    total = 0
    for ch in text.lower():
        if ch in "aeiou":
            total += 1
    return total

print(count_vowels("Amazon"))  # 3
```

</details>

### Exercise 3 — Palindrome

Return `True` if the text is a palindrome, ignoring spaces, punctuation and case.

<details>
<summary>Show solution</summary>

```python
def is_palindrome(text):
    cleaned = ""
    for ch in text.lower():
        if ch.isalnum():
            cleaned += ch
    return cleaned == cleaned[::-1]

print(is_palindrome("A man, a plan, a canal: Panama"))  # True
print(is_palindrome("Amazon"))                          # False
```

</details>

### Exercise 4 — FizzBuzz

Return a list with the numbers from 1 to `n`, but:

- multiples of 3 → `"Fizz"`
- multiples of 5 → `"Buzz"`
- multiples of 15 → `"FizzBuzz"`

<details>
<summary>Show solution</summary>

```python
def fizzbuzz(n):
    result = []
    for i in range(1, n + 1):
        if i % 15 == 0:
            result.append("FizzBuzz")
        elif i % 3 == 0:
            result.append("Fizz")
        elif i % 5 == 0:
            result.append("Buzz")
        else:
            result.append(str(i))
    return result

print(fizzbuzz(5))  # ['1', '2', 'Fizz', '4', 'Buzz']
```

</details>

### Exercise 5 — Maximum without `max()`

Return the largest element in a list. If the list is empty, return `None`.

<details>
<summary>Show solution</summary>

```python
def max_value(nums):
    if not nums:
        return None
    largest = nums[0]
    for x in nums[1:]:
        if x > largest:
            largest = x
    return largest

print(max_value([3, 1, 7, 2]))  # 7
print(max_value([]))            # None
```

</details>

### Exercise 6 — Prime number

Return `True` if `n` is prime.

<details>
<summary>Show solution</summary>

```python
def is_prime(n):
    if n < 2:
        return False
    i = 2
    while i * i <= n:
        if n % i == 0:
            return False
        i += 1
    return True

print(is_prime(2))   # True
print(is_prime(15))  # False
print(is_prime(17))  # True
```

You only need to check divisors up to `sqrt(n)`. It's a pattern that shows up in math problems.

</details>

### Exercise 7 — Reverse words

Given a sentence, return the words in reverse order, separated by a single space.

<details>
<summary>Show solution</summary>

```python
def reverse_words(sentence):
    return " ".join(sentence.split()[::-1])

print(reverse_words("hello world from Python"))  # "Python from world hello"
```

</details>

### Exercise 8 — Frequencies (preview of the Collections lesson)

Count how many times each character appears in a text and return a dictionary.

<details>
<summary>Show solution</summary>

```python
def count_frequencies(text):
    counts = {}
    for ch in text:
        counts[ch] = counts.get(ch, 0) + 1
    return counts

print(count_frequencies("amazon"))
# {'a': 2, 'm': 1, 'z': 1, 'o': 1, 'n': 1}
```

`dict.get(key, 0)` avoids the `KeyError`. In the Collections lesson you'll see `Counter`, which does the same thing in one line.

</details>

---

## 9. Check-up practice (ungraded)

Try it first without looking, but go back to the examples if you need to. This is to notice what's worth practicing, not to pass or fail.

1. Write a function that receives a list of integers and returns the sum of the odd ones.
2. Write a function that receives a string and returns the number of words.
3. Write a function that receives an integer `n` and returns a list with the squares of `1` through `n`.
4. What numbers does this loop print?
   ```python,no_run
   for i in range(2, 10, 3):
       print(i)
   ```
5. What does `"abc"[1:] + "z"` return?

<details>
<summary>Show answers</summary>

```python
def sum_odds(nums):
    total = 0
    for x in nums:
        if x % 2 != 0:
            total += x
    return total

def count_words(text):
    return len(text.split())

def squares(n):
    result = []
    for i in range(1, n + 1):
        result.append(i * i)
    return result

for i in range(2, 10, 3):
    print(i)                  # 2, then 5, then 8
print("abc"[1:] + "z")        # "bcz"
```

</details>

---

## 10. Summary

- Python uses indentation, not braces.
- `/` returns a float; `//` is integer division; `%` is the remainder.
- Strings are immutable; slices do not include the upper bound.
- `range(n)` stops at `n-1`.
- Functions return `None` if they have no `return`.
- `input().split()` + `map(int, ...)` is the usual way to read a line of integers.
- Empty values (`""`, `[]`, `{}`, `0`, `None`) are false in a condition.

### Before moving on to collections

Try it without looking:

- Show a message with `print`.
- Assign a value and check a condition with `if`.
- Loop over `range(3)` with `for`.
- Write a function that receives a number and returns its double.

If any part is hard, repeat the examples and exercises from that section. Then move on to lists, dictionaries and sets in the Collections lesson.

Next: **[Collections](./02-collections.md)**

{{#quiz ../quizzes/01-python-basics.toml}}
