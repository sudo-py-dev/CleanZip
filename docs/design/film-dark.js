const bg=(c)=>{g.fillStyle=c;g.fillRect(0,0,W,H)}
const top_=(title,path,ink,quiet)=>{text(title,20,66,26,ink,700);text(path,20,94,14,quiet);icon('search',W-72,66,24,ink);icon('more',W-30,66,24,ink)}
// one button that changes: list of [from second, word, icon], fill = progress or null
const pill=(x,w,y,t,steps,main,on,o={})=>{
  let i=0;steps.forEach((s,n)=>{if(t>=s[0])i=n})
  const k=i?ease((t-steps[i][0])/.3):1,s=o.at?o.at.reduce((a,v)=>a*give(t,v),1):1
  save(()=>{g.translate(x+w/2,y+28);g.scale(s,s);g.translate(-w/2,-28);rr(0,0,w,56,28);g.clip()
    g.fillStyle=o.line||main;g.fillRect(0,0,w,56)
    if(o.fill!=null){g.fillStyle=o.dim;g.fillRect(0,0,w,56);g.fillStyle=main;g.fillRect(0,0,w*cl(o.fill),56)}
    const one=(v,a)=>{if(a<=0)return;const L=tw(v[1],16,500)+32;save(()=>{g.globalAlpha=a;icon(v[2],w/2-L/2+12,28,22,on);text(v[1],w/2-L/2+32,29,16,on,500)})}
    if(k<1)one(steps[i-1],1-ease(k*2));one(steps[i],ease(k*2-1)||(k>=1?1:0))})}
const row=(y,ic,name,info,p,a=1,x=0)=>save(()=>{g.globalAlpha*=a;rr(20+x,y+9,40,40,12);g.fillStyle=p.soft;g.fill();icon(ic,40+x,y+29,22,p.tint);text(name,74+x,y+29,16,p.ink,500);text(info,W-20+x,y+29,14,p.quiet,400,'right')})
const pct=(a,b,t)=>cl((t-a)/(b-a))

