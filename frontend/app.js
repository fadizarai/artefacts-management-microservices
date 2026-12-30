// Recupere le role actif defini sur <body data-role="..."> ('owner', 'reviewer' ou 'client')
const role=document.body.dataset.role;
// Raccourci pour document.getElementById
const $=id=>document.getElementById(id);
// Echappe les caracteres HTML speciaux pour eviter les failles XSS lors de l'affichage
const esc=s=>String(s??'').replace(/[&<>"]/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;'}[c]));
// Libelles lisibles pour chaque etat d'artefact ou de revue
const STATES={BROUILLON:'Brouillon',SOUMIS:'Soumis',EN_REVISION:'En révision',APPROUVE:'Approuvé',REJETE:'Rejeté',ARCHIVE:'Archivé',EN_ATTENTE:'En attente',EN_COURS:'En cours'};
// Ordre d'affichage des filtres d'etat dans la barre du haut
const FLOW=['BROUILLON','SOUMIS','EN_REVISION','APPROUVE','REJETE','ARCHIVE'];
// Associe chaque type d'artefact a sa caracteristique specifique
const TRAIT={document:'format',diagramme:'notation',prototype:'plateforme cible',composant:'langage'};
// Configuration des 3 interfaces (role, nom du fichier HTML, libelle menu, titre de page)
const ROLES=[['owner','proprietaire','Propriétaire','Mes artefacts'],['reviewer','reviewer','Reviewer','Revues'],['client','client','Client','Suivi client']];

// Construit la structure HTML principale de la page (en-tete, barre de recherche, zone de contenu, alertes)
document.body.innerHTML=`<header><strong>Gestion des artefacts</strong><nav>${ROLES.map(([r,f,l])=>`<a class="${r===role?'on':''}" href="${f}.html">${l}</a>`).join('')}</nav></header>
<div class="page"><div class="bar"><h1>${ROLES.find(r=>r[0]===role)[3]}</h1><input id="q" type="search" placeholder="Rechercher un artefact" aria-label="Rechercher">
${role==='owner'?'<button id="liv">Créer un livrable</button><button class="primary" id="new">Nouvel artefact</button>':''}</div>
<div id="flow"></div><main id="main">Chargement…</main></div><div id="msg" role="alert"></div>`;

let filter='',toast,actions=[];
// Ensemble des IDs d'artefacts coches pour creer un livrable
const picked=new Set();

// Affiche un message d'erreur temporaire (5 secondes) dans le bandeau #msg
function fail(e){$('msg').textContent=e.message;clearTimeout(toast);toast=setTimeout(()=>$('msg').textContent='',5000)}

// Fonction generique pour appeler l'API REST via Nginx -> gateway-service (/api/...)
async function api(path,method='GET',body){
  const r=await fetch('/api/'+path,{method,headers:{'Content-Type':'application/json'},body:body&&JSON.stringify(body)});
  const t=await r.text();
  let d=null;
  try{d=t?JSON.parse(t):null}catch{}
  if(!r.ok) throw new Error(d?.detail||d?.message||'Erreur '+r.status);
  return d;
}

// Ouvre une boite de dialogue modale HTML <dialog> avec le formulaire donne
function dialog(html){
  const d=document.createElement('dialog');
  d.innerHTML=`<form method="dialog">${html}</form>`;
  document.body.append(d);d.showModal();
  return d;
}

// Affiche une modale avec des champs de saisie et retourne les valeurs saisies (ou null si annule)
function ask(title,fields){
  return new Promise(done=>{
    const d=dialog(`<h2>${title}</h2>${fields.map(([k,l,opts])=>`<label>${l}${opts?`<select name="${k}">${opts.map(o=>`<option>${o}</option>`).join('')}</select>`:`<input name="${k}" required>`}</label>`).join('')}<div class="acts end"><button value="no" formnovalidate>Annuler</button><button class="primary" value="ok">Valider</button></div>`);
    d.onclose=()=>{done(d.returnValue==='ok'?Object.fromEntries(new FormData(d.firstChild)):null);d.remove()};
  });
}

// Execute une action asynchrone, affiche l'erreur eventuelle puis rafraichit l'ecran (deux fois pour laisser Kafka agir)
async function run(task){try{await task()}catch(e){fail(e)}refresh();setTimeout(refresh,800)}

// Cree un bouton HTML en enregistrant son callback dans le tableau global "actions"
function button(label,task,cls='',off=''){
  const k=actions.push(task)-1;
  return `<button data-a="${k}" class="${cls}" ${off?`disabled title="${off}"`:''}>${label}</button>`;
}

// Cree un bouton qui ouvre optionnellement une modale puis envoie une requete POST vers l'API
function post(label,path,body,fields,cls,off){
  return button(label,()=>run(async()=>{
    let data=body;
    if(fields){const v=await ask(label,fields);if(!v)return;data={...body,...v}}
    await api(path,'POST',data);
  }),cls,off);
}

// Charge et affiche l'historique complet des versions d'un artefact (via client-service -> gRPC)
async function history(id){
  const a=await api('client/artifacts/'+id);
  const d=dialog(`<h2>Versions de ${esc(a.name)}</h2><ol>${a.versions.map(v=>`<li><b>Version ${v.number}.0</b>, par ${esc(v.creator)}<p>${esc(v.content)}</p></li>`).join('')}</ol><div class="acts end"><button>Fermer</button></div>`);
  d.onclose=()=>d.remove();
}

// Genere le badge d'etat colore
const tag=s=>`<span class="tag ${s}">${STATES[s]||esc(s)}</span>`;
// Genere une liste HTML avec un titre si elle n'est pas vide
const list=(title,items)=>items.length?`<h4>${title}</h4><ul>${items.map(x=>`<li>${x}</li>`).join('')}</ul>`:'';

// Construit le HTML generique d'une carte d'artefact
function card(a,version,state,extra,acts){
  const traits=Object.entries(a.characteristics||{}).map(([k,v])=>`, ${esc(k)} : ${esc(v)}`).join('');
  return `<article class="${state}"><div class="head"><h3>${esc(a.name)}</h3>${tag(state)}</div>
  <p class="meta">${esc(a.type)}, version ${version}.0${traits}<br>Propriétaire : ${esc(a.owner)}, créé le ${esc(a.createdAt)}</p>
  <p>${esc(a.versions[version-1]?.content)}</p>${extra}<div class="acts">${acts}${button('Voir les versions',()=>history(a.id).catch(fail),'link')}</div></article>`;
}
const grid=(cards,empty)=>cards.length?`<div class="grid">${cards.join('')}</div>`:`<p class="empty">${empty}</p>`;

// Carte specifique a l'interface Proprietaire
function ownerCard(a,reviews,comments,isDelivered){
  const p='artifacts/'+a.id;
  const feedbacks=[],acts=[];
  // Recupere tous les feedbacks associes a cet artefact et ajoute le bouton "Marquer traite"
  for(const r of reviews.filter(r=>r.artifactId===a.id)){
    r.feedbacks.forEach((f,i)=>feedbacks.push(`${esc(f.message)} ${f.treated?'<em>(traité)</em>':post('Marquer traité',`reviews/${r.id}/feedbacks/${i}/treat`,{},null,'link')}`));
  }
  // Bouton Soumettre uniquement en BROUILLON
  if(a.state==='BROUILLON') acts.push(post('Soumettre',p+'/submit',{},null,'primary'));
  // Bouton Modifier disponible tant que l'artefact n'est pas dans un livrable et n'est pas archive
  if(!isDelivered && a.state!=='ARCHIVE') acts.push(button('Modifier',()=>run(async()=>{
    const v=await ask('Modifier',[['content','Nouveau contenu'],['creator','Créateur de cette version']]);
    if(v) await api(p,'PUT',v);
  })));
  // Bouton Archiver pour les artefacts APPROUVE ou REJETE
  if(['APPROUVE','REJETE'].includes(a.state)) acts.push(post('Archiver',p+'/archive'));
  // Case a cocher pour inclure un artefact APPROUVE dans un futur livrable
  if(a.state==='APPROUVE') acts.push(`<label class="check"><input type="checkbox" data-pick="${a.id}" ${picked.has(a.id)?'checked':''}> Pour le livrable</label>`);
  return card(a,a.versions.length,a.state,list('Feedbacks du Reviewer',feedbacks)+list('Demandes du Client',a.requests.map(esc))+list('Commentaires du Client',comments.map(esc)),acts.join(''));
}

// Carte specifique a l'interface Client
function clientCard(a,comments){
  const p=`client/artifacts/${a.id}/`,msg=[['message','Votre message']];
  let acts=post('Commenter',p+'comments',{},msg,'primary');
  // Demande de modification possible tant que l'artefact n'est pas archive
  if(a.state!=='ARCHIVE') acts+=post('Demander une modification',p+'modification-requests',{},msg);
  // Demande de validation uniquement quand l'artefact est en BROUILLON
  if(a.state==='BROUILLON') acts+=post('Demander une validation',p+'validation-requests',{},msg);
  return card(a,a.versions.length,a.state,list('Commentaires',comments.map(esc))+list('Demandes envoyées',a.requests.map(esc)),acts);
}

// Carte specifique a l'interface Reviewer
function reviewCard(r,a,reviews){
  const p='reviews/'+r.id;
  // Verifie la regle P5 : s'il reste un feedback non traite, l'approbation est bloquee
  const blocked=reviews.some(x=>x.artifactId===a.id&&x.feedbacks.some(f=>!f.treated));
  let acts='';
  if(r.state==='EN_ATTENTE') acts=post('Commencer l’examen',p+'/start',{},null,'primary');
  if(r.state==='EN_COURS') acts=post('Approuver (DoD satisfaite)',p+'/decision',{dodSatisfied:true},null,'primary',blocked?'Un feedback n’est pas traité':'')
    +post('Rejeter (DoD non satisfaite)',p+'/decision',{dodSatisfied:false},null,'danger')
    +post('Ajouter un feedback',p+'/feedbacks',{},[['message','Feedback']]);
  return card(a,r.version,r.state,list('Feedbacks',r.feedbacks.map(f=>`${esc(f.message)} <em>(${f.treated?'traité':'à traiter'})</em>`)),acts);
}

// Charge les donnees depuis la Gateway et met a jour toute la page
async function render(){
  const [all,reviews]=await Promise.all([api('artifacts'),api('reviews')]);
  const q=$('q').value.toLowerCase();
  const found=all.filter(a=>a.name.toLowerCase().includes(q));
  const arts=found.filter(a=>!filter||a.state===filter);
  // Charge les commentaires pour le client et le proprietaire
  const comments=['client','owner'].includes(role)?await Promise.all(arts.map(a=>api(`client/artifacts/${a.id}/comments`))):[];
  // Charge les livrables uniquement pour le proprietaire
  const delivered=role==='owner'?await api('deliverables'):[];
  actions=[];
  // Met a jour la barre de compteurs / filtres d'etats
  $('flow').innerHTML=FLOW.map(s=>`<button class="${s} ${filter===s?'on':''}" data-state="${s}" aria-pressed="${filter===s}"><b>${found.filter(a=>a.state===s).length}</b>${STATES[s]}</button>`).join('');
  let html='';
  if(role==='owner'){
    html=grid(arts.map((a,i)=>ownerCard(a,reviews,comments[i],delivered.some(d=>d.artifactIds.includes(a.id)))),'Aucun artefact ici. Créez-en un avec « Nouvel artefact ».');
    html+='<h2>Livrables</h2>'+grid(delivered.map(d=>`<article><h3>${esc(d.name)}</h3><ul>${d.artifactIds.map(i=>`<li>${esc(all.find(a=>a.id===i)?.name)}</li>`).join('')}</ul></article>`),'Cochez des artefacts approuvés puis créez un livrable.');
  }else if(role==='client'){
    html=grid(arts.map((a,i)=>clientCard(a,comments[i])),'Aucun artefact à consulter.');
  }else{
    const cards=open=>reviews.filter(r=>['EN_ATTENTE','EN_COURS'].includes(r.state)===open)
      .map(r=>{const a=arts.find(x=>x.id===r.artifactId);return a?reviewCard(r,a,reviews):''}).filter(Boolean);
    html='<h2>À traiter</h2>'+grid(cards(true),'Aucune revue en attente.')+'<h2>Terminées</h2>'+grid(cards(false),'Aucune revue terminée.');
  }
  $('main').innerHTML=html;
}

const refresh=()=>render().catch(fail);
// Delegation d'evenements sur les boutons d'action, les cases a cocher, les filtres et la recherche
$('main').onclick=e=>{const k=e.target.dataset.a;if(k!==undefined)actions[k]()};
$('main').onchange=e=>{const id=e.target.dataset.pick;if(id)e.target.checked?picked.add(id):picked.delete(id)};
$('flow').onclick=e=>{const s=e.target.closest('button')?.dataset.state;if(s){filter=filter===s?'':s;refresh()}};
$('q').oninput=refresh;

// Boutons specifiques au proprietaire : creation d'artefact et creation de livrable
if(role==='owner'){
  $('new').onclick=()=>run(async()=>{
    const v=await ask('Nouvel artefact',[['name','Nom'],['type','Type',Object.keys(TRAIT)],['trait','Caractéristique (format, notation, plateforme ou langage)'],['description','Description'],['owner','Propriétaire'],['content','Contenu']]);
    if(!v)return;
    const {trait,...a}=v;
    await api('artifacts','POST',{...a,characteristics:{[TRAIT[a.type]]:trait}});
  });
  $('liv').onclick=()=>run(async()=>{
    if(!picked.size) throw new Error('Cochez au moins un artefact approuvé.');
    const v=await ask('Nouveau livrable',[['name','Nom du livrable']]);
    if(!v)return;
    await api('deliverables','POST',{name:v.name,artifactIds:[...picked]});
    picked.clear();
  });
}

// Chargement initial puis rafraichissement automatique toutes les 5 secondes
refresh();setInterval(refresh,5000);
