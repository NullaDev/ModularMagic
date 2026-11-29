import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import assert from 'node:assert/strict';
const version=fs.readFileSync('gradle.properties','utf8').match(/^mod_version=(.+)$/m)[1].trim();
assert.equal(version,'0.1.0-alpha.1');
const out=path.join('build/releases',version);fs.mkdirSync(out,{recursive:true});
const gameLog=fs.readFileSync('build/alpha-final-validation.log','utf8');
assert(gameLog.includes('All 152 required tests passed'));assert(gameLog.includes('BUILD SUCCESSFUL'));
for(const name of ['build/alpha-json-client-ready.log','build/alpha-json-minimal-client.log'])assert(fs.readFileSync(name,'utf8').includes('ALPHA_JSON_SMOKE_SUCCESS'));
const suites=fs.readdirSync('build/test-results/test').filter(f=>/^TEST-.*\.xml$/.test(f)).map(f=>fs.readFileSync('build/test-results/test/'+f,'utf8'));
let tests=0;for(const xml of suites){assert(/failures="0"/.test(xml)&&/errors="0"/.test(xml));tests+=Number(xml.match(/<testsuite[^>]* tests="(\d+)"/)[1]);}
const files=[];
for(const suffix of ['.jar','-bundled.jar','-sources.jar']){
 const name=`modularmagic-${version}${suffix}`;fs.copyFileSync('build/libs/'+name,path.join(out,name));
 files.push({name,bytes:fs.statSync(path.join(out,name)).size,sha256:crypto.createHash('sha256').update(fs.readFileSync(path.join(out,name))).digest('hex')});
}
fs.writeFileSync(path.join(out,'SHA256SUMS.txt'),files.map(f=>`${f.sha256}  ${f.name}`).join('\n')+'\n');
fs.copyFileSync('README.md',path.join(out,'README.md'));fs.copyFileSync('LICENSE',path.join(out,'LICENSE'));
fs.writeFileSync(path.join(out,'RELEASE-NOTES.txt'),`Modular Magic ${version}\nMinecraft 1.21.1 / NeoForge 21.1.78 / Java 21\n\n更新内容\n- 完全落空时，未使用预留以太的默认返还比例改为 90%。已实际消耗的以太与专注规则不变。\n- 法术编写台新增 JSON 页面，支持编辑、粘贴、复制导出及导入装配草稿。\n- 生存导入核对同类型核心及节点宝石，按差额消耗与退回；失败保留原核心及材料。创造模式无需额外宝石。\n- 导入由服务端校验，包含尺寸、节点类型、版本与材料检查；压缩传输有明确上限。\n- L2Magic 与其运行库为必需前置；JEI、Jade、Patchouli 为可选联动，均不在 bundled 包内。\n\n安装\n普通版与 bundled 版二选一，勿同时安装。普通版另行安装 L2Magic 及其必需运行库；bundled 已内置这些前置。\n\n旧世界\n已有世界保留保存的配置，不覆盖自定义值。若希望使用 90% 返还，请将服务端配置 refunds.unusedManaRefundRatio 设为 0.9。\n网络协议已更新，客户端与服务器应使用同一版本。发布前请备份存档。\n\n验证\n${tests} 项单元测试、152 项游戏测试通过；包含联动的实机检查和不安装 JEI/Jade/Patchouli 的实机检查均通过。\n构建使用本机已缓存的固定 Minecraft/NeoForge 工具链输出，跳过上游离线下载步骤。\n`);
const validation={version,minecraft:'1.21.1',neoForge:'21.1.78',java:21,unitTests:tests,gameTests:152,clientJsonSmoke:true,withoutJeiJadePatchouli:true,defaultUnusedManaRefundRatio:.9,buildMode:'offline with existing pinned Minecraft toolchain outputs',files};
fs.writeFileSync(path.join(out,'validation.json'),JSON.stringify(validation,null,2)+'\n');
fs.mkdirSync(path.join(out,'verification'),{recursive:true});
for(const f of ['alpha-final-validation.log','alpha-json-client-ready.log','alpha-json-minimal-client.log'])fs.copyFileSync('build/'+f,path.join(out,'verification',f));
for(const file of ['alpha-json-editor.png','alpha-json-imported.png'])fs.copyFileSync('build/alpha-validation/client/screenshots/'+file,path.join(out,'verification',file));
console.log(JSON.stringify({out,unitTests:tests,gameTests:152,files},null,2));
