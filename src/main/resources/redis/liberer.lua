-- Libère les deux participants, seulement s'ils sont encore dans cette rencontre.
-- KEYS : états de A et B, récents de A et B
-- ARGV : rencontre, A, B, éviter de se retrouver (1 ou 0), heure en ms, durée des récents en ms
for i = 1, 2 do
    local etat = redis.call('GET', KEYS[i])
    if etat and string.find(etat, ARGV[1], 1, true) then
        redis.call('DEL', KEYS[i])
    end
end
if ARGV[4] == '1' then
    redis.call('ZADD', KEYS[3], ARGV[5], ARGV[3])
    redis.call('PEXPIRE', KEYS[3], ARGV[6])
    redis.call('ZADD', KEYS[4], ARGV[5], ARGV[2])
    redis.call('PEXPIRE', KEYS[4], ARGV[6])
end
return ''
