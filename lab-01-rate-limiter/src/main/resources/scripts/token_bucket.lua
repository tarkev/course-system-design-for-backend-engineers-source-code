-- KEYS[1] = bucket key   ARGV = rate per second, burst, cost
local rate, burst, cost = tonumber(ARGV[1]), tonumber(ARGV[2]), tonumber(ARGV[3])
local t = redis.call('TIME')                        -- Redis's clock, not the app's
local now = t[1] * 1000 + math.floor(t[2] / 1000)  -- milliseconds
local s = redis.call('HMGET', KEYS[1], 'tokens', 'ts')
local tokens = tonumber(s[1]) or burst
local ts = tonumber(s[2]) or now
tokens = math.min(burst, tokens + (now - ts) * rate / 1000)
local allowed = tokens >= cost
if allowed then tokens = tokens - cost end
redis.call('HSET', KEYS[1], 'tokens', tokens, 'ts', now)
redis.call('PEXPIRE', KEYS[1], math.ceil(burst / rate * 1000) + 1000)
local wait = 0
if not allowed then wait = math.ceil((cost - tokens) * 1000 / rate) end
return { allowed and 1 or 0, math.floor(tokens), wait }
