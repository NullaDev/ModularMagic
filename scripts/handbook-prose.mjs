import fs from 'node:fs';
import path from 'node:path';

const text=(title,body)=>({type:'patchouli:text',title,text:body});
const craft=id=>({type:'patchouli:crafting',recipe:'modularmagic:'+id});

export function redstonePages(en){return [
 text(en?'A Quiet Rune':'让符文歇息',en?
  'Redstone has a rhythm of its own. When I brought its signal near the runes, the flow fell quiet; when it faded, the familiar pattern began again.$(br2)$(l)A signal pauses an emitter, resonator or working device. Remove it to let the work resume.$() The aether already gathered and the paths already tuned remain.':
  '红石也有自己的节律。我将它的信号引到符文旁，原本流转的微光便安静下来；信号退去，熟悉的纹样又继续展开。$(br2)让发射器、共鸣器或正在工作的器物$(l)收到红石信号，便能令它暂歇$()。撤去信号，工作便会继续，积蓄的以太与记住的去路都还在。'),
 text(en?'Rest Along a Branch':'让一条支路歇息',en?
  'Signal a resonator, and the connected runes farther along its branch grow still as well. Even a lamp with light left inside will rest until that signal fades.$(br2)Reservoirs simply hold the gathered light. $(l)Redstone does not interrupt their storage, supply or container charging.$()':
  '把信号交给共鸣器，与它相连的一路器物也会歇息。灯中即使还存着微光，也会暂时熄灭；信号退去，便沿着原来的联系重新亮起。$(br2)储槽只负责收拢与流转微光。$(l)红石不会阻断它的收存、供能或容器充能。$()'),
 text(en?'Borrowing Daylight':'借日光安排作息',en?
  'A daylight detector can tend that signal for me. Leave it in its ordinary state and connect it to a lamp or an upstream resonator: daylight asks the runes to rest, and night lets them wake.$(br2)This leaves the road lit when I need it, while other branches of the workshop can keep working.':
  '阳光传感器可以替我照看那道信号。让它保持通常的样子，接到晶灯或上游的共鸣器上：日光充足时，信号令符文歇息；夜色降临，信号散去，灯便重新亮起。$(br2)如此，归途在需要时有光，工坊里的其他支路也能照常忙碌。'),
 text(en?'Light on Its Way':'尚在途中的微光',en?
  'When redstone stills an emitter, light still travelling from it returns to its chamber. Light that has already arrived remains with its recipient.$(br2)Stopping only the emitter therefore need not put a distant device to sleep. To let the devices rest together, signal their resonator branch or the devices themselves.':
  '红石令发射器歇息时，尚在途中的微光会收回器物之中；已经抵达远处的积蓄，却仍留在那里。$(br2)因此，只停下发射器，远处的器物未必立即歇息。若想让它们一起停下，应把信号交给相连的共鸣支路，或交给器物本身。'),
 text(en?'When the Land Sleeps':'土地也会沉睡',en?
  'A resting world anchor withdraws its mark from the land and no longer spends aether to keep it awake. If no traveller or other anchor remains nearby, the land sleeps too; even its daylight detector can no longer follow the sun.$(br2)Return to wake that place before expecting its devices to answer again. To keep a workshop awake while its lamps rest, signal the resonator rather than the world anchor.':
  '世界锚歇息时，留在土地上的印记也随之收回，不再消耗以太维持那份守望。若四下无人，也没有别的锚照看，这片土地便会沉睡，连阳光传感器也无从追随昼夜。$(br2)待你返回，让土地重新醒来，器物才会继续回应信号。若只是想让灯歇息、工坊继续运转，把信号交给共鸣器便好。'),
 {type:'patchouli:relations',entries:['aether_resonator','monster_ward_lamp','creature_ward_lamp','world_anchor'].map(id=>'modularmagic:energy/'+id)}
];}

export function wardPages(index,en){
 const id=index?'creature_ward_lamp':'monster_ward_lamp';
 return [
  {type:'patchouli:spotlight',item:'modularmagic:'+id,text:en?(index?
   'The green-blue light leaves the land quieter than before. Grass still grows and water still flows, yet new animals no longer appear nearby.$(br2)Supply aether to this lamp wherever you want that stillness to remain.':
   'A torch drives back the darkness close at hand. The golden light in this crystal reaches farther: new monsters cease to emerge within its watch.$(br2)Supply aether to the lamp and let its rune keep watch over the place you choose.'):(index?
   '青色的微光铺开，四周比从前安静了些。草仍会长，水仍会流，却不再有新的动物在附近出现。$(br2)将以太送入灯芯，便能让这份静谧留在需要的地方。':
   '火把驱散眼前的黑暗，晶灯中的金色微光却能照看更远处的阴影。它亮起时，四周便不再有新的怪物悄然出现。$(br2)将以太送入灯芯，让符文替你守望这片地方。')},
  text(en?'Feeding the Light':'为灯芯留一缕光',en?
   'An adjacent reservoir, a pulse or a tuned resonator can feed the lamp. Its watch extends $(l)64 blocks in every direction$(), through walls and above and below the light.$(br2)It spends 2 aether each second. When its stored light runs out, the lamp darkens and its watch ends.':
   '相邻的储槽、送来的射流，或已经接通的共鸣器，都能为灯供能。符文的约束可笼罩$(l)周围六十四格$()，越过墙壁，也延伸到高低不同的地方。$(br2)每秒需要两份以太维持。灯中留存的微光耗尽，它便熄灭，那份守望也会随之散去。'),
  text(en?'Those Already Here':'已经来到灯下的生灵',en?(index?
   'Its stillness reaches animals on land, creatures in the water and bats in the dark. Monsters do not answer this rune.$(br2)It does not drive away creatures already present. Animals may still have young, and a spawner or spawn egg keeps its own calling.':
   'The rune prevents new monsters from emerging; it does not drive away those already here. Keep watch for anything that wandered in from beyond its reach.$(br2)Animals may still have young, and a spawner or spawn egg keeps its own calling.'):(index?
   '这份静谧也能传到水中，令水生生物与蝙蝠不再自然出现；怪物却不受这道纹样约束。$(br2)灯不会驱逐已有的生灵。饲养的动物仍能繁衍，刷怪笼与刷怪蛋也仍循着各自的召唤。':
   '符文约束的是新生的怪物，已经来到灯下的并不会消失，也仍须留意从远处走来的身影。$(br2)饲养的动物仍能繁衍，刷怪笼与刷怪蛋也仍循着各自的召唤。')),
  craft(id)
 ];
}

