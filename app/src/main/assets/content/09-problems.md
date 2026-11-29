# Problems
Two Sum | Arrays & Hashing | Easy | two-sum | Store seen values; look up the complement
Contains Duplicate | Arrays & Hashing | Easy | contains-duplicate | A set of seen values
Valid Anagram | Arrays & Hashing | Easy | valid-anagram | Compare character counts
Group Anagrams | Arrays & Hashing | Medium | group-anagrams | Key by sorted word or letter counts
Top K Frequent Elements | Arrays & Hashing | Medium | top-k-frequent-elements | Count, then bucket by frequency or use a heap
Product of Array Except Self | Arrays & Hashing | Medium | product-of-array-except-self | Prefix product times suffix product
Encode and Decode Strings | Arrays & Hashing | Medium | encode-and-decode-strings | Prefix each string with its length (premium)
Longest Consecutive Sequence | Arrays & Hashing | Medium | longest-consecutive-sequence | Start counting only where x-1 is absent
Valid Palindrome | Two Pointers | Easy | valid-palindrome | Skip non-alphanumerics from both ends
3Sum | Two Pointers | Medium | 3sum | Sort, fix one, two-pointer the rest, skip duplicates
Container With Most Water | Two Pointers | Medium | container-with-most-water | Move the shorter side inward
Best Time to Buy and Sell Stock | Sliding Window | Easy | best-time-to-buy-and-sell-stock | Track the minimum price so far
Longest Substring Without Repeating Characters | Sliding Window | Medium | longest-substring-without-repeating-characters | Jump left past the last occurrence
Longest Repeating Character Replacement | Sliding Window | Medium | longest-repeating-character-replacement | Window length minus top count must be at most k
Minimum Window Substring | Sliding Window | Hard | minimum-window-substring | Expand until all covered, then shrink
Valid Parentheses | Stack | Easy | valid-parentheses | Push openers, match on closers
Find Minimum in Rotated Sorted Array | Binary Search | Medium | find-minimum-in-rotated-sorted-array | Compare mid with the right end
Search in Rotated Sorted Array | Binary Search | Medium | search-in-rotated-sorted-array | One half is always sorted
Reverse Linked List | Linked List | Easy | reverse-linked-list | Track previous, current and next
Merge Two Sorted Lists | Linked List | Easy | merge-two-sorted-lists | Dummy head, attach the smaller
Linked List Cycle | Linked List | Easy | linked-list-cycle | Fast and slow pointers meet
Reorder List | Linked List | Medium | reorder-list | Find middle, reverse second half, interleave
Remove Nth Node From End of List | Linked List | Medium | remove-nth-node-from-end-of-list | Keep two pointers n apart
Merge k Sorted Lists | Linked List | Hard | merge-k-sorted-lists | Min heap of heads or divide and conquer
Invert Binary Tree | Trees | Easy | invert-binary-tree | Swap children recursively
Maximum Depth of Binary Tree | Trees | Easy | maximum-depth-of-binary-tree | 1 plus the deeper child
Same Tree | Trees | Easy | same-tree | Compare values and both subtrees
Subtree of Another Tree | Trees | Easy | subtree-of-another-tree | Run same-tree at every node
Lowest Common Ancestor of a Binary Search Tree | Trees | Medium | lowest-common-ancestor-of-a-binary-search-tree | Walk down until the two values split
Binary Tree Level Order Traversal | Trees | Medium | binary-tree-level-order-traversal | BFS one level at a time
Validate Binary Search Tree | Trees | Medium | validate-binary-search-tree | Pass down a lower and upper bound
Kth Smallest Element in a BST | Trees | Medium | kth-smallest-element-in-a-bst | Inorder traversal, stop at k
Construct Binary Tree from Preorder and Inorder Traversal | Trees | Medium | construct-binary-tree-from-preorder-and-inorder-traversal | Preorder gives the root, inorder splits sides
Binary Tree Maximum Path Sum | Trees | Hard | binary-tree-maximum-path-sum | Return one branch, record both branches
Serialize and Deserialize Binary Tree | Trees | Hard | serialize-and-deserialize-binary-tree | Preorder with null markers
Implement Trie (Prefix Tree) | Tries | Medium | implement-trie-prefix-tree | Children map plus an end flag
Design Add and Search Words Data Structure | Tries | Medium | design-add-and-search-words-data-structure | DFS over children for the wildcard
Word Search II | Tries | Hard | word-search-ii | Trie of words, DFS the board, prune
Find Median from Data Stream | Heap | Hard | find-median-from-data-stream | Max heap for low half, min heap for high half
Combination Sum | Backtracking | Medium | combination-sum | Reuse the same index, stop when over target
Word Search | Backtracking | Medium | word-search | DFS, mark cell, restore on return
Number of Islands | Graphs | Medium | number-of-islands | Flood fill each unvisited land cell
Clone Graph | Graphs | Medium | clone-graph | Map old node to copy
Pacific Atlantic Water Flow | Graphs | Medium | pacific-atlantic-water-flow | Search uphill from each ocean and intersect
Course Schedule | Graphs | Medium | course-schedule | Detect a cycle with topological sort
Graph Valid Tree | Graphs | Medium | graph-valid-tree | n-1 edges and connected (premium)
Number of Connected Components in an Undirected Graph | Graphs | Medium | number-of-connected-components-in-an-undirected-graph | Union find (premium)
Alien Dictionary | Graphs | Hard | alien-dictionary | Edges from first differing letters, topo sort (premium)
Climbing Stairs | 1-D DP | Easy | climbing-stairs | Fibonacci recurrence
House Robber | 1-D DP | Medium | house-robber | Max of skip, or take plus two back
House Robber II | 1-D DP | Medium | house-robber-ii | Solve without first, then without last
Longest Palindromic Substring | 1-D DP | Medium | longest-palindromic-substring | Expand around each centre
Palindromic Substrings | 1-D DP | Medium | palindromic-substrings | Count expansions from each centre
Decode Ways | 1-D DP | Medium | decode-ways | Add one-digit and two-digit choices
Coin Change | 1-D DP | Medium | coin-change | Fewest coins for every amount up to target
Maximum Product Subarray | 1-D DP | Medium | maximum-product-subarray | Track both max and min
Word Break | 1-D DP | Medium | word-break | Position is reachable if a word ends there
Longest Increasing Subsequence | 1-D DP | Medium | longest-increasing-subsequence | Patience piles with binary search
Unique Paths | 2-D DP | Medium | unique-paths | Cell equals top plus left
Longest Common Subsequence | 2-D DP | Medium | longest-common-subsequence | Diagonal plus one on match, else max
Maximum Subarray | Greedy | Medium | maximum-subarray | Drop a negative running sum
Jump Game | Greedy | Medium | jump-game | Track the farthest reachable index
Insert Interval | Intervals | Medium | insert-interval | Before, merge overlaps, after
Merge Intervals | Intervals | Medium | merge-intervals | Sort by start, extend the last
Non-overlapping Intervals | Intervals | Medium | non-overlapping-intervals | Keep the one ending first
Meeting Rooms | Intervals | Easy | meeting-rooms | Sort and check overlap (premium)
Meeting Rooms II | Intervals | Medium | meeting-rooms-ii | Min heap of end times (premium)
Rotate Image | Matrix | Medium | rotate-image | Transpose, then reverse rows
Spiral Matrix | Matrix | Medium | spiral-matrix | Shrink four boundaries
Set Matrix Zeroes | Matrix | Medium | set-matrix-zeroes | Use first row and column as markers
Number of 1 Bits | Bit Manipulation | Easy | number-of-1-bits | Clear the lowest set bit repeatedly
Counting Bits | Bit Manipulation | Easy | counting-bits | bits[i] = bits[i>>1] + (i & 1)
Reverse Bits | Bit Manipulation | Easy | reverse-bits | Shift result left, add the low bit
Missing Number | Bit Manipulation | Easy | missing-number | XOR indices with values
Sum of Two Integers | Bit Manipulation | Medium | sum-of-two-integers | XOR adds, AND shifted carries
