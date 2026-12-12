// ================================================================
//  BloodLink — Shared Engine (db + auth + notifications + matching)
// ================================================================

// ── DB ───────────────────────────────────────────────────────────
const DB = {
  get(t)       { return JSON.parse(localStorage.getItem('bl_'+t)||'[]'); },
  set(t,d)     { localStorage.setItem('bl_'+t, JSON.stringify(d)); },
  insert(t,r)  {
    const rows = this.get(t);
    r.id = rows.length ? Math.max(...rows.map(x=>x.id))+1 : 1;
    rows.push(r); this.set(t,rows); return r.id;
  },
  update(t,id,p){ this.set(t, this.get(t).map(r=>r.id===id?{...r,...p}:r)); },
  delete(t,id)  { this.set(t, this.get(t).filter(r=>r.id!==id)); },
  find(t,fn)    { return this.get(t).find(fn)||null; },
  where(t,fn)   { return this.get(t).filter(fn); },
};

// ── Simple password hash (not cryptographic — demo only) ─────────
function hashPw(pw){ let h=0; for(const c of pw) h=(h<<5)-h+c.charCodeAt(0)|0; return String(h); }

// ── Auth ─────────────────────────────────────────────────────────
const Auth = {
  current() { return JSON.parse(sessionStorage.getItem('bl_user')||'null'); },
  login(user){ sessionStorage.setItem('bl_user', JSON.stringify(user)); },
  logout()   { sessionStorage.removeItem('bl_user'); window.location.href='auth.html'; },
  require(role){
    const u = this.current();
    if(!u){ window.location.href='auth.html'; return null; }
    if(role && u.role!==role && u.role!=='admin'){ window.location.href='auth.html'; return null; }
    return u;
  }
};

// ── Blood compatibility: donor → recipients ───────────────────────
const COMPAT = {
  'O-' :['O-','O+','A-','A+','B-','B+','AB-','AB+'],
  'O+' :['O+','A+','B+','AB+'],
  'A-' :['A-','A+','AB-','AB+'],
  'A+' :['A+','AB+'],
  'B-' :['B-','B+','AB-','AB+'],
  'B+' :['B+','AB+'],
  'AB-':['AB-','AB+'],
  'AB+':['AB+'],
};
const ALL_GROUPS = ['A+','A-','B+','B-','O+','O-','AB+','AB-'];

// donor blood groups that can donate to a given recipient blood group
function compatDonorGroups(recipientBlood){
  return ALL_GROUPS.filter(bg => COMPAT[bg]?.includes(recipientBlood));
}

// ── Eligibility ───────────────────────────────────────────────────
function isEligible(donorRow){
  if(!donorRow.available) return false;
  if(!donorRow.lastDonation) return true;
  return Math.floor((Date.now()-new Date(donorRow.lastDonation))/86400000) >= 90;
}
function daysUntilEligible(donorRow){
  if(!donorRow.lastDonation) return 0;
  const days = Math.floor((Date.now()-new Date(donorRow.lastDonation))/86400000);
  return Math.max(0, 90-days);
}

// ── City match ────────────────────────────────────────────────────
function cityMatch(a,b){
  a=a.toLowerCase(); b=b.toLowerCase();
  return a.includes(b)||b.includes(a);
}

// ── Notifications ─────────────────────────────────────────────────
const Notif = {
  send(toUserId, type, title, body, meta={}){
    DB.insert('notifications',{toUserId,type,title,body,meta,read:false,createdAt:new Date().toISOString()});
    // If the recipient is the current user, refresh badge + show toast
    const me = Auth.current();
    if(me && me.id===toUserId){ updateBadge(); showToast(type,title,body); }
  },
  markRead(id){ DB.update('notifications',id,{read:true}); updateBadge(); },
  clearAll(userId){ DB.set('notifications', DB.get('notifications').filter(n=>n.toUserId!==userId)); updateBadge(); },
  forUser(userId){ return DB.where('notifications',n=>n.toUserId===userId).slice().reverse(); },
  unreadCount(userId){ return DB.where('notifications',n=>n.toUserId===userId&&!n.read).length; }
};

// ── Match engine ──────────────────────────────────────────────────
// Called when a request is posted: notify eligible donors
function notifyDonorsForRequest(req){
  const groups = compatDonorGroups(req.blood);
  const allDonors = DB.get('donors');
  // same city first, then other cities
  const sameCity = allDonors.filter(d=>isEligible(d)&&groups.includes(d.blood)&&cityMatch(d.city||'',req.location));
  const otherCity= allDonors.filter(d=>isEligible(d)&&groups.includes(d.blood)&&!cityMatch(d.city||'',req.location));
  const targets  = sameCity.length ? sameCity : otherCity; // widen if none nearby

  targets.forEach(d=>{
    const alreadyNotified = DB.find('notifications',n=>
      n.toUserId===d.userId && n.meta?.requestId===req.id && n.type==='request_alert'
    );
    if(alreadyNotified) return;
    const proximity = cityMatch(d.city||'',req.location) ? 'in your city' : 'nearby';
    Notif.send(d.userId,'request_alert',
      `🩸 Blood Needed — ${req.blood}`,
      `A ${req.blood} request (${req.urgency}) at ${req.hospital}, ${req.location} needs your help ${proximity}.`,
      {requestId:req.id}
    );
  });
  return targets.length;
}

