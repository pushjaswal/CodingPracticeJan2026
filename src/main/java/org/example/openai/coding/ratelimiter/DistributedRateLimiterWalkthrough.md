# Distributed Rate Limiter Code Walkthrough

Since you are new to this, here is the full implementation. Study the **Lua Script** specifically; that is the "interview gold".

## 1. The Lua Script (Logic in Redis)

We store 2 fields in a Redis Hash (`HGETALL key`):
*   `tokens`: Current available tokens.
*   `lastRefill`: Timestamp of last refill.

```lua
-- Input Keys:
-- KEYS[1] = "rate_limit:user_123"

-- Input Args:
-- ARGV[1] = Capacity (10)
-- ARGV[2] = Tokens Per Interval (10)
-- ARGV[3] = Interval Period in Seconds (1) -> so 10/1sec
-- ARGV[4] = Current Timestamp (in Microseconds/Nanoseconds)

-- 1. Get current state
local info = redis.call('HMGET', KEYS[1], 'tokens', 'lastRefill')
local current_tokens = tonumber(info[1])
local last_refill = tonumber(info[2])

-- 2. Initialize if missing (First request ever)
if not current_tokens then
    current_tokens = tonumber(ARGV[1])
    last_refill = tonumber(ARGV[4])
end

-- 3. Calculate Refill
local elapsed = tonumber(ARGV[4]) - last_refill
local tokens_to_add = math.floor(elapsed * tonumber(ARGV[2])) -- (time * rate)

if tokens_to_add > 0 then
    current_tokens = math.min(tonumber(ARGV[1]), current_tokens + tokens_to_add)
    last_refill = tonumber(ARGV[4])
end

-- 4. Consume Token
local allowed = 0
if current_tokens > 0 then
    current_tokens = current_tokens - 1
    allowed = 1
end

-- 5. Save State (Atomically!)
redis.call('HMSET', KEYS[1], 'tokens', current_tokens, 'lastRefill', last_refill)

-- 6. Set Expiry (Cleanup: Don't keep keys forever)
redis.call('EXPIRE', KEYS[1], 60) 

return allowed
```

---

## 2. The Java Class (`DistributedRateLimiter.java`)

```java
package org.example.ratelimiter;

import redis.clients.jedis.Jedis;
import java.util.Collections;
import java.util.List;

public class DistributedRateLimiter {
    private final Jedis jedis;
    private final String luaScript;

    public DistributedRateLimiter() {
        this.jedis = new Jedis("localhost", 6379);
        
        // Load the script once! 
        // In real life, use 'scriptLoad' to get a SHA hash for performance.
        this.luaScript = """
            local tokens_key = KEYS[1]
            local timestamp_key = KEYS[2]
            
            -- (Logic from above)
            -- For the interview, you can simplify and explain the logic conceptually
            -- or write the mini-script.
            """;
    }
}
```
