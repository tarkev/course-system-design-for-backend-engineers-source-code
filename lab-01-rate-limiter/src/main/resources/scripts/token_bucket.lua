-- KEYS[1] = bucket key   ARGV = rate per second, burst, cost
-- Returns { allowed (1 or 0), tokens left rounded down, milliseconds to wait if rejected }
local rate, burst, cost = tonumber(ARGV[1]), tonumber(ARGV[2]), tonumber(ARGV[3])

-- TODO (step 3):
--  1. Read the time with redis.call('TIME') and convert it to milliseconds.
--  2. Read 'tokens' and 'ts' with HMGET; a missing bucket is a full one.
--  3. Refill: add (now - ts) * rate / 1000 tokens, capped at burst.
--  4. Take cost tokens if there are enough.
--  5. Write tokens and ts back with HSET, and PEXPIRE the key after the
--     time to refill an empty bucket, plus a second.
--  6. If rejected, work out the milliseconds until cost tokens are available.

return { 1, burst, 0 }
