import {redstonePages,refineHandbook} from './handbook-prose.mjs';
import fs from 'node:fs';
import path from 'node:path';
const assets='src/main/resources/assets/modularmagic',data='src/main/resources/data/modularmagic';
const read=file=>JSON.parse(fs.readFileSync(file,'utf8'));
const write=(file,value)=>{fs.mkdirSync(path.dirname(file),{recursive:true});fs.writeFileSync(file,JSON.stringify(value,null,2)+'\n');};
// Apply after the other asset generators. Re-running never duplicates guide pages.
for(const [id,pattern] of Object.entries({world_anchor:['OGO','EBE','RPR'],personal_aether_anchor:['RCR','GEG','NPN']})){
 const file=`${data}/recipe/${id}.json`,recipe=read(file);recipe.pattern=pattern;recipe.key.R={item:'minecraft:redstone'};write(file,recipe);
}
for(const id of ['monster_ward_lamp','creature_ward_lamp']){
 const file=`${data}/recipe/${id}.json`,recipe=read(file);recipe.pattern[2]='RPR';recipe.key.P={item:'modularmagic:rune_plate_k24'};recipe.key.R={item:'minecraft:redstone'};write(file,recipe);
}
const text={
 'energy.modularmagic.work_paused':['设备已暂停，无法加工以太。','Device paused; aether processing is stopped.'],
 'jade.modularmagic.state.redstone_paused':['红石停机（含上游共鸣控制）','Redstone shutdown (including upstream resonance control)']
};
for(const [index,locale] of ['zh_cn','en_us'].entries()){
 const en=index===1,file=`${assets}/lang/${locale}.json`,lang=read(file);for(const [key,pair] of Object.entries(text))lang[key]=pair[index];write(file,lang);
 const entries=`${assets}/patchouli_books/assembly_guide/${locale}/entries/energy`;
 write(`${entries}/redstone_control.json`,{name:en?'Redstone Control':'红石控制',icon:'minecraft:redstone',category:'modularmagic:energy',sortnum:18,pages:redstonePages(en)});
 const linked=['aether_emitter','expanded_aether_emitter','ultimate_aether_emitter','creative_aether_emitter','aether_resonator','world_anchor','personal_aether_anchor','monster_ward_lamp','creature_ward_lamp'];
 for(const id of linked){
  const target=`${entries}/${id}.json`;if(!fs.existsSync(target))continue;const chapter=read(target);
  let related=chapter.pages.find(page=>page.type==='patchouli:relations'&&page.entries?.includes('modularmagic:energy/redstone_control'));
  if(!related){related={type:'patchouli:relations',entries:['modularmagic:energy/redstone_control']};chapter.pages.push(related);}
  related.text=en?'Follow the rhythm of redstone to let the device work or rest.':'循着红石的节律，也能安排器物的作息。';write(target,chapter);
 }
}
refineHandbook(assets);
console.log('Updated redstone recipes, bilingual controls and linked daylight guide.');
