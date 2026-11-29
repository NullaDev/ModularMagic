import {wardPages,receiverPages,refineHandbook} from './handbook-prose.mjs';
import fs from 'node:fs';
import path from 'node:path';
import {Pixels,png} from './generate-prototype-textures.mjs';

// Original pixel geometry and models. No vanilla texture is copied or referenced.
const assets='src/main/resources/assets/modularmagic', data='src/main/resources/data';
const write=(file,value)=>{fs.mkdirSync(path.dirname(file),{recursive:true});fs.writeFileSync(file,JSON.stringify(value,null,2)+'\n');};
const texture=(name,p)=>{fs.writeFileSync(`${assets}/textures/${name}.png`,png(p));return p;};
const metal=new Pixels(),trim=new Pixels();
for(let y=0;y<16;y++)for(let x=0;x<16;x++){
 metal.set(x,y,x===0||y===0?'#747085':x===15||y===15?'#171725':(x+2*y)%13===0?'#49465f':'#302e43');
 trim.set(x,y,x===0||y===0?'#f2d49c':x===15||y===15?'#57423c':y%5===0?'#99745a':'#be9671');
}
metal.line(2,3,13,3,'#575269').line(2,12,13,12,'#191a2b');
trim.rect(2,2,2,2,'#ffe4ad').rect(12,12,2,2,'#77524b');
texture('block/ward_metal',metal);texture('block/ward_trim',trim);
const previewTextures=[metal,trim];
const face=(texture)=>Object.fromEntries(['down','up','north','south','west','east'].map(side=>[side,{texture:'#'+texture,uv:[0,0,16,16]}]));
const box=(from,to,texture,rotation)=>({from,to,faces:face(texture),...(rotation?{rotation}:{} )});
const ids=['monster_ward_lamp','creature_ward_lamp'];
for(const [index,id] of ids.entries()){
 for(const lit of [false,true]){
  const p=new Pixels();const dark=index?'#1b3542':'#3c2b3e',mid=index?'#49c5bb':'#f3b35c',light=index?'#c9fff3':'#fff2bc';
  for(let y=0;y<16;y++)for(let x=0;x<16;x++)p.set(x,y,lit?(Math.abs(x-7.5)+Math.abs(y-7.5)<7?light:mid):((x+y)%5===0?'#55475f':dark));
  const ink=lit?(index?'#248c9b':'#b56443'):'#746080';
  p.line(7,1,2,7,ink).line(2,7,8,14,ink).line(8,14,13,7,ink).line(13,7,7,1,ink);
  if(index)p.line(5,10,10,5,ink).line(6,7,5,5,ink).line(8,8,11,8,ink);
  else p.rect(7,4,2,7,ink).rect(5,8,6,2,ink).rect(7,11,2,2,ink);
  texture(`block/${id}_${lit?'on':'off'}`,p);previewTextures.push(p);
  const model={parent:'minecraft:block/block',textures:{metal:'modularmagic:block/ward_metal',trim:'modularmagic:block/ward_trim',core:`modularmagic:block/${id}_${lit?'on':'off'}`,particle:'modularmagic:block/ward_metal'},elements:[
   box([3,0,3],[13,2,13],'metal'),box([4,1,4],[12,2.5,12],'trim'),box([5,2.5,5],[11,3.5,11],'metal'),
   box([5,3.5,5],[11,11.5,11],'core'),
   ...[[3,3],[11,3],[3,11],[11,11]].map(([x,z])=>box([x,2,z],[x+2,12,z+2],'metal')),
   box([2,11.5,2],[14,12.5,14],'trim'),box([1,12.5,1],[15,14,15],'metal'),
   box([3,14,3],[13,15,13],'trim'),box([5,15,5],[11,16,11],'metal')
  ]};
  write(`${assets}/models/block/${id}${lit?'_on':''}.json`,model);
 }
 write(`${assets}/blockstates/${id}.json`,{variants:Object.fromEntries([false,true].map(lit=>[`lit=${lit}`,{model:`modularmagic:block/${id}${lit?'_on':''}`}]))});
 write(`${assets}/models/item/${id}.json`,{parent:`modularmagic:block/${id}`});
 write(`${data}/modularmagic/loot_table/blocks/${id}.json`,{type:'minecraft:block',pools:[{rolls:1,entries:[{type:'minecraft:item',name:`modularmagic:${id}`}],conditions:[{condition:'minecraft:survives_explosion'}]}]});
}
const receiver=new Pixels();
receiver.rect(6,0,4,2,'#8c8ca5').rect(5,2,6,1,'#ddd4ed');
for(let y=3;y<14;y++)for(let x=2;x<14;x++){
 const d=Math.abs(x-7.5)+Math.abs(y-8);
 if(d<=7)receiver.set(x,y,d>5?'#44425e':x<7?'#d8b8ff':x<10?'#9562d1':'#5c3e95');
}
receiver.rect(4,6,2,5,'#e3c59e').rect(10,5,2,5,'#e3c59e').rect(6,12,4,2,'#807192').rect(7,6,2,5,'#b7fff2').rect(6,7,4,2,'#b7fff2');receiver.set(6,4,'#fff1ff');receiver.set(12,2,'#9edfdc');
texture('item/amethyst_aether_receiver',receiver);previewTextures.push(receiver);
write(`${assets}/models/item/amethyst_aether_receiver.json`,{parent:'minecraft:item/generated',textures:{layer0:'modularmagic:item/amethyst_aether_receiver'}});
const recipe=(id,pattern,key)=>write(`${data}/modularmagic/recipe/${id}.json`,{type:'minecraft:crafting_shaped',category:'misc',pattern,key:Object.fromEntries(Object.entries(key).map(([k,item])=>[k,{item}])),result:{id:'modularmagic:'+id,count:1}});
recipe('monster_ward_lamp',[' A ','IGI','RPR'],{A:'minecraft:amethyst_shard',I:'minecraft:iron_ingot',G:'modularmagic:aether_gem',P:'modularmagic:rune_plate_k24',R:'minecraft:redstone'});
recipe('creature_ward_lamp',[' A ','CGC','RPR'],{A:'minecraft:amethyst_shard',C:'minecraft:copper_ingot',G:'modularmagic:aether_gem',P:'modularmagic:rune_plate_k24',R:'minecraft:redstone'});
recipe('amethyst_aether_receiver',[' A ','C C',' G '],{A:'minecraft:amethyst_shard',C:'minecraft:copper_ingot',G:'modularmagic:aether_gem'});
for(const tag of ['mineable/pickaxe','needs_stone_tool']){
 const file=`${data}/minecraft/tags/block/${tag}.json`;const value=JSON.parse(fs.readFileSync(file,'utf8'));value.values=[...new Set([...value.values,...ids.map(id=>'modularmagic:'+id)])];write(file,value);
}
const translations={
 'block.modularmagic.monster_ward_lamp':['镇邪晶灯','Monster Ward Lamp'],
 'block.modularmagic.creature_ward_lamp':['静生晶灯','Creature Ward Lamp'],
 'item.modularmagic.amethyst_aether_receiver':['紫晶以太接收器','Amethyst Aether Receiver'],
 'jade.modularmagic.state.ward_protecting':['晶灯已亮，正在抑制自然生成','Lamp lit; suppressing natural spawns'],
 'jade.modularmagic.ward_upkeep':['维持消耗：%s 以太/秒','Upkeep: %s aether/s']
};
for(const [index,locale] of ['zh_cn','en_us'].entries()){
 const file=`${assets}/lang/${locale}.json`,lang=JSON.parse(fs.readFileSync(file,'utf8'));
 for(const [key,values] of Object.entries(translations))lang[key]=values[index];write(file,lang);
 const en=index===1,entries=`${assets}/patchouli_books/assembly_guide/${locale}/entries/energy`;
 for(const [i,id] of ids.entries())write(`${entries}/${id}.json`,{name:lang['block.modularmagic.'+id],icon:'modularmagic:'+id,category:'modularmagic:energy',pages:wardPages(i,en)});
 write(`${entries}/amethyst_aether_receiver.json`,{name:lang['item.modularmagic.amethyst_aether_receiver'],icon:'modularmagic:amethyst_aether_receiver',category:'modularmagic:energy',pages:receiverPages(en)});
}
refineHandbook(assets);
const preview=new Pixels(previewTextures.length*80,80);preview.rect(0,0,preview.w,preview.h,'#141324');
previewTextures.forEach((p,i)=>{for(let y=0;y<16;y++)for(let x=0;x<16;x++){const c=p.data.subarray((y*16+x)*4,(y*16+x)*4+4);if(c[3])preview.rect(i*80+8+x*4,8+y*4,4,4,c);}});
fs.mkdirSync('build',{recursive:true});fs.writeFileSync('build/ward-textures-preview.png',png(preview));
console.log('Generated two custom lantern models, 16px textures, receiver, recipes and bilingual guide.');
