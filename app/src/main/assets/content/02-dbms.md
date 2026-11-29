# DBMS
## DBMS vs file system
A DBMS adds querying, integrity, concurrency control and recovery on top of plain storage.
- Less redundancy and inconsistency than scattered files
- Data independence: change storage without changing programs
- Access control is built in

## Keys
A super key identifies a row; a candidate key is a minimal super key; the primary key is the chosen candidate.
- A foreign key references a key in another table
- A composite key has more than one column
- Primary keys are not null; most databases allow nulls in unique columns

## Normalisation: 1NF, 2NF, 3NF
Normalisation removes redundancy so that updates cannot leave the data contradicting itself.
- 1NF: atomic values, no repeating groups
- 2NF: no non-key column depends on only part of a composite key
- 3NF: no non-key column depends on another non-key column

## BCNF
Every determinant of a non-trivial functional dependency must be a super key.
- Stricter than 3NF
- 3NF can always preserve dependencies; BCNF sometimes cannot
- Decomposition should be lossless

## Denormalisation
Deliberately adding redundancy to make reads faster by avoiding joins.
- Used in reporting and read-heavy systems
- Writes must keep copies in step
- Do it after measuring, not before

## ACID
Transactions are atomic, consistent, isolated and durable.
- Atomicity: all or nothing, using an undo log
- Consistency: constraints hold before and after
- Isolation: concurrent transactions do not see half-done work
- Durability: committed data survives a crash, using a write-ahead log

## Isolation levels
From weakest to strongest: read uncommitted, read committed, repeatable read, serializable.
- Read committed stops dirty reads
- Repeatable read also stops non-repeatable reads
- Serializable also stops phantoms
- Stronger isolation means less concurrency; engines differ in details

## Read anomalies
Dirty read: uncommitted data. Non-repeatable read: a row changes between reads. Phantom: the set of matching rows changes.
- Lost update: two writers overwrite each other
- Write skew can occur under snapshot isolation
- Choose the level by which anomaly you cannot accept

## Locks and two-phase locking
Two-phase locking acquires locks in a growing phase and releases in a shrinking phase, which guarantees serialisable schedules.
- Shared locks for reads, exclusive for writes
- Strict 2PL holds write locks until commit
- It can deadlock; databases detect and abort one transaction

## Optimistic vs pessimistic concurrency
Pessimistic locks first; optimistic proceeds and checks for conflicts at commit.
- Optimistic suits low contention
- A version column is the usual check
- Pessimistic avoids repeated retries under high contention

## MVCC
Readers see a snapshot made of older row versions, so readers and writers do not block each other.
- Used by PostgreSQL, MySQL InnoDB and Oracle
- Old versions must be cleaned up
- Writers of the same row still conflict

## Indexes and B+ trees
An index speeds lookups by keeping keys sorted, usually in a B+ tree, at the cost of extra space and slower writes.
- All records sit in linked leaves, which makes range scans fast
- Hash indexes handle equality only
- Low-selectivity columns gain little

## Clustered vs non-clustered index
A clustered index decides the physical order of rows; a non-clustered one is a separate structure pointing to them.
- Only one clustered index per table
- A covering index answers a query without reading the row
- Composite indexes help left-to-right prefixes

## Joins
Inner keeps matches; left, right and full outer also keep unmatched rows from one or both sides.
- Cross join pairs every row with every row
- Self join joins a table to itself, e.g. employee and manager
- Engines execute them as nested loop, hash or merge joins

## WHERE vs HAVING
WHERE filters rows before grouping; HAVING filters groups after.
- Aggregates cannot be used in WHERE
- Logical order: FROM, WHERE, GROUP BY, HAVING, SELECT, ORDER BY
- Filter early with WHERE where possible

## DELETE vs TRUNCATE vs DROP
DELETE removes chosen rows, TRUNCATE empties the table, DROP removes the table itself.
- DELETE logs rows and fires triggers
- TRUNCATE is much faster and usually resets identity counters
- Whether TRUNCATE can be rolled back depends on the database

## Window functions
They compute over a set of related rows without collapsing them into one.
- ROW_NUMBER, RANK, DENSE_RANK
- PARTITION BY restarts per group
- Classic use: second highest salary per department with DENSE_RANK

## Views, triggers and stored procedures
A view is a saved query, a trigger runs automatically on data changes, a stored procedure is code run inside the database.
- A materialised view stores results and needs refreshing
- Triggers hide logic, so use them sparingly
- Procedures cut round trips

## SQL vs NoSQL
SQL databases give schemas, joins and strong transactions; NoSQL trades some of that for flexible models and easier horizontal scaling.
- Types: key-value, document, wide-column, graph
- Choose by access pattern and consistency needs
- Many systems use both

## Sharding vs replication
Replication copies the same data to more nodes; sharding splits different data across nodes.
- Replication helps reads and availability, but replicas can lag
- Sharding helps writes and size
- A bad shard key creates hot spots
