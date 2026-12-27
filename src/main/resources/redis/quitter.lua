-- Sort un visiteur des files. Sans effet s'il est déjà en rencontre.
-- KEYS : état du visiteur, file vidéo, file vocale. ARGV : visiteur
local etat = redis.call('GET', KEYS[1])
if etat and string.sub(etat, 1, 11) == 'EN_ATTENTE|' then
    redis.call('ZREM', KEYS[2], ARGV[1])
    redis.call('ZREM', KEYS[3], ARGV[1])
    redis.call('DEL', KEYS[1])
end
return ''
