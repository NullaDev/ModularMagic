import fs from 'node:fs';
const entries={
 'json.title':['法术 JSON','Spell JSON'],
 'json.help':['导入会替换当前装配。需要同类核心，并从背包补足节点宝石；多余节点退回背包。','Import replaces this assembly. Use a matching core; missing node gems are taken from inventory and excess gems are returned.'],
 'json.paste':['粘贴 JSON','Paste JSON'],
 'json.export':['导出到剪贴板','Copy JSON'],
 'json.import':['导入并替换','Import & replace'],
 'json.too_large':['JSON 超出长度上限。','JSON exceeds the size limit.'],
 'json.invalid':['无法读取法术 JSON，请检查格式、节点和参数。','Cannot read spell JSON. Check its format, nodes and parameters.'],
 'json.copied':['法术 JSON 已复制到剪贴板。','Spell JSON copied to clipboard.'],
 'json.imported':['法术装配已导入。','Spell assembly imported.'],
 'json.result':['导入结果：%s','Import result: %s'],
 'json.root_mismatch':['请先放入与导入法术同类型的核心。','Insert a core matching the imported spell root.'],
 'json.missing_nodes':['背包中的节点宝石不足，原装配已保留。','Missing node gems in inventory. Original assembly retained.'],
 'json.inventory_full':['背包无法容纳退回的节点，原装配已保留。','No room for returned node gems. Original assembly retained.'],
 'json.empty_cursor':['请先放下鼠标上拿着的物品。','Empty the cursor before importing.']
};
for(const [index,lang]of ['zh_cn','en_us'].entries()){
 const file=`src/main/resources/assets/modularmagic/lang/${lang}.json`,j=JSON.parse(fs.readFileSync(file,'utf8'));
 for(const [key,value]of Object.entries(entries))j['gui.modularmagic.'+key]=value[index];
 fs.writeFileSync(file,JSON.stringify(j,null,2)+'\n');
 const book=`src/main/resources/assets/modularmagic/patchouli_books/assembly_guide/${lang}/entries/editor.json`;
 const b=JSON.parse(fs.readFileSync(book,'utf8'));
 if(!b.pages.some(p=>p.title===(index===0?'装配抄本':'Assembly Copies')))b.pages.push({type:'patchouli:text',title:index===0?'装配抄本':'Assembly Copies',text:index===0?
 '编写界面上方的 JSON 页可以留下一份装配抄本。将它导出到剪贴板，便可留存或交给同伴；也可以粘贴抄本，导入同类型的核心。$(br2)抄本记得纹样，却不是宝石本身。导入时，背包仍须备齐缺少的节点，多余的则会退回；背包放不下或宝石不足时，原来的装配会保留。尚未成型的装配同样可以抄录。':
 'The JSON page above the writing canvas can copy an assembly to the clipboard for safekeeping or sharing. Paste a copy to import it into a matching core.$(br2)A copy preserves the pattern, not the gems. Missing nodes must be supplied from inventory; excess nodes are returned. If gems or inventory space are missing, the original assembly remains. Unfinished drafts can be copied as well.'});
 fs.writeFileSync(book,JSON.stringify(b,null,2)+'\n');
}
const script='scripts/generate-cost-chapter.ps1';fs.writeFileSync(script,fs.readFileSync(script,'utf8').replaceAll('50%','90%'));
function updateBook(dir){for(const e of fs.readdirSync(dir,{withFileTypes:true})){const p=dir+'/'+e.name;if(e.isDirectory())updateBook(p);else if(e.name.endsWith('.json')){const text=fs.readFileSync(p,'utf8');if(/50%/.test(text)&&/返还|refund|reserves/.test(text))fs.writeFileSync(p,text.replaceAll('50%','90%'));}}}
updateBook('src/main/resources/assets/modularmagic/patchouli_books');
for(const file of ['scripts/generate-cost-chapter.ps1','src/main/resources/assets/modularmagic/patchouli_books/assembly_guide/zh_cn/entries/resource_costs.json','src/main/resources/assets/modularmagic/patchouli_books/assembly_guide/en_us/entries/resource_costs.json']){
 let text=fs.readFileSync(file,'utf8');
 text=text.replaceAll('完全打空时另计未用预留的损耗。','完全打空时，未用预留默认返还 90%，其余作为损耗；已支付的费用不退。');
 text=text.replaceAll('a complete miss also loses part of the unused reserve.','a complete miss returns 90% of unused reserves by default; spent fees are not refunded.');
 fs.writeFileSync(file,text);
}
const readme='README.md';let r=fs.readFileSync(readme,'utf8').replaceAll('0.1.0-dev2','0.1.0-alpha.1').replace('Java 21 · dev2','Java 21 · alpha.1');
if(!r.includes('## 法术 JSON 导入与导出'))r=r.replace('## 从源码构建','## 法术 JSON 导入与导出\n\n在法术编写台放入核心，点击画布上方的 **JSON**。可以编辑或粘贴装配 JSON，导出到剪贴板，或导入并替换当前装配。导出包含尚未提交的参数编辑，也支持未成型草稿。\n\n生存模式需要同类型核心，新增节点从背包和副手扣除，移除的节点退回；材料不足、空间不足、结构无效或装配版本已变化时，操作不会改动原核心或材料。创造模式导入无需额外节点材料。这里只交换 ModularMagic 装配文档，不直接执行粘贴的引擎 JSON。\n\n完全落空时，未使用预留以太的默认返还比例为 **90%**。已有世界仍采用其保存的服务器配置；可在 `refunds.unusedManaRefundRatio` 中调整为 `0.9`。\n\n## 从源码构建');fs.writeFileSync(readme,r);