export function receiverPages(en){return [
 {type:'patchouli:spotlight',item:'modularmagic:amethyst_aether_receiver',text:en?
  'A small piece of amethyst can still hear the crystals I left behind. With this charm at hand, a thin violet light finds its way from their resonance to my carried containers.$(br2)Keep the receiver and an aether container in your pack or offhand. $(l)No tuning is needed.$() It listens for your nearby networks on its own.':
  '一小片紫晶，也能听见我留在远处的水晶。有它相伴，淡紫色的微光便循着共鸣而来，流入随身的容器。$(br2)将接收器与以太容器一起放在背包或副手中，$(l)不必逐一调谐$()，它自己便能寻到附近属于你的共鸣。'},
 text(en?'Within Earshot':'听得见的距离',en?
  'Its call reaches 16 blocks, carrying at most 50 aether each second. The crystals must belong to a living resonance network with aether to spare.$(br2)More charms do not make that call stronger. For distant journeys or a personal anchor, take the more capable Aether Receiver instead.':
  '这份呼应能传到十六格之内，每秒最多带来五十份以太。水晶须仍与共鸣相连，也须有积蓄可送。$(br2)多带几枚，也不会让同一份呼应变得更强。若要走得更远，或借个人供能锚相伴，就该换用更精巧的随身以太接收器了。'),
 craft('amethyst_aether_receiver')
];}

function materializerPages(en){return [
 {type:'patchouli:spotlight',item:'modularmagic:aether_materializer',text:en?
  'The mimic remembers a material even when my hands are empty. I gave that pattern a place to settle and brought aether to it; before long, real materials began to gather beside it.$(br2)Place a shaped mimic in the materializer and supply aether. Each act of forming spends aether, while the mimic remains.':
  '拟材记得物质的模样，即使我的手边已经空无一物。我给那道纹样留了一处安放的位置，再引来以太，实物便在一旁渐渐积起。$(br2)将定型的拟材放入凝形器，并接上以太。每次成形都会消耗相应的以太，拟材本身则留下。'},
 text(en?'Gathering What Takes Form':'接住成形之物',en?
  'A hopper below can carry the finished materials into a chest. When aether is scarce or the output is full, the pattern rests until there is room to continue.$(br2)Water, lava and powder snow need a vessel to leave the device: keep empty buckets in its bucket slot.':
  '在下方接一只漏斗，便能把新成形的材料收进箱子。以太不足，或产物无处安放时，纹样会暂歇，等条件齐备再继续。$(br2)水、岩浆与细雪要借容器带走；让空桶留在桶槽里，才能接住它们。'),
 craft('aether_materializer')
];}

/** Reapply the shared editorial choices after generators that own overlapping book pages. */
export function refineHandbook(assets){
 const edit=(file,change)=>{if(!fs.existsSync(file))return;const value=JSON.parse(fs.readFileSync(file,'utf8'));change(value);fs.writeFileSync(file,JSON.stringify(value,null,2)+'\n');};
 for(const [locale,en] of [['zh_cn',false],['en_us',true]]){
  const root=path.join(assets,'patchouli_books/assembly_guide',locale);
  edit(root+'/entries/research/experience.json',j=>{j.category='modularmagic:misc';});
  edit(root+'/entries/equipment/aether_materializer.json',j=>{j.category='modularmagic:mimics';j.pages=materializerPages(en);});
  edit(root+'/entries/tutorial.json',j=>{j.name=en?'A First Spell':'初次施法';if(!en)for(const p of j.pages)if(p.text)p.text=p.text.replace(/(?<!雕)刻出来/g,'雕刻出来');});
  edit(root+'/categories/energy.json',j=>{j.description=en?'Store and carry aether, supplying the workshop and the spells you take with you.':'储存与传递以太，让它流向工坊中的器物，也伴你施法远行。';});
  edit(root+'/categories/misc.json',j=>{j.description=en?'Encounters, observations and notes from experiments along the way.':'旅途中的见闻、观察线索与试验札记。';});
 }
}
