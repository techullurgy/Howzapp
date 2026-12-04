package com.techullurgy.howzapp.server.realtime.data.redis

import org.springframework.data.redis.core.script.RedisScript

/**
 * Lua scripts of [RedisConnectionRegistry]. Each runs atomically, so two devices of one user connecting or
 * disconnecting at the same moment can't both (or neither) see themselves as the first / last. Time is Redis server
 * time, so instances with skewed clocks agree on who is alive.
 */
internal object RegistryScripts {

    /** `local now` in epoch ms, and `liveCount(connKey, skipField)`: connections of the user on live instances. */
    private const val PRELUDE = """
local t = redis.call('TIME')
local now = tonumber(t[1]) * 1000 + math.floor(tonumber(t[2]) / 1000)
local function alive(instance)
  local untilMs = redis.call('HGET', '{rt}:instances', instance)
  return untilMs and tonumber(untilMs) > now
end
local function liveCount(connKey, skipField)
  local entries = redis.call('HGETALL', connKey)
  local count = 0
  for i = 1, #entries, 2 do
    if entries[i] ~= skipField and alive(entries[i + 1]) then count = count + 1 end
  end
  return count
end
"""

    /** KEYS: conn, users(instance), instances. ARGV: connection, instance, userId. Returns 1 when first. */
    val register: RedisScript<Long> = RedisScript.of(
        PRELUDE + """
local live = liveCount(KEYS[1], ARGV[1])
redis.call('HSET', KEYS[1], ARGV[1], ARGV[2])
redis.call('SADD', KEYS[2], ARGV[3])
if live == 0 then return 1 else return 0 end
""",
        Long::class.java,
    )

    /** KEYS: conn, users(instance), instances. ARGV: connection, instance, userId. Returns 1 when it was the last. */
    val unregister: RedisScript<Long> = RedisScript.of(
        PRELUDE + """
if redis.call('HDEL', KEYS[1], ARGV[1]) == 0 then return 0 end
local entries = redis.call('HGETALL', KEYS[1])
local stillHere = false
for i = 2, #entries, 2 do
  if entries[i] == ARGV[2] then stillHere = true end
end
if not stillHere then redis.call('SREM', KEYS[2], ARGV[3]) end
if liveCount(KEYS[1], nil) == 0 then return 1 else return 0 end
""",
        Long::class.java,
    )

    /** KEYS: conn, instances. Returns the live instances holding a connection of the user. */
    @Suppress("UNCHECKED_CAST")
    val instancesOf: RedisScript<List<String>> = RedisScript.of(
        PRELUDE + """
local entries = redis.call('HGETALL', KEYS[1])
local seen = {}
local result = {}
for i = 2, #entries, 2 do
  local instance = entries[i]
  if not seen[instance] and alive(instance) then
    seen[instance] = true
    table.insert(result, instance)
  end
end
return result
""",
        List::class.java as Class<List<String>>,
    )

    /** KEYS: instances. ARGV: instance, alive-for ms. */
    val heartbeat: RedisScript<Long> = RedisScript.of(
        PRELUDE + """
redis.call('HSET', KEYS[1], ARGV[1], now + tonumber(ARGV[2]))
return 1
""",
        Long::class.java,
    )

    /** KEYS: instances. Removes and returns the instances whose time ran out (HDEL hands each to one caller). */
    @Suppress("UNCHECKED_CAST")
    val claimDead: RedisScript<List<String>> = RedisScript.of(
        PRELUDE + """
local entries = redis.call('HGETALL', KEYS[1])
local result = {}
for i = 1, #entries, 2 do
  if tonumber(entries[i + 1]) <= now and redis.call('HDEL', KEYS[1], entries[i]) == 1 then
    table.insert(result, entries[i])
  end
end
return result
""",
        List::class.java as Class<List<String>>,
    )

    /**
     * KEYS: users(instance), instances. ARGV: instance, connection key prefix. Drops the instance and its connections;
     * returns the users that had one there and now have no live connection. The per-user hashes are reached through
     * the prefix (same `{rt}` slot).
     */
    @Suppress("UNCHECKED_CAST")
    val removeInstance: RedisScript<List<String>> = RedisScript.of(
        PRELUDE + """
redis.call('HDEL', KEYS[2], ARGV[1])
local users = redis.call('SMEMBERS', KEYS[1])
local result = {}
for _, user in ipairs(users) do
  local connKey = ARGV[2] .. user
  local entries = redis.call('HGETALL', connKey)
  local removed = false
  for i = 1, #entries, 2 do
    if entries[i + 1] == ARGV[1] then
      redis.call('HDEL', connKey, entries[i])
      removed = true
    end
  end
  if removed and liveCount(connKey, nil) == 0 then table.insert(result, user) end
end
redis.call('DEL', KEYS[1])
return result
""",
        List::class.java as Class<List<String>>,
    )
}