// A. The file in the list opens in its place: the list parts, the content comes out between
const PA={bg:'#0F1220',ink:'#E8EBF7',quiet:'#A7B0CE',main:'#3452E1',soft:'#232B47',tint:'#AFC0FF'}
function A(t){
  bg(PA.bg)
  const open=sp(t-1.05,.78,120)-sp(t-6.1,.9,130),work=pct(3.3,6,t),land=sp(t-6.15,.7,130)-ease((t-8.4)/.45)
  const y0=124,R=58,extra=250*open,nf=R*cl(land,0,1.1)
  row(y0,'folder','Work','12 items',PA);row(y0+R,'image','Sunset.jpg','6 MB',PA)
  // the new folder grows out of the archive
  if(land>.02)save(()=>{rr(0,y0+2*R,W,nf,0);g.clip();rr(12,y0+2*R+2,W-24,R-4,16);g.fillStyle='#15392B';g.fill();row(y0+2*R-(1-cl(land))*30,'folder','Trip','new, 402 MB',{...PA,soft:'#1F4F3C',tint:'#7BDCB0'},cl(land))})
  const ay=y0+2*R+nf,h=R+extra
  save(()=>{shadow(16*cl(open),.16*cl(open),6);rr(12,ay+2,W-24,h-4,20);g.fillStyle=lerpC(PA.bg,'#1B2136',open*2);g.fill()})
  // the two halves of the sleeve
  save(()=>{rr(12,ay+2,W-24,h-4,20);g.clip()
    if(open>.01){const files=[['PH','8 photos','180 MB'],['movie','Dive.mp4','110 MB'],['file','Tickets.pdf','1 MB']]
      files.forEach((f,i)=>{const k=cl(sp(t-1.15-.08*i,.8,130)),yy=ay+R+6+(i?92+(i-1)*56:0)-(1-k)*70*(i+1),hh=i?52:88,done=cl(work*3-i),gone=ease((t-6.05)/.2)
        save(()=>{g.globalAlpha=k*(1-gone)
          if(i===0)[0,1,2,3,0].forEach((p,n)=>{const s=63,x=28+n*(s+10)
            save(()=>{rr(x,yy+6,s,s+10,14);g.clip();cover(n%2?STAT[n%3]:PART[p],x,yy+6,s,s+10)
              const d=cl(done*5-n);if(work>0){g.fillStyle='rgba(20,26,46,.5)';g.fillRect(x,yy+6,s,(s+10)*(1-d))}})
            const c=sp(t-3.3-(n+1)*.18,.5,300);if(work>0&&c>.02)save(()=>{g.translate(x+s-8,yy+68);g.scale(c,c);g.fillStyle='#0B7A50';g.beginPath();g.arc(0,0,11,0,TAU);g.fill();icon('check',0,0,15,'#fff')})})
          else{if(done>0){rr(22,yy+2,(W-44)*done,hh,14);g.fillStyle='#2B3557';g.fill()}row(yy-1,f[0],f[1],done>=1?'done':f[2],{...PA,soft:'#262E4A'})}})})
      const f=ease((t-1.5)/.3)*(1-ease((t-6)/.2));text(work>0?`${Math.round(work*402)} of 402 MB, ${Math.max(1,Math.ceil((1-work)*3))} s left`:'310 MB here, 402 MB when extracted',W/2,ay+h-26,14,PA.quiet,400,'center',f)}
    // cobalt cover of the archive
    g.fillStyle=lerpC(PA.bg,'#3452E1',open*1.6);rr(12,ay+2,W-24,R-4,cl(20));g.fill()
    if(open>.05)for(let n=0;n<26;n++){g.fillStyle=PA.main;g.globalAlpha=cl(open*2-.6);rr(18+n*14.6,ay+R-4,8,7,2);g.fill()}
    g.globalAlpha=1})
  const o=cl(open*1.6);row(ay,'archive','Trip.rar','310 MB',{ink:lerpC(PA.ink,'#FFFFFF',o),quiet:lerpC(PA.quiet,'#E4EAFF',o),soft:lerpC(PA.soft,'#4C68E6',o),tint:lerpC(PA.tint,'#FFFFFF',o)})
  const by=ay+R+extra;row(by,'archive','Invoices.zip','4 MB',PA);row(by+R,'movie','Beach.mp4','1.2 GB',PA);row(by+2*R,'file','Plan.pdf','2 MB',PA);row(by+3*R,'folder','Music','38 items',PA);row(by+4*R,'file','Notes.txt','8 KB',PA);row(by+5*R,'image','Map.png','3 MB',PA)
  g.fillStyle=PA.bg;g.fillRect(0,0,W,120);top_('Download','Phone  ›  Download',PA.ink,PA.quiet)
  const q=g.createLinearGradient(0,H-130,0,H-90);q.addColorStop(0,'rgba(15,18,32,0)');q.addColorStop(1,PA.bg);g.fillStyle=q;g.fillRect(0,H-130,W,130)
  const busy=t>3.2&&t<6.05
  pill(20,W-40,H-88,t,[[0,'Compress','compress'],[1.15,'Extract all','archive'],[3.25,'Stop','stop'],[6.05,'Open Trip','folder'],[8.4,'Compress','compress']],PA.main,'#fff',{at:[3.1],fill:busy?work:null,dim:'#5F6E9E'})
  finger(t,1,W/2+40,y0+2*R+29);finger(t,3.1,W/2+80,H-58)
}

