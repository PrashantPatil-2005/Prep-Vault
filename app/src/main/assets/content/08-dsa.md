# DSA
## Big-O notation
Describes how time or space grows with input size, ignoring constants.
- O(1), O(log n), O(n), O(n log n), O(n^2), O(2^n)
- Amortised: dynamic array append is O(1)
- State both time and space

## Hash map pattern
Trade memory for O(1) average lookup to avoid nested loops.
- Complement lookup, frequency counts, grouping by signature
- Worst case is O(n) per operation
- Keys must not change while stored

## Two pointers
Move two indices through sorted or linear data to get O(n) with O(1) space.
- Opposite ends: pair sum, palindrome
- Same direction: remove duplicates
- Often needs sorting first

## Sliding window
Keep a window over a contiguous range and update it incrementally.
- Grow right, shrink left when invalid
- Fixed or variable size
- Each element enters and leaves once

## Binary search
Halve a sorted or monotonic search space each step.
- Use mid = lo + (hi - lo) / 2
- Can search on the answer when feasibility is monotonic
- Decide inclusive or exclusive bounds and stay consistent

## Stack and monotonic stack
Stacks handle nesting; a monotonic stack finds the next greater or smaller element in O(n).
- Parentheses matching
- Expression evaluation
- Daily temperatures, largest rectangle

## Linked list techniques
Rewire pointers carefully and use a dummy head to simplify edges.
- Fast and slow pointers find the middle and cycles
- Reverse with previous, current, next
- Merge two sorted lists

## Tree traversals
Preorder, inorder and postorder are depth first; level order uses a queue.
- Inorder of a BST is sorted
- Recursion depth is the tree height
- Postorder when children must be solved first

## Heap and top K
A heap gives the smallest or largest item in O(log n) per update.
- Keep a size-K min heap for the K largest
- Two heaps track a running median
- Building a heap is O(n)

## Backtracking
Choose, explore, undo, and prune branches that cannot work.
- Subsets, permutations, combinations
- N-Queens, word search
- Sort first to skip duplicates

## Graphs: BFS and DFS
BFS finds shortest paths in unweighted graphs; DFS explores deeply for connectivity and cycles.
- Mark visited to avoid loops
- O(V + E) with adjacency lists
- A grid is a graph

## Topological sort and union find
Topological sort orders a DAG by dependencies; union find tracks connected groups.
- Kahn's algorithm uses indegrees
- A leftover node means a cycle
- Path compression with union by rank is nearly O(1)

## Shortest paths
Dijkstra handles non-negative weights; Bellman-Ford also handles negative ones.
- Dijkstra with a heap is O((V + E) log V)
- Bellman-Ford is O(VE) and detects negative cycles
- Floyd-Warshall does all pairs in O(V^3)

## Dynamic programming
Solve overlapping subproblems once and reuse the answers.
- Define state, transition, base case
- Memoisation is top down, tabulation bottom up
- Often only the last row or two is needed

## Greedy
Take the locally best choice when it provably leads to the global best.
- Interval scheduling: earliest finish first
- Justify with an exchange argument
- Coin change is not greedy for arbitrary coins

## Sorting algorithms
Merge sort is stable O(n log n); quicksort is fast in practice but O(n^2) worst case.
- Heap sort is in place, not stable
- Counting sort is linear for small ranges
- Comparison sorting cannot beat O(n log n)

## Trie
A tree of characters for fast prefix queries.
- Operations cost the word length
- Autocomplete, word search on a board
- Uses more memory than a hash set

## Bit manipulation
Use binary operations for compact, constant-time tricks.
- x XOR x is 0, so pairs cancel
- n AND (n - 1) clears the lowest set bit
- Bitmasks represent subsets
