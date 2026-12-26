-- Met un visiteur en relation avec le plus ancien candidat qu'il n'a pas vu récemment. À défaut, avec
-- celui qu'il a quitté depuis le plus longtemps. S'il n'y a personne, le met en attente.
-- KEYS : file, état du visiteur, récents du visiteur
-- ARGV : visiteur, heure en ms, rencontre, pays, préfixe des états, durée de vie en s,
--        candidats au plus, durée des récents en ms, visiteurs bloqués
-- Retour : le candidat et son pays, séparés par « | », ou une chaîne vide
local moi, maintenant, rencontre, pays = ARGV[1], tonumber(ARGV[2]), ARGV[3], ARGV[4]
local prefixe, vie = ARGV[5], tonumber(ARGV[6])
local attente = 'EN_ATTENTE|'

local etat = redis.call('GET', KEYS[2])
if etat and string.sub(etat, 1, 8) == 'APPARIE|' then
    return ''
end

local recent = tonumber(ARGV[8])
local choisi, sonEtat, quitteLe

for _, candidat in ipairs(redis.call('ZRANGE', KEYS[1], 0, tonumber(ARGV[7]) - 1)) do
    if candidat ~= moi and not string.find(ARGV[9], candidat, 1, true) then
        local cle = prefixe .. candidat
        local etatCandidat = redis.call('GET', cle)
        if not etatCandidat or string.sub(etatCandidat, 1, #attente) ~= attente then
            redis.call('ZREM', KEYS[1], candidat)
        else
            local vu = redis.call('ZSCORE', KEYS[3], candidat)
            if not vu or maintenant - tonumber(vu) >= recent then
                choisi, sonEtat = candidat, etatCandidat
                break
            elseif not choisi or tonumber(vu) < quitteLe then
                choisi, sonEtat, quitteLe = candidat, etatCandidat, tonumber(vu)
            end
        end
    end
end

if choisi then
    redis.call('ZREM', KEYS[1], moi, choisi)
    local sonPays = string.sub(sonEtat, #attente + 1)
    local suite = '|' .. rencontre .. '|'
    redis.call('SET', KEYS[2], 'APPARIE|' .. pays .. suite .. choisi .. '|INITIATEUR|' .. sonPays, 'EX', vie)
    redis.call('SET', prefixe .. choisi, 'APPARIE|' .. sonPays .. suite .. moi .. '|REPONDANT|' .. pays, 'EX', vie)
    return choisi .. '|' .. sonPays
end

redis.call('ZADD', KEYS[1], 'NX', maintenant, moi)
redis.call('SET', KEYS[2], attente .. pays, 'EX', vie)
return ''