// Called when a donor registers or toggles available: notify open requesters
function notifyRequestersForDonor(donor){
  const openReqs = DB.where('requests',r=>r.status==='open');
  openReqs.forEach(req=>{
    if(!COMPAT[donor.blood]?.includes(req.blood)) return;
    Notif.send(req.userId,'donor_available',
      `✅ Matching Donor Available`,
      `A ${donor.blood} donor is now available ${cityMatch(donor.city||'',req.location)?'in your city':'nearby'} for your ${req.blood} request at ${req.hospital}.`,
      {donorUserId:donor.userId, requestId:req.id}
    );
  });
}

// ── Badge (call on every page that has a bell) ────────────────────
function updateBadge(){
  const me = Auth.current(); if(!me) return;
  const count = Notif.unreadCount(me.id);
  document.querySelectorAll('.notif-badge').forEach(el=>{
    el.textContent = count>9?'9+':count;
    el.classList.toggle('hidden', count===0);
  });
}

// ── Toast ─────────────────────────────────────────────────────────
function showToast(type,title,body){
  const c = document.getElementById('toastContainer'); if(!c) return;
  const icons={request_alert:'🩸',donor_available:'✅',donor_accepted:'💚',donor_declined:'❌',fulfilled:'💙',closed:'🔒'};
  const t = document.createElement('div'); t.className='toast';
  t.innerHTML=`<div class="toast-icon">${icons[type]||'🔔'}</div>
    <div class="toast-content"><div class="toast-title">${title}</div><div class="toast-msg">${body}</div></div>
    <button class="toast-close" onclick="dismissToast(this.parentElement)"><i class="fas fa-xmark"></i></button>`;
  c.appendChild(t);
  setTimeout(()=>dismissToast(t),6000);
}
function dismissToast(el){
  if(!el||!el.parentElement) return;
  el.classList.add('removing');
  setTimeout(()=>el.remove(),300);
}

// ── Notification panel (shared across dashboards) ─────────────────
function toggleNotifPanel(){
  const panel=document.getElementById('notifPanel');
  const overlay=document.getElementById('notifOverlay');
  if(!panel) return;
  const open=!panel.classList.contains('hidden');
  panel.classList.toggle('hidden',open);
  overlay.classList.toggle('hidden',open);
  if(!open) renderNotifPanel();
}

function renderNotifPanel(){
  const list=document.getElementById('notifList'); if(!list) return;
  const me=Auth.current(); if(!me) return;
  const notifs=Notif.forUser(me.id);
  if(!notifs.length){
    list.innerHTML=`<div class="notif-empty"><i class="fas fa-bell-slash"></i><p>No notifications yet.</p></div>`;
    return;
  }
  const iconMap={request_alert:'fa-tint',donor_available:'fa-user-check',donor_accepted:'fa-handshake',donor_declined:'fa-xmark',fulfilled:'fa-circle-check',closed:'fa-lock'};
  list.innerHTML='';
  notifs.forEach(n=>{
    const card=document.createElement('div');
    card.className=`notif-card ${n.read?'read':'unread'}`;
    card.innerHTML=`
      <div class="notif-card-top">
        <div class="notif-type-icon ${n.type}"><i class="fas ${iconMap[n.type]||'fa-bell'}"></i></div>
        <div style="flex:1"><div class="notif-title">${n.title}</div></div>
      </div>
      <div class="notif-body">${n.body}</div>
      <div class="notif-meta">
        <span class="notif-time">${timeAgo(n.createdAt)}</span>
        ${!n.read?`<button class="notif-read-btn" onclick="Notif.markRead(${n.id});renderNotifPanel()">Mark read</button>`:'<span style="font-size:0.75rem;color:#555">Read</span>'}
      </div>`;
    list.appendChild(card);
  });
}

function timeAgo(iso){
  const s=Math.floor((Date.now()-new Date(iso))/1000);
  if(s<60) return 'Just now';
  if(s<3600) return Math.floor(s/60)+'m ago';
  if(s<86400) return Math.floor(s/3600)+'h ago';
  return Math.floor(s/86400)+'d ago';
}

// ── Seed demo data (only on first ever load) ──────────────────────
function seedDemo(){
  if(DB.get('users').length) return;

  // Demo donor account
  const dId = DB.insert('users',{name:'Arjun Sharma',email:'donor@demo.com',passwordHash:hashPw('donor123'),phone:'+91 98765 43210',role:'donor',city:'Koramangala',createdAt:new Date().toISOString()});
  DB.insert('donors',{userId:dId,blood:'O+',weight:72,age:28,area:'Koramangala',city:'Koramangala',lastDonation:'2024-09-01',available:true});

  // Demo requester account
  const rId = DB.insert('users',{name:'Manipal Hospital',email:'req@demo.com',passwordHash:hashPw('req123'),phone:'+91 80 1234 5678',role:'requester',city:'Whitefield',createdAt:new Date().toISOString()});
  DB.insert('requests',{userId:rId,blood:'O+',units:2,hospital:'Manipal Hospital',location:'Whitefield',urgency:'critical',contact:'+91 80 1234 5678',notes:'',status:'open',createdAt:new Date().toISOString()});

  // Demo admin
  DB.insert('users',{name:'Admin',email:'admin@demo.com',passwordHash:hashPw('admin123'),phone:'',role:'admin',city:'',createdAt:new Date().toISOString()});
}
