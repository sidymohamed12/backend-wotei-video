-- Sort un visiteur de la file. Sans effet s'il est déjà en rencontre.
-- KEYS : état du visiteur. ARGV : visiteur, préfixe des files
local etat = redis.call('GET', KEYS[1])
if etat and string.sub(etat, 1, 11) == 'EN_ATTENTE|' then
    redis.call('ZREM', ARGV[2] .. string.sub(etat, 12), ARGV[1])
    redis.call('DEL', KEYS[1])
end
return ''
