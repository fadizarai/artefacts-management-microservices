const role=document.body.dataset.role;
const $=id=>document.getElementById(id);
const esc=s=>String(s??'').replace(/[&<>"]/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;'}[c]));
const STATES={BROUILLON:'Brouillon',SOUMIS:'Soumis',EN_REVISION:'En révision',APPROUVE:'Approuvé',REJETE:'Rejeté',ARCHIVE:'Archivé',EN_ATTENTE:'En attente',EN_COURS:'En cours'};
const FLOW=['BROUILLON','SOUMIS','EN_REVISION','APPROUVE','REJETE','ARCHIVE'];
const TRAIT={document:'format',diagramme:'notation',prototype:'plateforme cible',composant:'langage'};
const ROLES=[['owner','proprietaire','Propriétaire','Mes artefacts'],['reviewer','reviewer','Reviewer','Revues'],['client','client','Client','Suivi client']];
document.body.innerHTML=`<header><strong>Gestion des artefacts</strong><nav>${ROLES.map(([r,f,l])=>`<a class="${r===role?'on':''}" href="${f}.html">${l}</a>`).join('')}</nav></header>
<div class="page"><div class="bar"><h1>${ROLES.find(r=>r[0]===role)[3]}</h1><input id="q" type="search" placeholder="Rechercher un artefact" aria-label="Rechercher">
${role==='owner'?'<button id="liv">Créer un livrable</button><button class="primary" id="new">Nouvel artefact</button>':''}</div>
<div id="flow"></div><main id="main">Chargement…</main></div><div id="msg" role="alert"></div>`;

let filter='',toast,actions=[];
const picked=new Set();
function fail(e){$('msg').textContent=e.message;clearTimeout(toast);toast=setTimeout(()=>$('msg').textContent='',5000)}
async function api(path,method='GET',body){
  const r=await fetch('/api/'+path,{method,headers:{'Content-Type':'application/json'},body:body&&JSON.stringify(body)});
  const t=await r.text();
  let d=null;
  try{d=t?JSON.parse(t):null}catch{}
  if(!r.ok) throw new Error(d?.detail||d?.message||'Erreur '+r.status);
  return d;
}
function dialog(html){
  const d=document.createElement('dialog');
  d.innerHTML=`<form method="dialog">${html}</form>`;
  document.body.append(d);d.showModal();
  return d;
}
function ask(title,fields){
  return new Promise(done=>{
    const d=dialog(`<h2>${title}</h2>${fields.map(([k,l,opts])=>`<label>${l}${opts?`<select name="${k}">${opts.map(o=>`<option>${o}</option>`).join('')}</select>`:`<input name="${k}" required>`}</label>`).join('')}<div class="acts end"><button value="no" formnovalidate>Annuler</button><button class="primary" value="ok">Valider</button></div>`);
    d.onclose=()=>{done(d.returnValue==='ok'?Object.fromEntries(new FormData(d.firstChild)):null);d.remove()};
  });
}
async function run(task){try{await task()}catch(e){fail(e)}refresh();setTimeout(refresh,800)}
function button(label,task,cls='',off=''){
  const k=actions.push(task)-1;
  return `<button data-a="${k}" class="${cls}" ${off?`disabled title="${off}"`:''}>${label}</button>`;
}
function post(label,path,body,fields,cls,off){
  return button(label,()=>run(async()=>{
    let data=body;
    if(fields){const v=await ask(label,fields);if(!v)return;data={...body,...v}}
    await api(path,'POST',data);
  }),cls,off);
}
async function history(id){
  const a=await api('client/artifacts/'+id);
  const d=dialog(`<h2>Versions de ${esc(a.name)}</h2><ol>${a.versions.map(v=>`<li><b>Version ${v.number}.0</b>, par ${esc(v.creator)}<p>${esc(v.content)}</p></li>`).join('')}</ol><div class="acts end"><button>Fermer</button></div>`);
  d.onclose=()=>d.remove();
}
const tag=s=>`<span class="tag ${s}">${STATES[s]||esc(s)}</span>`;
const list=(title,items)=>items.length?`<h4>${title}</h4><ul>${items.map(x=>`<li>${x}</li>`).join('')}</ul>`:'';
function card(a,version,state,extra,acts){
  const traits=Object.entries(a.characteristics||{}).map(([k,v])=>`, ${esc(k)} : ${esc(v)}`).join('');
  return `<article class="${state}"><div class="head"><h3>${esc(a.name)}</h3>${tag(state)}</div>
  <p class="meta">${esc(a.type)}, version ${version}.0${traits}<br>Propriétaire : ${esc(a.owner)}, créé le ${esc(a.createdAt)}</p>
  <p>${esc(a.versions[version-1]?.content)}</p>${extra}<div class="acts">${acts}${button('Voir les versions',()=>history(a.id).catch(fail),'link')}</div></article>`;
}
const grid=(cards,empty)=>cards.length?`<div class="grid">${cards.join('')}</div>`:`<p class="empty">${empty}</p>`;

function ownerCard(a,reviews,comments,isDelivered){
  const p='artifacts/'+a.id;
  const feedbacks=[],acts=[];
  for(const r of reviews.filter(r=>r.artifactId===a.id)){
    r.feedbacks.forEach((f,i)=>feedbacks.push(`${esc(f.message)} ${f.treated?'<em>(traité)</em>':post('Marquer traité',`reviews/${r.id}/feedbacks/${i}/treat`,{},null,'link')}`));
  }
  if(a.state==='BROUILLON') acts.push(post('Soumettre',p+'/submit',{},null,'primary'));
  if(!isDelivered && a.state!=='ARCHIVE') acts.push(button('Modifier',()=>run(async()=>{
    const v=await ask('Modifier',[['content','Nouveau contenu'],['creator','Créateur de cette version']]);
    if(v) await api(p,'PUT',v);
  })));
  if(['APPROUVE','REJETE'].includes(a.state)) acts.push(post('Archiver',p+'/archive'));
  if(a.state==='APPROUVE') acts.push(`<label class="check"><input type="checkbox" data-pick="${a.id}" ${picked.has(a.id)?'checked':''}> Pour le livrable</label>`);
  return card(a,a.versions.length,a.state,list('Feedbacks du Reviewer',feedbacks)+list('Demandes du Client',a.requests.map(esc))+list('Commentaires du Client',comments.map(esc)),acts.join(''));
}
function clientCard(a,comments){
  const p=`client/artifacts/${a.id}/`,msg=[['message','Votre message']];
  let acts=post('Commenter',p+'comments',{},msg,'primary');
  if(a.state!=='ARCHIVE') acts+=post('Demander une modification',p+'modification-requests',{},msg);
  if(a.state==='BROUILLON') acts+=post('Demander une validation',p+'validation-requests',{},msg);
  return card(a,a.versions.length,a.state,list('Commentaires',comments.map(esc))+list('Demandes envoyées',a.requests.map(esc)),acts);
}
function reviewCard(r,a,reviews){
  const p='reviews/'+r.id;
  const blocked=reviews.some(x=>x.artifactId===a.id&&x.feedbacks.some(f=>!f.treated));
  let acts='';
  if(r.state==='EN_ATTENTE') acts=post('Commencer l’examen',p+'/start',{},null,'primary');
  if(r.state==='EN_COURS') acts=post('Approuver (DoD satisfaite)',p+'/decision',{dodSatisfied:true},null,'primary',blocked?'Un feedback n’est pas traité':'')
    +post('Rejeter (DoD non satisfaite)',p+'/decision',{dodSatisfied:false},null,'danger')
    +post('Ajouter un feedback',p+'/feedbacks',{},[['message','Feedback']]);
  return card(a,r.version,r.state,list('Feedbacks',r.feedbacks.map(f=>`${esc(f.message)} <em>(${f.treated?'traité':'à traiter'})</em>`)),acts);
}
async function render(){
  const [all,reviews]=await Promise.all([api('artifacts'),api('reviews')]);
  const q=$('q').value.toLowerCase();
  const found=all.filter(a=>a.name.toLowerCase().includes(q));
  const arts=found.filter(a=>!filter||a.state===filter);
  const comments=['client','owner'].includes(role)?await Promise.all(arts.map(a=>api(`client/artifacts/${a.id}/comments`))):[];
  const delivered=role==='owner'?await api('deliverables'):[];
  actions=[];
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
$('main').onclick=e=>{const k=e.target.dataset.a;if(k!==undefined)actions[k]()};
$('main').onchange=e=>{const id=e.target.dataset.pick;if(id)e.target.checked?picked.add(id):picked.delete(id)};
$('flow').onclick=e=>{const s=e.target.closest('button')?.dataset.state;if(s){filter=filter===s?'':s;refresh()}};
$('q').oninput=refresh;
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
refresh();setInterval(refresh,5000);
