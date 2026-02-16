package org.example.openai.coding.ratelimiter;

import redis.clients.jedis.Jedis;

import java.util.Collections;
import java.util.List;

public class DistributedRateLimiter {

    private final Jedis jedis;
    private final String luaScript;

    public DistributedRateLimiter() {
        this.jedis = new Jedis("localhost", 6379);
        this.luaScript = """
              local key = KEYS[1]
              local capacity = tonumber(ARGV[1])
              local rate = tonumber(ARGV[2])
              local now = tonumber(ARGV[3])

              -- 1. Fetch State
              local info = redis.call('HMGET', key, 'tokens', 'last_refill')
              local tokens = tonumber(info[1])
              local last_refill = tonumber(info[2])

              -- 2. Init if Empty
              if not tokens then
                  tokens = capacity
                  last_refill = now
              end

              -- 3. Refill
              local elapsed = now - last_refill
              if elapsed > 0 then
                  local added = elapsed * rate
                  tokens = math.min(capacity, tokens + added)
                  last_refill = now
              end

              -- 4. Consume
              local allowed = 0
              if tokens >= 1 then
                  tokens = tokens - 1
                  allowed = 1
                  redis.call('HMSET', key, 'tokens', tokens, 'last_refill', last_refill)
                  redis.call('EXPIRE', key, 60)
              end

              return allowed
              """;
    }

    public boolean allow(String clientId) {
        String key = "rate_limit:" + clientId;
        long now = System.currentTimeMillis() / 1000;
        Object result = jedis.eval(luaScript,
                Collections.singletonList(key),
                List.of("10", "10", String.valueOf(now))
        );
        return (Long)result == 1L;
    }
}
