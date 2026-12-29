(() => {
  "use strict";
  const W=1600,H=900;
  const palettes={
    hero:{sky:["#647d83","#edc18c","#8d9a7a"],sun:"#ffe0a5",haze:"#c5c8a5",far:"#80968b",mid:"#557b70",near:"#365d4d",grass:["#66844b","#799258","#8fa467","#607e4c"],side:"#6b6748",shade:"#475a3c",water:["#477b78","#568b86","#729d90"],roof:"#755543",wood:"#d0ad76",pine:["#466c47","#2d543e","#244b39"]},
    mountains:{sky:["#758e93","#cfdbc3","#8cae92"],sun:"#f2e4b7",haze:"#b4d0c3",far:"#93b2aa",mid:"#6f9589",near:"#4b7565",grass:["#6c955b","#82a76d","#90ad7c","#648753"],side:"#71745c",shade:"#4f6750",water:["#488f8a","#6aa7a1","#8bb9ae"],roof:"#805e44",wood:"#d7bc91",pine:["#487e56","#335e42","#274f3b"]},
    village:{sky:["#839898","#edc998","#8ea36e"],sun:"#ffe4a1",haze:"#cbcea7",far:"#98aba1",mid:"#78977c",near:"#547b4d",grass:["#74984d","#8aab59","#9eb769","#71894e"],side:"#927e4e",shade:"#617746",water:["#588a78","#689e8a","#9ebaa0"],roof:"#936247",wood:"#e2bd7b",pine:["#5a8250","#3e663d","#2c5736"]},
    ruins:{sky:["#48585e","#9d9c80","#697d68"],sun:"#ceb58b",haze:"#a4ab91",far:"#788f87",mid:"#55786e",near:"#3b5a4b",grass:["#526d47","#688052","#73895b","#52694a"],side:"#69684e",shade:"#414f40",water:["#38645f","#477973","#729380"],roof:"#745742",wood:"#bba77a",pine:["#405f43","#2e4935","#253d2e"]}
  };
  function render(canvas,mode){
    const ctx=canvas.getContext("2d");
    if(!ctx)return;
    const p=palettes[mode]||palettes.hero;
    ctx.save();ctx.scale(canvas.width/W,canvas.height/H);
    let seed=mode==="hero"?19073:mode==="mountains"?451:mode==="village"?957:7821;
    function random(){seed=(Math.imul(seed,1664525)+1013904223)>>>0;return seed/4294967296;}
    function hash(x,z,s=0){let n=Math.imul(x+1753,374761393)+Math.imul(z+5731,668265263)+Math.imul(s+71,1274126177);n=Math.imul(n^(n>>>13),1274126177);return ((n^(n>>>16))>>>0)/4294967296;}
    const mix=(a,b,t)=>a+(b-a)*t;
    const smooth=t=>t*t*(3-2*t);
    function noise(x,z,scale){
      let a=x/scale,b=z/scale,ix=Math.floor(a),iz=Math.floor(b),u=smooth(a-ix),v=smooth(b-iz);
      return mix(mix(hash(ix,iz,3),hash(ix+1,iz,3),u),mix(hash(ix,iz+1,3),hash(ix+1,iz+1,3),u),v);
    }
    function rect(x,y,w,h,c){ctx.fillStyle=c;ctx.fillRect(Math.round(x),Math.round(y),Math.ceil(w),Math.ceil(h));}
    function poly(points,c){ctx.fillStyle=c;ctx.beginPath();for(let i=0;i<points.length;i++){const [x,y]=points[i];if(i)ctx.lineTo(x,y);else ctx.moveTo(x,y);}ctx.closePath();ctx.fill();}
    function hex(s){const i=parseInt(s.slice(1),16);return [i>>16,(i>>8)&255,i&255];}
    function colorMix(a,b,t){const c=hex(a),d=hex(b);return "#"+c.map((v,i)=>Math.round(mix(v,d[i],t)).toString(16).padStart(2,"0")).join("");}
    const sky=ctx.createLinearGradient(0,0,0,H*.8);sky.addColorStop(0,p.sky[0]);sky.addColorStop(.48,p.sky[1]);sky.addColorStop(1,p.sky[2]);ctx.fillStyle=sky;ctx.fillRect(0,0,W,H);
    const glow=ctx.createRadialGradient(1160,160,20,1160,160,510);glow.addColorStop(0,"#ffe8ac9f");glow.addColorStop(.32,"#ffe7a442");glow.addColorStop(1,"#ffdaa000");ctx.fillStyle=glow;ctx.fillRect(0,0,W,H);
    rect(1101,99,110,110,p.sun);
    for(let i=0;i<25;i++){const x=random()*W,y=40+random()*220,ww=40+random()*170;rect(x,y,ww,6+Math.floor(random()*8),"#f4e8cf38");rect(x+21,y+9,ww*.7,5,"#f3e3c023");}
    function ridge(points,step,fill,snow,threshold,jitter){
      let seg=0,prev=H;for(let x=-step;x<W+step;x+=step){
        while(seg<points.length-2&&x>points[seg+1][0])seg++;
        const a=points[seg],b=points[seg+1],t=Math.max(0,Math.min(1,(x-a[0])/(b[0]-a[0])));
        const y=Math.round((mix(a[1],b[1],t)+(random()-.5)*jitter)/step)*step;
        rect(x,y,step+1,H-y,fill);
        if(y<prev)rect(x,y,Math.ceil(step*.35),Math.min(prev-y+step,160),colorMix(fill,"#d5dfcb",.21));
        else if(y>prev)rect(x,y,Math.ceil(step*.35),Math.min(y-prev+step*3,110),colorMix(fill,"#233c36",.16));
        if(snow&&y<threshold){const h=Math.round(Math.max(6,(threshold-y)*(.43+random()*.5))/step)*step;rect(x,y,step,h,colorMix(snow,fill,.13+random()*.15));}
        prev=y;
      }
    }
    ridge([[-30,365],[130,275],[230,300],[370,145],[460,224],[555,305],[690,195],[785,101],[920,272],[1015,294],[1133,209],[1230,253],[1360,152],[1480,272],[1630,240]],18,p.far,"#d2ded2",235,20);
    ridge([[-20,400],[105,283],[220,282],[350,330],[450,238],[580,344],[745,286],[864,206],[965,345],[1100,318],[1280,249],[1390,335],[1490,310],[1620,277]],22,p.mid,"#cbd9ce",255,23);
    ridge([[-20,460],[155,366],[255,312],[395,388],[520,410],[665,361],[785,401],[875,370],[1000,405],[1120,379],[1320,332],[1450,386],[1610,349]],25,p.near,null,0,28);
    // A continuous, original terrain mesh. Every tile is an extruded block,
    // including banks, fields, trees and the village structures.
    const cx=mode==="village"?690:mode==="ruins"?760:850;
    const sx=32,sz=-17,yx=4,yz=13,unit=15,baseY=366;
    function project(x,z,h){return [cx+x*sx+z*sz,baseY+x*yx+z*yz-h*unit];}
    function block(x,z,y,w,d,h,top,front,right){
      const A=project(x,z,y+h),B=project(x+w,z,y+h),C=project(x+w,z+d,y+h),D=project(x,z+d,y+h);
      const Cb=project(x+w,z+d,y),Db=project(x,z+d,y),Bb=project(x+w,z,y);
      poly([B,C,Cb,Bb],right);poly([D,C,Cb,Db],front);poly([A,B,C,D],top);
    }
    function river(z){return 12+Math.sin((z+4)/9)*6.1+Math.cos(z/15)*2-z*.025;}
    function width(z){return 2.3+1.4*Math.sin(z/14+.4)+z*.017;}
    const villageArea=(x,z)=>x>=17&&x<=27&&z>=17&&z<=34;
    const ruinsArea=(x,z)=>x>=18&&x<=27&&z>=19&&z<=30;
    function terrain(x,z){
      const dist=Math.abs(x-river(z));
      if(dist<width(z))return 0;
      let h=1+Math.floor(noise(x,z,8)*3.3+noise(x,z,19)*2.2+noise(x,z,3)*1.5);
      h+=Math.floor(Math.max(0,dist-10)/9);
      if(dist<width(z)+2)h=Math.min(h,1+Math.floor((dist-width(z))*.7));
      if(mode!=="mountains"&&villageArea(x,z))h=4;
      if(mode==="ruins"&&ruinsArea(x,z))h=4;
      if(mode==="mountains")h+=Math.floor(Math.max(0,dist-9)/6);
      return h;
    }
    function pathTile(x,z){
      if(!villageArea(x,z))return false;
      return x===21||x===22||z===26;
    }
    const houses=[[18,19,2.5,2.5],[24,18,2.6,2.4],[24,27,2.5,2.6],[17,28,2.4,2.4],[24,32,2.1,1.7]];
    function reserved(x,z){return houses.some(a=>x>=a[0]-1&&x<a[0]+a[2]+1&&z>=a[1]-1&&z<a[1]+a[3]+1);}
    function house(x,z,h,w,d){
      block(x,z,h,w,d,3.2,p.wood,colorMix(p.wood,"#483425",.28),colorMix(p.wood,"#47392c",.45));
      // Characterful timber edges and warm windows on front elevation.
      for(let a=0;a<3;a++){
        const xx=x+.35+a*(w-.7)/2;
        const A=project(xx,z+d,h),B=project(xx+.13,z+d,h),C=project(xx+.13,z+d,h+3.2),D=project(xx,z+d,h+3.2);
        poly([A,B,C,D],"#53432f");
      }
      for(let a=0;a<2;a++){
        let xx=x+.4+a*(w-1.2);
        const A=project(xx,z+d+.015,h+1.3),B=project(xx+.48,z+d+.015,h+1.3),C=project(xx+.48,z+d+.015,h+2.0),D=project(xx,z+d+.015,h+2.0);
        poly([A,B,C,D],"#ffe4a0");
      }
      const dx=x+w*.48;
      poly([project(dx,z+d+.025,h),project(dx+.48,z+d+.025,h),project(dx+.48,z+d+.025,h+1.6),project(dx,z+d+.025,h+1.6)],"#48382b");
      for(let k=0;k<3;k++){
        const inset=k*w*.145;
        block(x-.25+inset,z-.23,h+3.2+k*.48,w+.5-2*inset,d+.46,.48,colorMix(p.roof,"#e1ba83",.22),p.roof,colorMix(p.roof,"#372b22",.32));
      }
      block(x+w*.62,z+.45,h+4.3,.40,.45,1.05,"#a2a194","#6f726a","#555d56");
    }
    function pine(x,z,h,size){
      block(x+.42,z+.42,h,.18,.18,size*.35,"#9c8059","#69543a","#594630");
      for(let k=0;k<4;k++){
        const r=(.72-k*.15)*size*.56,yy=h+size*.15+k*size*.19;
        block(x+.5-r,z+.5-r,yy,r*2,r*2,size*.19,p.pine[0],p.pine[1],p.pine[2]);
      }
    }
    function ruin(x,z,h){
      const colors=["#9aa390","#747d6d","#57645a"];
      block(x,z,h,4.4,4.5,.45,...colors);
      block(x+.2,z+.1,h+.45,1.05,1.15,4.6,...colors);
      block(x+3.2,z+.1,h+.45,1.05,1.15,4.6,...colors);
      block(x+.15,z+3.2,h+.45,1.15,1.1,5.2,...colors);
      block(x+3.25,z+3.2,h+.45,1.15,1.1,5.2,...colors);
      block(x+.2,z+3.2,h+4.0,4.2,1.1,1.25,...colors);
      for(let i=0;i<4;i++)block(x+.2+i*1.05,z+.1,h+4.85,.7,1.15,.7,...colors);
      for(let i=0;i<4;i++)block(x+.15+i*1.05,z+3.23,h+5.5,.65,1.15,.6,...colors);
      for(let i=0;i<7;i++)block(x+.3+random()*4,z+1+random()*2,h+.45,.4,.55,.35,...colors);
    }
    // Render depth-sorted terrain, distant shadows and individual vegetation.
    const cells=[];
    for(let z=-5;z<65;z++)for(let x=-48;x<68;x++){
      const center=project(x,z,4);if(center[0]>-190&&center[0]<W+190&&center[1]<H+350&&center[1]>-100)cells.push({x,z,depth:x*.32+z});
    }
    cells.sort((a,b)=>a.depth-b.depth);
    for(const {x,z} of cells){
      const h=terrain(x,z),nextX=terrain(x+1,z),nextZ=terrain(x,z+1);
      let top=h===0?p.water[Math.floor(hash(x,z,8)*p.water.length)]:p.grass[Math.floor(hash(x,z,4)*p.grass.length)];
      if(h>0&&Math.abs(x-river(z))<width(z)+1.8)top=colorMix(top,"#c6b68a",.47);
      if(mode!=="mountains"&&mode!=="ruins"&&pathTile(x,z))top="#bbac83";
      if(mode==="village"&&x>=18&&x<=20&&z>=23&&z<=25)top=z%2?"#baa653":"#815f39";
      const haze=Math.max(0,1-(z+5)/32)*.20;
      const tint=(c)=>colorMix(c,p.haze,haze);
      poly([project(x,z+1,h),project(x+1,z+1,h),project(x+1,z+1,Math.min(h,nextZ)),project(x,z+1,Math.min(h,nextZ))],tint(p.side));
      poly([project(x+1,z,h),project(x+1,z+1,h),project(x+1,z+1,Math.min(h,nextX)),project(x+1,z,Math.min(h,nextX))],tint(p.shade));
      poly([project(x,z,h),project(x+1.015,z,h),project(x+1.015,z+1.015,h),project(x,z+1.015,h)],tint(top));
      if(h===0&&hash(x,z,6)>.76){const a=project(x+.21,z+.45,.005),b=project(x+.78,z+.45,.005),c=project(x+.78,z+.52,.005),d=project(x+.21,z+.52,.005);poly([a,b,c,d],"#b6cbb64f");}
      const houseLoc=houses.find(a=>a[0]===x&&a[1]===z);
      if((mode==="hero"||mode==="village")&&houseLoc){house(x,z,h,houseLoc[2],houseLoc[3]);continue;}
      if(mode==="ruins"&&x===21&&z===22){ruin(x,z,h);continue;}
      if(h>=2&&!(mode==="ruins"&&ruinsArea(x,z))&&!(mode!=="mountains"&&(villageArea(x,z)||reserved(x,z)))&&hash(x,z,9)>.835){
        const size=1.7+hash(x,z,44)*2.2;pine(x,z,h,size);
      }else if(h>1&&hash(x,z,11)>.89&&!pathTile(x,z)){
        const a=project(x+.3,z+.52,h+.02);rect(a[0],a[1],3+hash(x,z,14)*5,2,"#c1cd984d");
      }
    }
    // A subtle color wash creates atmospheric depth and softens the illustration.
    const mist=ctx.createLinearGradient(0,220,0,630);mist.addColorStop(0,"#e1d4b800");mist.addColorStop(.32,"#e1d4b81b");mist.addColorStop(1,"#e1d4b800");ctx.fillStyle=mist;ctx.fillRect(0,220,W,410);
    const v=ctx.createRadialGradient(W*.62,H*.45,190,W*.55,H*.44,970);v.addColorStop(0,"#162b1800");v.addColorStop(.72,"#162b1821");v.addColorStop(1,"#102317aa");ctx.fillStyle=v;ctx.fillRect(0,0,W,H);
    ctx.restore();
  }
  const hero=document.getElementById("world-scene");if(hero)render(hero,"hero");
  document.querySelectorAll("canvas[data-scene]").forEach(c=>render(c,c.dataset.scene));
})();
