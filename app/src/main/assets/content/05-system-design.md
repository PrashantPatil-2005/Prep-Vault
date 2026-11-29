# System Design
## How to approach a design question
Clarify requirements, estimate scale, sketch the API and data model, draw the high level design, then dig into bottlenecks.
- Separate functional and non-functional requirements
- State assumptions aloud
- Discuss trade-offs; there is no single right answer

## Back-of-envelope estimation
Rough numbers for requests, storage and bandwidth show which parts actually need scaling.
- A day is about 100,000 seconds
- 1 million requests a day is about 12 per second
- Plan for peak, often several times the average

## Vertical vs horizontal scaling
Vertical means a bigger machine; horizontal means more machines.
- Vertical is simple but has a ceiling
- Horizontal needs stateless services or partitioned data
- More machines also give redundancy

## Load balancer
Spreads requests across servers and skips unhealthy ones.
- Round robin, least connections, hashing
- Layer 4 routes by connection, layer 7 by request content
- Run more than one so it is not a single point of failure

## Caching
Keep hot data close to the reader to cut latency and database load.
- Cache-aside: read cache, on miss load and fill
- Write-through versus write-back trade safety for speed
- Eviction: LRU, LFU, TTL

## Cache problems
Stale data, stampedes and hot keys are the usual failures.
- Invalidate on write or accept a TTL
- A stampede happens when a popular key expires; use locking or jitter
- Hot keys may need replication

## CAP theorem
During a network partition a distributed system must choose between consistency and availability.
- Partitions will happen, so the real choice is C or A while they last
- Strong consistency rejects some requests
- Eventual consistency answers with possibly old data

## Consistent hashing
Keys and nodes sit on a ring, so adding or removing a node moves only a small share of keys.
- Plain modulo hashing remaps almost everything
- Virtual nodes even out the load
- Used by caches and distributed stores

## Database choice and partitioning
Pick storage from access patterns, then shard by a key that spreads load and keeps related data together.
- Hash sharding spreads evenly; range sharding supports range queries
- Cross-shard joins and transactions are costly
- Add read replicas before sharding

## Message queues
A queue decouples producer from consumer and absorbs bursts.
- At-least-once delivery means consumers must be idempotent
- Dead letter queues hold messages that keep failing
- Kafka keeps an ordered log per partition

## Idempotency
Repeating a request has the same effect as doing it once, which makes retries safe.
- Use an idempotency key for payments
- Retry with exponential backoff and jitter
- Naturally true for setting a value, not for incrementing it

## Rate limiting
Limit how often a client may call, to protect the service and share it fairly.
- Token bucket allows bursts up to the bucket size
- Fixed window is simple but bursts at edges; sliding window smooths
- Return HTTP 429

## API design and pagination
Use clear resources, versioning and bounded responses.
- Cursor pagination stays stable while data changes
- Offset pagination is simple but slow for deep pages
- Validate input and return meaningful errors

## Availability and failure
Remove single points of failure and fail gracefully.
- 99.9 percent allows about 8.8 hours of downtime a year
- Timeouts, retries and circuit breakers stop failures spreading
- Replicate across zones

## Monolith vs microservices
A monolith is one deployable; microservices are independently deployable services with their own data.
- Monolith is simpler to build and debug
- Microservices help team independence and selective scaling
- They add network failures and distributed transactions

## Design: URL shortener
Generate a short unique code, store code to URL, redirect fast with caching.
- Encode a unique id in base62
- Reads far outnumber writes
- 301 is cached by browsers; 302 keeps click analytics
