import { connect } from 'cloudflare:sockets';
import { DurableObject } from 'cloudflare:workers';
import { prevenir } from './alertes.js';
import { controler } from './controles.js';
import { evaluer, retenir } from './decision.js';

/** Une seule mémoire pour toutes les exécutions : ce qui est en panne, depuis quand, et si c'est déjà annoncé. */
export class Memoire extends DurableObject {
  async controler() {
    const pannes = (await this.ctx.storage.get('pannes')) ?? {};
    const resultats = await controler(this.env.SITE, fetch);
    const { suivantes, messages } = evaluer(pannes, resultats, Date.now());
    // Un message que personne n'a reçu sera renvoyé à la minute suivante.
    const partis = [];
    for (const message of messages) {
      if (await prevenir(message, this.env, { fetch, connect })) {
        partis.push(message);
      }
    }
    await this.ctx.storage.put('pannes', retenir(pannes, suivantes, messages, partis));
  }
}

export default {
  async scheduled(_evenement, env) {
    await env.MEMOIRE.get(env.MEMOIRE.idFromName('jokko')).controler();
  },
};