// B. A real zipper: pull it, and see what is inside
const PB={bg:'#15171B',ink:'#F2EFE8',quiet:'#A9A59B',main:'#E2B35A',soft:'#282B31',tint:'#E2B35A'}
function weave(){const o=document.createElement('canvas');o.width=o.height=12;const q=o.getContext('2d');q.fillStyle='#3A4250';q.fillRect(0,0,12,12);q.fillStyle='rgba(255,255,255,.07)';q.fillRect(0,0,6,3);q.fillRect(6,6,6,3);q.fillStyle='rgba(0,0,0,.2)';q.fillRect(0,4,6,2);q.fillRect(6,10,6,2);return g.createPattern(o,'repeat')}
let WV
function B(t){
  WV=WV||weave();bg(PB.bg)
  const X=20,Y0=122,PW=W-40,PH=540,cx=W/2,a=Y0+34,b=Y0+PH-64
  const drag=ease((t-1)/1.5),shut=ease((t-6.6)/1.1),z=cl(drag-shut),s=mix(a+8,b,z),work=pct(3.7,6.2,t)
  const half=(y)=>y<=a||y>=s?0:152*z*Math.pow(Math.sin(Math.PI*Math.pow((y-a)/(s-a),.8)),.62)
  save(()=>{rr(X,Y0,PW,PH,34);g.clip()
    // inside
    const q=g.createRadialGradient(cx,Y0+200,20,cx,Y0+200,240);q.addColorStop(0,'#3A2F1C');q.addColorStop(1,'#0C0D0F');g.fillStyle=q;g.fillRect(X,Y0,PW,PH)
    save(()=>{g.beginPath();for(let y=a;y<=s;y+=3)g.lineTo(cx-half(y),y);for(let y=s;y>=a;y-=3)g.lineTo(cx+half(y),y);g.clip()
      items(t,false)})
    // two cloth sides
    for(const d of[-1,1])save(()=>{g.beginPath();g.moveTo(cx+d*220,Y0);g.lineTo(cx,Y0);for(let y=a;y<=b+4;y+=3)g.lineTo(cx+d*half(y),y);g.lineTo(cx,Y0+PH);g.lineTo(cx+d*220,Y0+PH);g.closePath()
      save(()=>{shadow(12,.6,3);g.fillStyle='#3A4250';g.fill()});g.fillStyle=WV;g.fill()
      g.clip();const l=g.createLinearGradient(X,0,X+PW,0);l.addColorStop(0,'rgba(0,0,0,.35)');l.addColorStop(.3,'rgba(255,255,255,.05)');l.addColorStop(.7,'rgba(255,255,255,.05)');l.addColorStop(1,'rgba(0,0,0,.35)');g.fillStyle=l;g.fillRect(X,Y0,PW,PH)
      // tape and stitches
      g.lineWidth=30;g.strokeStyle='rgba(14,16,20,.55)';g.beginPath();for(let y=a-34;y<=b+64;y+=3)g.lineTo(cx+d*half(y),y);g.stroke()
      g.lineWidth=1.6;g.setLineDash([7,5]);g.strokeStyle='rgba(226,179,90,.75)';g.beginPath();for(let y=a-34;y<=b+64;y+=3)g.lineTo(cx+d*(half(y)+22),y);g.stroke()})
    // teeth
    for(let n=0,y=a;y<=b;y+=7,n++){const d=n%2?1:-1,h=half(y);const m=g.createLinearGradient(0,y-3,0,y+3);m.addColorStop(0,'#FBE3A8');m.addColorStop(.5,'#CF9C42');m.addColorStop(1,'#7D5A1E');g.fillStyle=m
      if(h<1.5){rr(cx-6+d*2,y-2.6,12,5.2,1.6);g.fill()}else for(const e of[-1,1]){rr(cx+e*h-(e>0?1:9),y-2.4,10,4.8,1.6);g.fill()}}
    // slider
    save(()=>{g.translate(cx,s);shadow(8,.55,4);const m=g.createLinearGradient(-18,0,18,0);m.addColorStop(0,'#9A6F27');m.addColorStop(.4,'#FFEBB8');m.addColorStop(1,'#A87A2D');g.fillStyle=m
      g.beginPath();g.moveTo(-19,-20);g.quadraticCurveTo(0,-29,19,-20);g.lineTo(12,18);g.quadraticCurveTo(0,24,-12,18);g.closePath();g.fill()
      g.rotate(Math.sin(t*5)*.07*(1-ease((t-2.6)/1))*(t>1?1:0));g.beginPath();g.roundRect(-10,0,20,52,9);g.roundRect(-4.5,32,9,13,4);g.fill('evenodd')})
    // label sewn on the cloth
    const la=1-ease((t-1.1)/.4)+ease((t-7.4)/.5);
    if(la>0)save(()=>{g.globalAlpha=cl(la);text('310 MB, 11 files',cx-36,Y0+250,15,PB.ink,500,'right');text('Pull to look inside',cx+36,Y0+250,15,PB.ink,500)})
  })
  // files that leave go over the cloth
  items(t,true)
  top_('Trip.rar','Phone  ›  Download  ›  Trip.rar',PB.ink,PB.quiet)
  const got=ease((t-3.9)/.4)*(1-ease((t-8.3)/.5)),bump=t>4&&t<6.4?1+.05*Math.sin((t-4)*TAU*1.6):1
  const fy=Y0+PH+14
  save(()=>{rr(20,fy,W-40,82,24);g.fillStyle='#22252B';g.fill()
    save(()=>{g.translate(62,fy+41);g.scale(bump,bump);icon('folder',0,0,44,PB.main)})
    const n=Math.round(work*402);text(t>3.6&&t<8.5?(work>=1?'Everything is in Trip':'Into Download / Trip'):'Goes to Download / Trip',98,fy+30,16,PB.ink,500)
    if(got>.02&&work<1&&work>0){rr(98,fy+50,W-140,8,4);g.fillStyle='#3A3E46';g.fill();rr(98,fy+50,(W-140)*work,8,4);g.fillStyle=PB.main;g.fill()}else text(t>3.6&&t<8.5?'402 MB, 11 files':'Tap to choose another place',98,fy+55,14,PB.quiet)})
  const busy=t>3.6&&t<6.25
  pill(20,W-40,H-88,t,[[0,'Extract all','archive'],[3.6,'Stop','stop'],[6.25,'Open Trip','folder'],[8.3,'Extract all','archive']],PB.main,'#1C1405',{at:[3.4],fill:busy?work:null,dim:'#8D7748'})
  finger(t,1,cx,a+44,cx,b+36,1.5);finger(t,3.4,W/2+90,H-58)
}
function items(t,out){const cx=W/2,cy=350,P=[[-52,-88,-.12,PART[0]],[50,-70,.1,PART[2]],[-44,18,.07,STAT[2]],[52,34,-.08,PART[1]],[0,-24,.02,STAT[0]]]
  P.forEach(([x,y,r,im],i)=>{const st=3.7+i*.45,k=ease((t-st)/.75),back=t>6.4
    if(back||(out?!(k>0&&k<1):k>0))return
    const px=mix(cx+x,62,k)+Math.sin(k*Math.PI)*70*(x>0?1:-.4),py=mix(cy+y,717,k*k),sc=mix(1,.22,k)
    save(()=>{g.translate(px,py+Math.sin(t*1.1+i)*2*(1-k));g.rotate(r*(1-k)+k*.5);g.scale(sc,sc);photo(im,-48,-60,96,120,10,4)})})}

