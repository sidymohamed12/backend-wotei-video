-- Met un visiteur en relation avec le plus ancien candidat possible, sinon le met en attente.
-- KEYS : file, état du visiteur, récents du visiteur
-- ARGV : visiteur, heure en ms, rencontre, pays, préfixe des états, durée de vie en s,
--        candidats au plus, délai long en ms, délai court en ms, seuil de monde, visiteurs bloqués
-- Retour : le candidat et son pays, séparés par « | », ou une chaîne vide
local moi, maintenant, rencontre, pays = ARGV[1], tonumber(ARGV[2]), ARGV[3], ARGV[4]
local prefixe, vie = ARGV[5], tonumber(ARGV[6])
local attente = 'EN_ATTENTE|'

local etat = redis.call('GET', KEYS[2])
if etat and string.sub(etat, 1, 8) == 'APPARIE|' then
    return ''
end

local delai = tonumber(ARGV[8])
if redis.call('ZCARD', KEYS[1]) < tonumber(ARGV[10]) then
    delai = tonumber(ARGV[9])
end

for _, candidat in ipairs(redis.call('ZRANGE', KEYS[1], 0, tonumber(ARGV[7]) - 1)) do
    if candidat ~= moi and not string.find(ARGV[11], candidat, 1, true) then
        local cle = prefixe .. candidat
        local etatCandidat = redis.call('GET', cle)
        if not etatCandidat or string.sub(etatCandidat, 1, #attente) ~= attente then
            redis.call('ZREM', KEYS[1], candidat)
        else
            local vu = redis.call('ZSCORE', KEYS[3], candidat)
            if not vu or maintenant - tonumber(vu) >= delai then
                redis.call('ZREM', KEYS[1], moi, candidat)
                local sonPays = string.sub(etatCandidat, #attente + 1)
                local suite = '|' .. rencontre .. '|'
                redis.call('SET', KEYS[2],
                    'APPARIE|' .. pays .. suite .. candidat .. '|INITIATEUR|' .. sonPays, 'EX', vie)
                redis.call('SET', cle,
                    'APPARIE|' .. sonPays .. suite .. moi .. '|REPONDANT|' .. pays, 'EX', vie)
                return candidat .. '|' .. sonPays
            end
        end
    end
end

redis.call('ZADD', KEYS[1], 'NX', maintenant, moi)
redis.call('SET', KEYS[2], attente .. pays, 'EX', vie)
return ''