// C. A folded parcel: it unfolds into a sheet, and each field is a file
const PC={bg:'#DDE7E4',ink:'#10241F',quiet:'#48605A',main:'#0A6B57',soft:'#C9DAD5',tint:'#0A6B57'}
function C(t){
  bg(PC.bg)
  const S=112,cx=W/2,cy=322
  const h1=sp(t-1.05,.82,90)-ease((t-7.75)/.5),v1=sp(t-1.45,.82,90)-ease((t-7.3)/.5)
  const F=[['im',PART[0],'Sea.jpg'],['im',STAT[1],'Night.jpg'],['file','','Tickets.pdf'],['movie','','Dive.mp4'],['im',PART[1],'Hotel.jpg'],['folder','','Day 2'],['im',PART[2],'Beach.jpg'],['file','','Route.txt'],['im',STAT[2],'Boat.jpg']]
  const pick={0:3,5:3.6},send=4.5,work=pct(4.65,6.2,t)
  const lift=(i)=>pick[i]?sp(t-pick[i],.55,220):0
  const panel=(i,shade,hide)=>{const[k,im,name]=F[i];g.fillStyle='#FBFDFC';g.fillRect(-S/2,-S/2,S,S)
    if(hide){g.fillStyle='#EDF3F1';g.fillRect(-S/2,-S/2,S,S);save(()=>{g.setLineDash([5,5]);g.strokeStyle='#8FA8A1';g.lineWidth=1.5;rr(-S/2+9,-S/2+9,S-18,S-18,10);g.stroke()});}
    else if(k==='im'){save(()=>{rr(-S/2+7,-S/2+7,S-14,S-32,7);g.clip();cover(im,-S/2+7,-S/2+7,S-14,S-32)})}
    else{rr(-S/2+7,-S/2+7,S-14,S-32,7);g.fillStyle=PC.soft;g.fill();icon(k,0,-10,38,PC.tint)}
    if(!hide)text(name,0,S/2-13,12,PC.ink,500,'center')
    g.fillStyle=`rgba(16,40,34,${shade})`;g.fillRect(-S/2,-S/2,S,S)}
  // ground shadow under the sheet
  const sw=mix(S,S*3,cl(h1)),sh=mix(S,S*3,cl(v1))
  save(()=>{shadow(22,.28,14);g.fillStyle='#fff';g.fillRect(cx-sw/2,cy-sh/2,sw,sh)})
  const cell=(c,r)=>{const i=r*3+c,hx=c-1,vy=r-1,ax=hx?cl(h1,0,1.04):1,ay=vy?cl(v1,0,1.04):1
    if(ax<.02||ay<.02)return
    // cos of the fold: flat = 1
    const fx=hx?Math.sin(ax*Math.PI/2):1,fy=vy?Math.sin(ay*Math.PI/2):1
    save(()=>{g.translate(cx+hx*S/2+hx*S/2*fx,cy+vy*S/2+vy*S/2*fy);g.scale(fx,fy);panel(i,cl((1-fx)*.45+(1-fy)*.4+(hx>0?.03:0)+(vy>0?.03:0)),pick[i]&&t>pick[i]&&t<7.2)})}
  cell(1,1);if(h1>0){cell(0,1);cell(2,1)}if(v1>0)for(const r of[0,2])for(const c of[1,0,2])cell(c,r)
  // fold lines
  save(()=>{g.strokeStyle='rgba(16,40,34,.16)';g.lineWidth=1;g.beginPath();if(h1>.1)for(const d of[-1,1]){g.moveTo(cx+d*S/2,cy-sh/2);g.lineTo(cx+d*S/2,cy+sh/2)}if(v1>.1)for(const d of[-1,1]){g.moveTo(cx-sw/2,cy+d*S/2);g.lineTo(cx+sw/2,cy+d*S/2)}g.stroke()})
  // the closed parcel: paper with a band and a label
  const cover_=1-cl(h1*4);if(cover_>0)save(()=>{g.globalAlpha=cover_;const z=1.42-.42*cl(h1*4);g.translate(cx,cy);g.scale(z*give(t,1),z*give(t,1));save(()=>{shadow(20,.3,10);rr(-S/2,-S/2,S,S,4);g.fillStyle='#FBFDFC';g.fill()})
    g.fillStyle='rgba(16,40,34,.07)';g.beginPath();g.moveTo(-S/2,-S/2);g.lineTo(0,4);g.lineTo(S/2,-S/2);g.fill();g.fillStyle='rgba(16,40,34,.04)';g.beginPath();g.moveTo(-S/2,S/2);g.lineTo(0,-4);g.lineTo(S/2,S/2);g.fill()
    g.fillStyle=PC.main;g.fillRect(-S/2,-17,S,34);text('Trip.rar',0,1,17,'#fff',700,'center')})
  const cap=(s,a)=>text(s,cx,520,15,PC.quiet,400,'center',a)
  const c0=1-ease((t-1)/.2)+ease((t-8.3)/.4),c1=ease((t-1.9)/.3)*(1-ease((t-2.9)/.2)),c2=ease((t-3.1)/.2)*(1-ease((t-7.2)/.2))
  cap('Tap to unfold. 310 MB, 9 things',cl(c0));cap('Tap what you need',c1);cap(t<3.6?'1 chosen, 6 MB':t<6.2?'2 chosen, 88 MB':'The archive itself did not change',c2)
  // where it goes
  const fy=552;rr(20,fy,W-40,76,22);g.fillStyle='#fff';g.fill();const bump=1+.12*(sp(t-5.45,.4,300)-sp(t-5.6,.6,300))+.12*(sp(t-6.05,.4,300)-sp(t-6.2,.6,300))
  save(()=>{g.translate(62,fy+38);g.scale(bump,bump);icon('folder',0,0,42,PC.main)})
  const fin=t>6.2&&t<8.4;text(fin?'Both are in Trip':t>send&&t<6.2?'Into Download / Trip':'Goes to Download / Trip',98,fy+28,16,PC.ink,500)
  if(t>send&&t<6.2){rr(98,fy+47,W-140,8,4);g.fillStyle=PC.soft;g.fill();rr(98,fy+47,Math.max(8,(W-140)*work),8,4);g.fillStyle=PC.main;g.fill()}else text(fin?'88 MB':'Tap to choose another place',98,fy+52,14,PC.quiet)
  row(640,'archive','Invoices.zip','4 MB',{...PC,soft:'#C9DAD5'});row(698,'movie','Beach.mp4','1.2 GB',{...PC,soft:'#C9DAD5'})
  // the chosen fields lift off and fly
  for(const i of[0,5]){const l=lift(i);if(l<=0||t>7.2)continue;const st=send+.15+(i?.6:0),k=ease((t-st)/.85);if(k>=1)continue
    const x0=cx+(i%3-1)*S,y0=cy+(Math.floor(i/3)-1)*S;save(()=>{g.translate(mix(x0,62,k)+Math.sin(k*Math.PI)*46,mix(y0-8*l+Math.sin(t*2+i)*2,fy+38,k*k));g.rotate((i?.05:-.05)*l*(1-k)+k*.4);const z=mix(1+.05*l,.2,k);g.scale(z,z)
      save(()=>{shadow(14,.32,8);g.fillStyle='#fff';g.fillRect(-S/2,-S/2,S,S)});panel(i,0,false);save(()=>{g.translate(S/2-12,-S/2+12);g.scale(cl(l),cl(l));g.fillStyle=PC.main;g.beginPath();g.arc(0,0,14,0,TAU);g.fill();icon('check',0,0,19,'#fff')})})}
  top_('Download','Phone  ›  Download',PC.ink,PC.quiet)
  const busy=t>send&&t<6.25
  pill(20,W-40,H-88,t,[[0,'Compress','compress'],[1.2,'Extract all','archive'],[3.05,'Extract 1','archive'],[3.65,'Extract 2','archive'],[4.5,'Stop','stop'],[6.25,'Open Trip','folder'],[8.4,'Compress','compress']],PC.main,'#fff',{at:[4.35],fill:busy?work:null,dim:'#5C857B'})
  finger(t,1,cx+30,cy+40);finger(t,2.95,cx-S,cy-S+10);finger(t,3.55,cx+S,cy+10);finger(t,4.35,W/2+90,H-58)
}
const FILMS={A:{name:'The list opens',draw:A,clock:'#E8EBF7'}}