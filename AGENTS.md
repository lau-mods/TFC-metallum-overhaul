# TFCM 開発ガイド

## 仕様と実装状態

- 新規実装の要求仕様は `PROJECT.md`。JavaコードとGradle設定にはM01の対応環境・依存関係基盤を実装済みであり、後続機能の実装済みを意味しない。
- GradleはNeoForge `21.1.265`、Mod IDは `tfcm`、基本パッケージは `net.claustra01.tfcm` を使用する。
- Minecraftは `[1.21.1]` に限定する。TFC `[4.2.12,)`、Patchouli `[1.21.1-93-NEOFORGE,)`、FirmaLife `[3.0.15,)` はすべて必須で、TFCMより先に読み込む。鉱石粉砕にはLychee `[6.7.4+neoforge,)` が必須で、Lycheeが要求するKiwiも実行環境に含める。

## M01 verification

- `gameTest` source setを使用し、`runGameTestServer` はTFC・Patchouli・FirmaLife 3.0.15・Lychee・Kiwiを含めて実行し、続けて`runGameTestServerHotOrNot`、`ContentConfig`、`FreshConfig`、`SurvivorsButchery`、`SurvivorsButcheryDisabled`を連結実行する。
- 各runは`tfcm.gametest.report`と`tfcm.gametest.structures`を設定する。標準JUnit XMLは`build/test-results/gametest/`に出力する。
- `./gradlew classes build runGameTestServer`でcompile、build、全GameTest環境を検証する。`tests/e2e/foundation-boot.mjs`は必須Modを導入した専用サーバーとclient `tfcm-a`の接続を検証する。

## M02 metals

- 54金属の通常item IDは`tfcm:metal/<form>/<metal>`、block IDは`tfcm:metal/block/<metal>`、slab/stairsはblock ID末尾に`_slab`/`_stairs`を付ける。溶融流体は`tfcm:metal/<metal>`、bucketは`tfcm:bucket/metal/<metal>`を使用する。
- 流体の翻訳キーは流体源と流れで共通とし、`fluid.tfcm.metal.<metal>`と`fluid.tfcm.molten_andesite`を使う。英語の流体名には`Molten`を付けず、設置ブロック・バケツの表示名には残す。FirmaLifeのChromiumとStainless Steelも`AssetOverridePack`で`assets/firmalife/lang/en_us.json`の流体名2件を優先する。
- タングステン鋼の中間材は`tfcm:metal/ingot/weak_tungsten_steel`と`tfcm:metal/ingot/high_carbon_tungsten_steel`。Weakの溶融流体・バケツは通常金属と同じ命名で登録し、2種の中間材とともに`tungsten_steel`の有効化設定に従う。独立流体は`tfcm:molten_andesite`とする。金属別データには`tfcm:metal_enabled` load conditionを付ける。
- `MetalDataProvider`がcasting、anvil、welding、heating、alloy、fluid/item heat、item size、common item/block/fluid tag、採掘tag、block lootを`src/generated/resources`へ生成する。変更後は`./gradlew runData`で生成物を同期する。
- Double IngotとDouble SheetのWelding tierはTFCと同じく金属tierの1つ下（最小0）とし、同金属の金床を作る前に製作できるようにする。Metal Block、Slab、Stairsの表示名はTFCと同じ`<Metal> Plated Block/Slab/Stairs`とする。
- 合金の範囲はConstantan、Electrumが各40–60%、InvarがWrought Iron 60–70%とNickel 30–40%、Osmiridiumが60–80%と20–40%、SolderがAntimony 40–60%とBismuth・Tin各20–40%、Andesite Alloyが89–91%と9–11%とする。
- Metal BlockはTFCと同じくHammer損耗、Sheet 4個、`#minecraft:planks`から8個、Slabは3個から6個、Stairsは6個から8個を作る。Netherite IngotはNetherite ScrapとBlack Steel Ingotのtier 6 Weldingでも作り、Netherite ScrapにはNetherite Ingotと同じheatを定義する。
- Weak Tungsten Steelは溶融Black SteelとTungstenを各45〜55%で合金化し、通常・耐火のインゴット鋳型で100 mBずつ鋳造する。合金レシピには`tungsten`の有効化条件も付ける。Weak 1個とBlack Steel Ingot 1個の溶接でHigh Carbon 1個、最後の3手が打撃の金床加工でTungsten Steel Ingot 1個、完成品2個の溶接でDouble Ingot 1個を作る。この3工程はすべてtier 6。WeakとHigh Carbonは1535℃でWeak 100 mBに戻す。熱特性・サイズはTungsten Steel Ingotと同じ。中間材には他の金属形状を生成しない。
- M02のGameTestは登録参照、仕様値とheat、鋳造、金床・溶接、合金、Andesite Alloyを検証する。`./gradlew classes build runGameTestServer`で全GameTest runを実行する。

- Manganese、Molybdenum、Neodymium、Vanadium、Hastelloy、High Speed Steelと既存のCobalt、Magnesium、Osmium、Platinum、Thorium、Titanium、Tungsten、Zirconiumのアイテム・ブロック・溶融流体のパレットはIG 0.9.1-b5526のIngotから採る。合金2種の比率はPROJECT.mdに従う。

## M03 metal forms

- 54金属すべてに`foil`、`gear`、`nail`、`ring`、`rivet`、`screw`、`stamen`、`wire`、`plate`、`nugget`、`dust`を常設し、IDは`tfcm:metal/<form>/<metal>`とする。
- FoilはSheet 1→2、GearはDouble Sheet 1→1、Nail/Rivet/ScrewはStamen 1→5、RingはStamen 1→2、Stamen/WireはRod 1→2、PlateはIngot 1→1を金属tierのAnvilで作る。
- Gearは`punch_last,hit_second_last,upset_third_last`、Nailは`punch_last,hit_not_last,bend_not_last`、Ringは`hit_last,draw_second_last,draw_third_last`、Rivetは`draw_not_last,bend_any,hit_any`、Screwは`hit_any,hit_any,draw_last`、Stamenは`bend_last,draw_second_last,draw_third_last`、それ以外のAnvil形状はTFC Sheet/Rodと同じ`hit_last,hit_second_last,hit_third_last`を使用する。TFC 4.2.12本体には拡張形状とPlateの同名レシピはないため、拡張形状の数値・操作列はTFC本体からは照合できない。
- Nuggetは金属tierのAnvilで`#c:rods/<metal>` 1本から5個を作る。最後の3手は打撃（`hit_last,hit_second_last,hit_third_last`）とする。Ingotとの相互クラフトは廃止し、Ingotに戻すには1個10 mBで溶解して100 mBを再成形する。DustはIngot 1→Dust 1のTFC Quern加工で、Create導入時はMillstone（200 tick）、IE導入時はCrusher（3,000 FE）でも同じ加工ができる。IEのArc Furnaceは`#c:dusts/<metal>` 1個を同金属のIngot 1個へ戻す（添加物なし、100 tick、51,200 FE）。CrusherとArc FurnaceはIE本体に同じ加工がある場合は同一IDを置換し、金属無効時は共通タグ経由の加工を残す。DustはVanillaのSugar、NuggetはGold Nuggetと同じ輪郭・向きにする。PlateとDustの溶融量は各100 mB。Dustは鉱石Powderと別アイテム・別タグにする。
- 金属別common item tagは`c:<form>s/<metal>`を用い、集合タグ`c:<form>s`にも含める。各形状のHeating、item heat、size/weight、翻訳、modelとtextureを生成・登録する。
- TFC More Items・TFC Metal Tools相当として、SheetとRodを持つTFC 4.2.12の19金属（`TfcMetal`: Bismuth、Bismuth Bronze、Black Bronze、Black Steel、Blue Steel、Brass、Bronze、Cast Iron、Copper、Gold、Nickel、Red Steel、Rose Gold、Silver、Steel、Sterling Silver、Tin、Wrought Iron、Zinc）にもF-004・F-005の11形状を`tfcm:metal/<form>/<metal>`で常設する。加工規則、個数、溶融量、size/weightは上記の同形状と同じとし、Anvil tierはTFC本体の同金属Rod/Sheetレシピに合わせる（TFCがtierを持たない金属は省略）。熱特性はTFCの同金属Ingot item heatとfluid heat、溶融先は`tfc:metal/<metal>`。Wrought Ironは部品・範囲工具を含む全形状で`tfc:metal/cast_iron`、Compressed Ironは全形状で`tfc:metal/wrought_iron`へ溶融する。`c:<form>s/<metal>`と集合タグへ含める。
- FirmaLife 3.0.15（必須）のChromium、Stainless Steel（`TfcMetal`内）も上記11形状を常設登録する。tierは4、溶融先は`firmalife:metal/<metal>`、熱特性はFirmaLifeの値で、FirmaLife読込条件や任意tagの回避策は付けない。textureはFirmaLifeのIngotパレットをSteel系の明度幅へL補正して適用する。
- `./gradlew runData`で生成物を同期し、`./gradlew classes build runGameTestServer`で全GameTest runを検証する。M03 GameTestは8拡張形状の登録・加工・熱、Plate、Nugget、Dust、54金属への適用を確認する。

## M04 material parts

- Bow、Crossbow、Arrowは部品組立だけで作り、TFCの`minecraft:bow`、`minecraft:crossbow`、`tfc:crafting/arrow`とVanillaの火打石の`minecraft:arrow`は同一IDで無効化する。Iron Arrow Headの代わりにObsidian Shardを使う`tfcm:crafting/material/arrow_obsidian`を追加する。Plant String、Bamboo String、Leather Stringは`c:string`に加えてTFCの`c:strings`へ登録し、Leather Strapは入れない。
- 革、植物、竹、弓・弩、矢、工具組立用の部品は部品名のflat item IDを使用する。Plant Blockだけは`tfcm:plant_block`のblock/itemとして登録する。
- `c:plant/grass`（TFC More Items準拠でVanillaの草とTFCの草13種）へのPlant Fiber採取と、Plant BlockからThatchへの乾燥はLycheeのレシピで行う。独自の右クリックイベント・ブロックrandomTick実装は持たない。
  - `tfcm:recipe/lychee/material/plant_fiber_use_hand`は空の主手で発動し、1個を80%と追加1個を30%の独立抽選で落とす。`tfcm:recipe/lychee/material/plant_fiber_use_knife`は`#c:tools/knife`で発動し、3個を90%と追加2個を50%で落とし、`damage_item`で耐久を1消費する。両レシピとも1回ごとに1秒の`add_item_cooldown`、灰のparticle、`minecraft:item.crop.plant`音、40%で`minecraft:air`へ置換する処理を持つ。破壊時のdropはない。
  - `tfcm:recipe/lychee/material/thatch_from_plant_block`は`tfcm:plant_block`の`lychee:random_block_ticking`レシピで、参照どおりトップレベル`if`に10%の`chance`を付けて`tfc:thatch`へ置換する（Lychee 6.7.4での実効は1 random tickあたり約1%）。itemの三人称表示はTFC More Itemsの値を`thirdperson_righthand`へ適用する。独自tierや効果は持たせない。
- Knifeを使う加工はTFC Advanced Shapeless Craftingの`damage_crafting_remainder`で1耐久を消費する。
- 完成Bow、Crossbow、Arrowは独自完成品を登録せず、各中間部品からVanillaの完成品へ組み立てる。全素材部品とPlant BlockにTFC item size/weightを定義する。
- `MaterialDataProvider`がrecipe、grass/block loot、item size、model、blockstateを`src/generated/resources`へ生成する。M04 GameTestは登録と属性、植物・竹加工と乾燥、完成品組立とKnife損耗を検証し、`tests/e2e/material-parts.mjs`は全素材モデルを一画面で検証する。

## M05 equipment and anvils

- Invar、Titanium、Netherite、Tungsten Steelの工具・工具頭・武器・防具・補助装備は`tfcm:metal/<part>/<metal>`、金床は`tfcm:metal/anvil/<metal>`を使用する。工具tierは順にlevel `3/5/6/7`、耐久`2200/3300/6500/8125`、速度`8/11/12/13`、攻撃補正`4.75/7/9/10.5`、Enchantability `12/17/22/25`とする。
- 防具のBoots/Leggings/Chestplate/Helmet防御はInvar `1/4/5/2`、Titanium `2/5/6/2`、Netherite `3/6/8/3`、Tungsten Steel `4/7/9/4`。耐久は順に`429/495/528/370`、`650/750/800/550`、`884/1020/1010/715`、`1105/1275/1360/935`、Enchantabilityは`12/17/23/25`、Toughnessは`0/2/3/4`、Knockback抵抗は`0/0.05/0.10/0.15`とする。
- 工具組立にはF-006のHandle、Binding、Tool Riveting由来のCrossguard/Pommelと、F-004のRing・Rivet・Wireを使用する。
- Tong PartとTongsは`tfchotornot`導入時だけ登録し、Tongsは同Modの公開`TongsItem`を使用する。`tfchotornot:tongs`へ統合するが`insulating`には追加せず、独自の耐熱倍率や保持効果を付けない。
- 形状のAnvil tierと熱特性はF-002、TFCの同金属Sheet/Rodレシピと量比例の計算を正とし、参照元の値へ揃えない。Crossguard 25 mBとPommel 24 mBの熱容量も同じ計算とする。
- Fishing RodはTFCと同じ` S/ SL/SXL`（X=Fish Hook）で組み立てる。
- `TfcToolAssemblyDataProvider`はTFC Metal Tools 1.0.7の組立をTFCの工具金属9種へ適用する。13工具の完成品はTFCの同一ID `tfc:crafting/metal/<tool>/<metal>`を置換し、tier 2以下は`NX/HG`、tier 3以上は` NX/GHR/RL `を基本にする。CopperのPickaxe/Propickは`NX/HN`（`#c:string/plant`）、Sawは`GX/HG`（`#c:string`）の紐組立とする。工具ごとの例外は同classの表を正本とし、Headの鍛造bonusは`input_row`/`input_column`で引き継ぐ。Shearsは`tfcm:crafting/metal/shears/<metal>`を追加し、TFCのWeldingも残す。
- 9金属のCrossguardはRod 1→2のAnvil（`bend_last,draw_second_last,draw_third_last`、bonusあり）、PommelはRing 2個のtier 1 Weldingで作り、溶融量は25/24 mBとする。CrossguardとPommelはTFC Metal Toolsの金属別形状を基に、追加4金属を含む全13金属で同金属のIngotに合わせて配色する。
- 4金属の金床はTFCと同じく`noOcclusion`、`SoundType.ANVIL`、`strength(10, 10)`、blockstateの回転は`north=90,east=180,south=270,west=0`とする。tierは`3/5/6/7`。同金属のDouble Ingot 7個で製作し、Heatingで同金属1400 mBへ戻す。TFC Anvil block entityと`tfc:anvils`、pickaxe採掘tagへ統合する。
- `tfc:blast_furnace_tuyeres`、`tfc:trip_hammers`、`tfc:holds_large_fishing_bait`、`tfc:anvils`（item）、`tfc:tools/<metal>`、`tfc:metal_item/<metal>`へ該当品を追加する。`tfc:sheets`、`tfc:double_sheets`、`tfc:double_ingots`は旧TFCMの別名で`c:`の同名tagを含む。Anvil recipeの鍛造bonus指定はTFC 4.2.12のcodecどおり`apply_bonus`であり、`apply_forging_bonus`ではない。
- `EquipmentDataProvider`が装備のAnvil/Welding/Crafting/Heating、item heat・size、tool/tag、model、金床のrecipe・loot・blockstateを`src/generated/resources`へ生成する。変更後は`./gradlew runData`、`./gradlew classes build runGameTestServer`、`node tests/e2e/equipment-anvils.mjs`で検証する。

## M06 ores and gems

- 独自鉱石は品位あり24種と品位なし4種を`Ore`で定義する。各TFC母岩、Netherrack、End Stone版は`tfcm:ore/<ore item name>/<host>`、Small Oreと地表sampleは`tfcm:ore/small_<ore>`を使用する。
- TFCの12×3品位鉱石と17品位なし鉱石にはNetherrack・End Stone版を追加し、元のTFC鉱石itemをdropする。FirmaLife（必須）Chromite 3品位×2版も常設登録し、FirmaLife mod-loaded conditionは付けない。
- Nether鉱石は硬度3・耐爆10、End鉱石は硬度3・耐爆9、TFC母岩版はTFCの母岩category hardnessを使用する。全鉱石blockを`c:ores`、`minecraft:mineable/pickaxe`、`tfc:prospectable`、`tfc:mineable/propick`へ追加する。探鉱表示は標準block translation key末尾の`.prospected`を使用する。
- 鉱石blockの英語名はTFCと同じ`<Grade> <Host> <Ore>`（品位なしは`<Host> <Ore>`）、`.prospected`は品位と母岩を含まない鉱石名とする。Desh、Ostrum、Caloriteの表示名は`Raw Desh`、`Raw Ostrum`、`Raw Calorite`とし、既存の`<Grade> <Host> <Ore>`・`Small <Ore>`・`.prospected`規則をそのまま適用する。ja_jpは`デッシュの原石`等、ru_ruは`Необработанный деш`等を用いる。
- Small OreのitemはTFCと同じく`tfcm:item/ore/small_<ore>`を貼った平面modelとし、地表の立体modelはblockだけに使う。地表modelのうちBauxite、Galena、UraniniteはTFC-IE Crossover 2.1.3、Cobaltite、Monazite、Native Iridium、Native Osmium、Native Platinum、Rutile、Stibnite、WolframiteはTFC Metallum U 1.0.8の形状とUVをそのまま使い、参照先だけ原石の内部色を使った不透明な専用texture（`tfcm:block/groundcover/<ore>`）に変えて`src/main/resources/assets/tfcm/models/block/groundcover/`に置く。残り39種は`IndicatorModels`の18形状から生成し、高さは原則2px、結晶の一部は3pxとする。生成モデルのUVは同寸の不透明矩形（輪郭を除く内部画素を優先）から選ぶ。当たり判定はTFC `GroundcoverBlock.looseOre`のまま変えない。
- 品位なし鉱石の地表sampleは`tfcm:ore/small_<ore>`のblockだけを登録し、BlockItemを作らない。対象はFluorite、Apatite、Quartz、Rose Quartz、`TfcOre.UNGRADED`の17種、Bituminous Coal、Halite、Lignite、Nether Quartzの計25種で、壊すと元のraw item（Nether Quartzは`minecraft:quartz`）を落とす。
- 鉱石itemを`tfc:metal_ores`、`tfc:ore_pieces`、`tfc:small_ore_pieces`、`c:ores`、`c:ores/<ore>`、`c:ores/<ore>/<grade>`、`c:ores/<metal>/<grade>`へ追加する。
- QuartzとRose Quartzはraw ore itemとgemの両方から、FluoriteとApatiteはraw ore itemから、TFC本体のQuernと同じ形式で各Powder 4個にし、各PowderをTFC gem powder・bowl powder tagへ追加する。Certus Quartz Powder `tfcm:powder/certus_quartz` はCertus Quartz gemのみからQuernで4個作り、同じpowder tagと`c:dusts/certus_quartz`・`c:dusts`へ追加する。Rose Quartzは鉱石ブロック・small ore・Raw Rose Quartz・Rose Quartz gem・Powderを持ち、Raw Rose QuartzをTFC SandpaperでRose Quartz gemへ研磨する。Cut QuartzはTFC Sandpaperの損耗を使い、Certus Quartzとは別itemとして登録する。Cut Quartzは`c:gems/quartz`、Rose Quartzは`c:gems/rose_quartz`、Certus QuartzはAE2の`c:gems/certus_quartz`（AE2の`ae2:all_certus_quartz`が参照）へ入れ、`c:gems`は3つを参照する。Rose QuartzのPowderは`c:dusts/rose_quartz`として`c:dusts`に含める。TFC 9種の宝石Powder textureは`tfc/powder/graphite.png`と同じ輪郭に結晶の煌めきを付けた`project/tfcm/textures/item/powder/gem_shape.png`へ元のTFC宝石Powderの色と高輝度スパークルを適用し、TFCMのQuartz・Rose Quartzは各gem textureから同じ`gem_shape.png`で生成する。鉱物枠のFluorite・Apatite Powderは各`block/ore/<ore>.png`の色を`tfc/powder/graphite.png`へそのまま`tools/textures/regenerate.py`で適用する。
- Quartz、Rose Quartz、Fluorite、Apatite、Certus Quartzに加え、TFCのgem powder 9種（Amethyst、Diamond、Emerald、Lapis Lazuli、Opal、Pyrite、Ruby、Sapphire、Topaz）も、Create導入時はMillstone（200 tick）、IE導入時はCrusher（3,200 FE）で同じ4個を生成する。入力はQuernと同じgem・raw oreの組合せとし、TFCM鉱物のレシピには`tfcm:ore_enabled`を付ける。
- Apatite PowderはTFC肥料として1個でリン50%を補給する。窒素とカリウムの補給量は0とする。
- `OreDataProvider`がblockstate、model、loot、tag、heating、quern、研磨を`src/generated/resources`へ生成し、langは`src/main/resources/assets/tfcm/lang/`で手動管理する。変更後は`./gradlew runData`と両GameTest runで機能を検証し、`node tests/e2e/ore-samples.mjs`で移植11種と生成18形状の地表sampleの表示を検証する。

## M07 ore processing

- 42系列の中間item IDは`tfcm:ore_processing/<form>/<series>`（`rocky_chunks`、`chunks`、`dirty_dust`、`powder`、`pellet`）、7色の砂は`tfcm:ore_processing/sand_pile/<color>`を用いる。Dirty Pileはitem、recipe、loot、tag、lang、modelのいずれにも生成しない。
- TFC単独経路は`ProcessingSeries`を定義の正本とし、各行を`砂/主岩/副岩/Gem/副産物B/回収先`で表す。Native Copper=`red/basalt/andesite/opal/hematite/copper`、Native Gold=`yellow/quartzite/granite/quartz/native_silver/gold`、Hematite=`red/quartzite/shale/なし/sulfur/cast_iron`、Native Silver=`white/gneiss/granite/amethyst/galena/silver`、Cassiterite=`white/granite/gneiss/topaz/monazite/tin`、Bismuthinite=`black/granite/schist/pyrite/galena/bismuth`、Garnierite=`green/gabbro/basalt/opal/limonite/nickel`、Malachite=`green/limestone/dolomite/opal/limonite/copper`、Magnetite=`black/gabbro/basalt/なし/hematite/cast_iron`、Limonite=`brown/claystone/shale/opal/pyrolusite/cast_iron`、Sphalerite=`brown/dolomite/limestone/amethyst/galena/zinc`、Tetrahedrite=`black/schist/dolomite/pyrite/sphalerite/copper`、Galena=`black/limestone/dolomite/amethyst/sphalerite/lead`、Magnesite=`white/dolomite/gabbro/opal/limonite/magnesium`、Bauxite=`red/claystone/shale/sapphire/hematite/aluminum`、Uraninite=`black/granite/gneiss/なし/galena/uranium`、Chromite=`black/gabbro/basalt/ruby/cobaltite/chromium`、Rutile=`red/gneiss/schist/sapphire/hematite/titanium`、Zircon=`brown/granite/gneiss/topaz/monazite/zirconium`、Cobaltite=`black/gabbro/schist/pyrite/sulfur/cobalt`、Stibnite=`black/shale/slate/amethyst/galena/antimony`、Native Platinum=`black/gabbro/basalt/なし/chromite/platinum`、Wolframite=`black/granite/gneiss/quartz/cassiterite/tungsten`、Pyrolusite=`brown/limestone/shale/なし/limonite/manganese`、Monazite=`white/granite/gneiss/quartz/zircon/neodymium`、Molybdenite=`black/granite/gneiss/quartz/wolframite/molybdenum`、Vanadinite=`red/limestone/dolomite/topaz/galena/vanadium`、Beryl=`white/granite/gneiss/emerald/spodumene/beryllium`、Thorianite=`black/granite/gneiss/なし/galena/thorium`、Native Iridium=`black/gabbro/basalt/なし/native_platinum/iridium`、Native Osmium=`black/gabbro/basalt/なし/native_platinum/osmium`、Spodumene=`white/granite/gneiss/topaz/cassiterite/lithium`、Native Naquadah=`black/gabbro/basalt/なし/native_osmium/naquadah`、Mithril Matrix=`white/gneiss/granite/amethyst/native_platinum/mithril`、Cinnabar=`red/quartzite/schist/ruby/sulfur/redstone_dust`、Cryolite=`white/granite/gneiss/topaz/spodumene/cryolite_powder`、Graphite=`black/schist/phyllite/diamond/hematite/graphite_powder`、Sulfur=`yellow/tuff/basalt/pyrite/hematite/sulfur_powder`、Borax=`white/granite/gneiss/topaz/graphite/borax_powder`、Desh=`brown/basalt/gabbro/opal/rutile/desh`、Ostrum=`red/tuff/basalt/amethyst/hematite/ostrum`、Calorite=`red/basalt/andesite/ruby/sulfur/calorite`とする。Chromiteの加工itemとdataはFirmaLife必須化に伴い常設有効とし、Depositは`ProcessingDataProvider`で静的生成する。
- 鉱石を手に持って`#c:stones/hardened`を右クリックすると、Lycheeの`block_interacting`レシピが鉱石を1個消費し、Small/Poor/Normal/Richを`2/3/5/7`個、非金属を7個のRocky Chunkへ加工してその場に落とす。一次SluiceはChunk 100%、主岩30%、副岩15%、定義済みGemだけ0.02%の独立pool、QuernはChunk 1→同系列Dirty Dust 1とする。
- 二次SluiceはPowder 100%、Sand Pile 15%、同系列Dirty Dust 5%、副産物BのDirty Dust 1%を独立poolで出す。金属系列とBorax（Boron回収）のHeatingはPowder 5 mB、Pellet 100 mBとする。Create導入時のみ`create:compacting`で同系列のPowder 20個からPellet 1個を作る。圧縮・解体のクラフトレシピは生成しない。溶融レシピのないCinnabar、Cryolite、Graphite、Sulfurは流体を定義せず、Pelletも登録しない。Beryl Pellet `tfcm:ore_processing/pellet/beryl`の圧縮には同系列の粉を使う。Berylの溶融温度は1287℃。Cryoliteは二次SluiceとCreateの洗浄で`tfcm:ore_processing/powder/cryolite`を出力する。
- TFC 4.2.12の12系列とFirmaLife 3.0.15のChromiteについて、Poor/Normal/Richの既存Heating IDを同名のfalse conditionで無効化する。Small Oreのitem heatは無効時に空になる任意登録タグ`tfcm:small_ores/<ore>`を使う。Small Oreの直接溶融は維持し、TFCM鉱石には元からPoor/Normal/Rich直接溶融を生成しない。
- Sand Pileは共通の10階調の山形にTFCの砂の色を適用する。Sand Pile 4個とSand 1個は7色とも相互にクラフトできる。洗浄工程を迂回するTFCのQuern（品位あり12系列の4段階、Sulfur、Graphite、Redstone）は同一IDで無効化する。TFC 4.2.12に同名のPowderがある12系列、Graphite、Sulfurの洗浄結果は`tfc:powder/<系列>`そのもので、TFCMに同じPowderを登録しない。
- 中間itemを`c:metal/<form>`と`c:metal/<form>/<series>`へ追加し、`c:ores/clean_dusts`は`c:metal/powder`を含む。Dirty Pileのtagは作らない。
- Rocky Chunksは全42系列で同系列のChunksをlayer0、共通の`rocky_chunks/rock_overlay`をlayer1に使う。TFCMで画像を持つ金属鉱石のPowderはTFC Native Copper Powderの形状に各鉱石の色を適用し、非金属のBoraxとCryoliteはGraphite Powderの形状を維持する。
- 変更後は`./gradlew runData`で生成物を同期し、`./gradlew classes build runGameTestServer`でTFC単独とFirmaLife追加の両runを検証する。GameTestは独立した42行の期待表と生成loot JSONを照合する。
- Create・IEの追加経路はF-010の表に従い、`MachineProcessingDataProvider`から`data/tfcm/recipe/compat/`へ生成する。共通の中間素材を使い、TFC単独経路は維持する。副産物Aは追加経路のStep 3のみで、BerylにはCassiteriteを設定し、Boraxには設定しない。CreateのMithril Matrixの副産物BはNative Silver、既存TFC SluiceはNative Platinumとする。
- 実装はDataGeneratorと通常のレシピJSONに限定する。`neoforge:mod_loaded`（Create/IE等）と`tfcm:ore_enabled`を付ける。副産物が利用不能でも主処理を残すため、副産物あり・なしの排他的なレシピを生成する。独自serializer・Mixinは使用しない。
- 処理値はCreate 6.0.10本体のRaw Ore Crushing 400・Granite Milling 200、IE 12.4.2本体のOre/Raw Ore Crusher 6,000 FEを基準にする。Splashingは時間を指定せずCreateのFan設定に従う。IEの洗浄レシピは追加しない。

## M08 surface resources

- 4鉱石×21岩石の既存DepositにはTFC本体のloot tableを使う。JEIは`tfc:is_sluice`を真として`minecraft:alternatives`を順に評価し、同一アイテムの排他的な出力確率を合算する。独自のDeposit定義とlootは`tfcm`名前空間を使用する。
- Gravel、SandのDeposit定義は`data/tfcm/tfc/deposit/surface_resource/`、loot IDは`tfcm:surface_resource/...`とし、loot pool名は出力と確率を表す一意名（Sandだけは表順の`output_<index>`）を使用する。
- Gravel、7色Sandの各出力は確率を正規化せず、出力ごとに独立したloot poolを生成する。Gravelの銅は`tfc:ore/small_native_copper` 1個を25%で1回だけ抽選する。SandはWhite Sand Pile 100%、Whiteを含め同色のSand Pile 30%、Bone 5%、F-016の色別の粉2種を順に5%と2%で抽選し、レア出力は設けない。
- 地表資源および鉱石処理DepositのPan表示はmaterialごとの`tfcm:item/pan/<name>_full`、`_half`と共通の`tfcm:item/pan/empty`を使う。`<name>`は`gravel/<rock>`、`sand/<color>`、`rocky_chunks/<series>`、`dirty_dust/<series>`で、親はTFCの同名modelとする。materialは不透明なblock textureとし、Gravel/Sandは同じ素材、Rocky Chunkは系列の主岩のGravel、Dirty Dustは系列のSandを使う。TFCは自身の4鉱石分しかPan modelを登録しないため、`TFCMClient`が`models/item/pan`を`ModelEvent.RegisterAdditional`へ登録する。
- Sluiceの内容はJEI（任意、API `19.32.0.358`をcompileOnly）の`tfcm:sluice`カテゴリに表示する。レシピの起点はTFCの`tfc:sluices`タグの全アイテムで、Panは起点にしない。追加アドオンのSluiceもこのタグへ入れれば同じ扱いになる。loot tableはクライアントへ同期されないため、`SluiceRecipe.build`がサーバーのDeposit全件と読込済みloot tableから入力・出力・確率を作り、`OnDatapackSyncEvent`（ログインと`/reload`）で`tfcm:sluice_recipes`ペイロードとして送る。データパックの変更も表示へ反映され、TFCのDepositも含む。
- 変更後は`./gradlew runData`と両GameTest runで生成データとTFC Deposit登録を検証する。

## M09 範囲採掘工具

- Mining HammerとExcavatorは起点中央の3×3、Quarry Hammerは床・天井で起点中央の5×5、壁で起点の上3・下1・左右2の5×5を処理する。スニーク中は範囲採掘を行わず、狙った1ブロックのみを通常の採掘として処理する（耐久消費も1回分）。各工具の採掘速度は素材tierの40%とする。
- 追加候補ごとにmineable tagとtierを確認し、個別のBreak Eventと通常のサーバー破壊・loot処理を通す。Survivalでは1ブロックごとに耐久1を消費し、Creativeではdropと耐久消費を行わない。多層blockは通常破壊経路を通して1層だけ減らし、追加破壊を再帰起動しない。
- 3工具の攻撃補正はMining/Quarry Hammer 1.0、Excavator 0.9、攻撃速度補正は-3.1で、属性はTFCの`ToolItem.productAttributes`で作る。工具とHeadのrarityは金属のrarityとする。Quarry Hammer HeadはMining Hammer Headと同金属のDouble Sheetの金属tier Welding（bonusは`copy_best`）で作る。金属量はHead・完成工具ともQuarry Hammerが600 mB、Mining HammerとExcavatorが200 mBとする。
- 3工具とHeadはTFCの工具金属9種とInvar、Titanium、Netherite、Tungsten Steelへ展開する。Mining Hammer HeadはDouble Ingot 1個から`punch_last,upset_second_last,upset_third_last`、Excavator HeadはSheet 1個から`bend_last,upset_second_last,draw_third_last`を金属tierの金床で加工する。M09の工具Moldと鋳造レシピは登録しない。
- Hardened Stickは`tfcm:hardened_stick`の素材部品（`normal/light`）とし、TFC Barrelで`minecraft:stick` 1個を`#c:plantoil` 100 mB・1200 tickのsealed処理で作る。textureはvanilla stickを暗くした専用の手持ち表示を使う。
- 完成工具の組立はTFC Mining HammerのTFC Metal Tools版を常に使い、`crafting/metal/<tool>/<metal>`へ条件なしで生成する。tier 2以下は` NX/ HG`（`#c:rivets/<metal>`、Head、`tfcm:hardened_stick`、`#c:glue`）、tier 3以上は` NX/GHR/RL `で`#c:rings/<metal>`とLeather（Mining/Quarry Hammerは`#c:leather/string`、Excavatorは`#c:leather/strip`）を加え、Headの鍛造bonusを引き継ぐ。
- 3工具の持ち手は同金属のHammer（TFC金属はTFC 4.2.12、TFCM金属はTFCM）の柄に合わせ、木材色は共通、Head直下の上3段と末端3段の金属部（キャップ・カラーの有無と形）だけを金属ごとに変える。
- 完成工具・Headのitem heatは金属固有値を使う。サイズ/重量は完成工具が`very_large/very_heavy`、Headが`large/medium`とする。外観はTFCのHammer、Mace、Shovelと各Head modelを再利用する。
- 3工具を`c:tools`と`tfc:tools/<metal>`へ、Mining HammerとQuarry Hammerを`tfc:deals_crushing_damage`へ追加する。
- 範囲工具データ変更後は`./gradlew runData`で同期し、`./gradlew classes build runGameTestServer`と`node tests/e2e/area-tools.mjs`で検証する。

## M10 geodes

- AE2（`ae2`）導入時だけCertus Quartzのgem・powder・地表サンプル・晶洞6ブロックと各BlockItemを登録する。Quern、Create、IEの粉砕、loot、晶洞のconfigured/placed featureと専用Biome ModifierはAE2の読込条件を持ち、共通タグの参照は任意とする。結晶と地表サンプルは`ae2:item/certus_quartz_crystal`、晶洞はAE2のブロック画像を直接参照する。粉のみTFCMの宝石粉画像を同梱する。地表モデルは固定UVで手動管理する。クリエイティブタブアイコンは常にCopper Gearとする。
- Quartz、Amethyst、Certus Quartzは`mineral/<mineral>_block`、`mineral/budding_<mineral>`、`mineral/small_<mineral>_bud`、`mineral/medium_<mineral>_bud`、`mineral/large_<mineral>_bud`、`mineral/<mineral>_cluster`を使用する。
- 成熟ClusterはQuartzがCut Quartz 2個、AmethystがTFC Amethyst Gem 2個、Certus QuartzがCertus Quartz 2個を落とす。Budding BlockはSmall、Medium、Large、Clusterの順に成長させる。
- Budding Blockはrandom tickの1/5で6方向から1方向を等確率に選び、その方向の空気または水源に成長する。既存Budは向きを保ち、最初のSmall Budは選択方向を向く。
- Bud/Clusterの高さと底面幅はSmall=`3/4`、Medium=`4/3`、Large=`5/3`、Cluster=`7/3`。Amethyst系はVanilla Amethystのblock・bud・cluster textureを再利用し、全Bud/Cluster modelはcutoutで描画する。
- 有効な標準晶洞は外殻TFC Hardened Basalt、中間Raw Quartzite、内層Budding:鉱物:Raw Quartziteを2:5:1とする。層厚設定はfilling/inner/middle/outer=`1.7/2.2/3.2/4.2`。Bud配置はalternate層を必須とせず、内層候補に含まれるBudding Blockから成長できる。
- 配置はY -48..32、各300チャンクに平均1回、`underground_ores` stepで行う。TFC 4.2.12に全Overworld biome用tagがないため`tfcm:tfc_overworld`をTFC biome registryから生成し、`tfcm:geode_blocks`には6 block種すべてを含めてpickaxe採掘tagへ接続する。
- `GeodeDataProvider`がmodel、blockstate、loot、configured/placed feature、biome modifierを`src/generated/resources`へ生成する。変更後は`./gradlew runData`、`./gradlew classes build runGameTestServer`、`node tests/e2e/geodes.mjs`で検証する。

## M11 YAML worldgen

- Common Configの`enableCustomVeinGeneration`（既定値`true`）が有効な場合、`config/tfcm/overworld.yaml`、`nether.yaml`、`end.yaml`を正規パスとして読み込む。旧パス・旧構文は扱わない。
- 起動時に、存在しないファイルだけを同梱の`src/main/resources/tfcm/worldgen/*.yaml`からコピーし、既存ファイルは上書きしない。同梱Overworldは旧実装の鉱脈45件（FirmaLife必須のため警告なし）とQuartz・Amethystの標準晶洞2種、Nether/Endは空定義とする。既定で鉱脈がある独自鉱石はBauxite、Galena、Uraniniteだけで、他の独自鉱石は既定では生成しない。
- 各YAMLは`veins`と`geodes`の配列を持つ。Veinは`id`、`type`、`ymin`、`ymax`、`blocks`が必須で、`type`は`tfc:cluster_vein`、`tfc:disc_vein`、`tfc:kaolin_disc_vein`、`tfc:pipe_vein`のいずれかとする。`blocks`は`block`と省略時1の正有限`weight`を持ち、`rocks`はOverworldで必須、Nether/Endでは省略時にそれぞれ`minecraft:netherrack`/`minecraft:end_stone`を使う。
- Veinの既定値は`rarity=1`、`density=1`、`size=1`、`height=1`、`radius=1`、`min_skew=max_skew=min_slant=max_slant=0`、`sign=0`、`project=false`、`project_offset=false`、`near_lava=false`。`tier`は品位名から正整数weightへのmapで、`{rock}`と`{tier}`を展開し、最終weightはblock weight×（tier weight÷全tier weightの合計）とする。`seed`指定を優先し、未指定時は`random_name`（既定は`id`）のMinecraft hash seedの上下64 bitをXORした値を使う。
- `indicator`は`block`が必須で、`rarity`は0を許容し、既定値は`rarity=1`、`depth=0`、`underground_rarity=1`、`underground_count=0`。Veinの`ymin`/`ymax`は必須で、type別の`density`、`size`、`height`、`radius`、`min_skew`、`max_skew`、`min_slant`、`max_slant`、`sign`と投影・溶岩条件をTFC configへ渡す。
- Geodeは`id`、`ymin`、`ymax`、`outer`、`middle`、`inner`、`filling`、`inner_placements`を持ち、`type`は省略時を含め`minecraft:geode`、`rarity`は省略時1とする。`inner`、`filling`、`inner_placements`は`{block, weight}`配列で、`outer`と`middle`は単一blockを指定する。
- Overworldに有効なYAML鉱脈があればTFCの鉱石鉱脈だけを置換し、なければTFC鉱脈を維持する。既存のGravel・Dike等は維持する。標準TFCM晶洞は除外してYAML晶洞だけを追加する。
- 置換対象は`tfc:vein/`と`firmalife:vein/`配下のplaced featureのうち`vein/gravel`、`vein/kaolin_disc`、`*_dike`以外とする。`GeodeDataProvider`がmodifier入口の`custom_worldgen.json`を生成する。
- Nether・Endは各YAMLに明示された鉱脈・晶洞だけを追加し、空設定では追加しない。未登録block、不正type・数値、重複IDは警告してエントリ単位で除外し、重複は先頭を採用する。
- JEI（任意）の`tfcm:ore_vein`カテゴリに、`enableCustomVeinGeneration`が有効なサーバーのYAML鉱脈を、`tfcm:geode`カテゴリにYAML晶洞を表示する。値は`CustomWorldgenBiomeModifier`がサーバー起動時に読んだ定義を使い（YAMLの再読込はしない）、`OnDatapackSyncEvent`で`tfcm:ore_veins`ペイロード（鉱脈と晶洞の2リスト）として送る。無効時は両方とも空リストを送る。
- 1鉱脈は母岩（入力）、`{tier}`/`blocks`展開後の各entry（出力、母岩と同じ順で揃えて同期cycle表示）、indicator（出力）で構成する。割合はentry weight÷全weight。itemのないblockは表示から除外し、割合の分母には残す。ただしitemのないindicator（品位なし地表sample等）は、サーバーが読み込んだそのblockのloot tableの最初のitemで表示する。見出しは各entryの先頭blockの`<translation key>.prospected`（無ければblock名）を重複なく`, `で連結した鉱石名とし、IDは表示しない。情報欄はディメンション、type、Y範囲、rarity、density、typeが読むshape値（cluster=size、disc/kaolin=size・height、pipe=height・radius）とする。indicator tooltipはTFC `VeinFeature`どおり地表`1/rarity`（0は無し）と`depth`、地下`underground_count`×`1/underground_rarity`。鉱石出力は9個までを1行に19 px間隔で並べ、scrollしない。indicatorのスロットを表示する場合のみ、右に「: Indicator」を「Spawn in:」と同じ書式で表示する。
- 1晶洞は`inner_placements`のうちblock IDのpathが`cluster`で終わるblock（Budは除く）だけを重複なく出力として最大9個まで1行に19 px間隔で並べ、Clusterが無い晶洞は表示しない。見出しは各Clusterの`<translation key>.mineral`（無ければblock名）を重複なく連結した鉱物名（TFCMの3種とVanilla Amethyst Clusterに定義）、情報欄はディメンション、Y範囲、rarityとする。
- M11 GameTestは3ディメンション分離、rock/tier template・weight・indicatorのTFC config展開、無効入力と空設定fallback、JEI表示データの母岩対応・割合・ペイロード往復・無効時の空送信、晶洞表示データのCluster抽出・Clusterの無い晶洞の除外・ペイロード往復を検証する。

## M12 content toggles

- Common Configの`disabledMetals`は`Metal`の全ID、`disabledOres`は`Ore`、`ProcessingSeries`、`TfcOre`（地表sampleのみの4種を含む）のIDを受け付ける。指定可能な全IDは設定ファイルのコメントへ自動出力する。
- `disabledMetals`の既定値は`desh`、`ostrum`、`calorite`、`etrium`、`refined_obsidian`、`refined_glowstone`、`draconium`、`awakened_draconium`。既存の設定値は上書きしない。
- 未知名は無視する。設定はレジストリ登録前に読み込み、変更反映にはゲーム再起動が必要。
- 登録対象と生成データには`tfcm:metal_enabled`、`tfcm:ore_enabled`のload conditionを適用し、集合tagでは任意entryを用いる。参照元のloot poolや合金入力は該当entryだけを無効化する。
- `runGameTestServerContentConfig`でLead、Galena、未知名を検証し、続く`runGameTestServerFreshConfig`で新規設定のコメントと既定値を検証する。

## Harness runtime

- 設定は `.harness-config.json`。ローカル生成物はGit管理外の `.harness-state/runtime/` に置く。
- MC Pilot `0.20.2` は `pilot/node_modules/.bin/mct`。`MCT_HOME` と `MCT_CACHE_DIR` はそれぞれruntime内の `mct-home` と `mct-cache` を指定する。
- Java 21、Minecraft `1.21.1`、NeoForge `21.1.265` をserver/client双方で使用する。
- serverは `server/`、接続先は `127.0.0.1:25583`、検証worldは `harness-world`。harnessは起動時にこのworldを作り直す。
- client名は `tfcm-a`、offline accountは `tfcm_a`。作成時のWebSocket portは `25584`。harness起動時には空きportへ割り当て直される。
- server/client双方にTFC `4.2.12` とPatchouli `1.21.1-93-NEOFORGE` を配置する。M16の通常`build`はharness専用の`-e2e` classifier jarも生成し、Precision Prospecting `2.1`、FirmaLife `3.0.15`、JEI `19.32.0.358`をnested runtime modとして収録する。Maven publicationはclassifierを含まず、通常jarの任意依存性を維持する。E2Eのserver/client launcherは起動前にM16の変更済み`precision-prospecting.toml`を各runtimeへ配置する。
- `node .harness/dist/cli/main.js doctor` と `validate` で構成を確認する。`plan` はClaude CLIへ仕様を送って計画を生成し、仕様・plan・progressをローカルGitへcommitする。
- runtime準備だけではTFCMの受入条件を検証したことにならない。Modの実装・build・GameTest・E2Eは後続の開発工程で行う。

## M13 content audit and assets

- GameTest `TFCMAssetIntegrityGameTests` audits registered resources, tags, heat and size, and metal sprite dimensions. Its JUnit cases are registered in `tests/acceptance.json`.
- Equipment and Excavator models inherit TFC parent geometry. Their texture overrides must use texture keys from the actual TFC 4.2.12 parent models; armor uses the `tfcm` armor layer namespace. Mining Hammer and Quarry Hammer use dedicated item and head textures. The hammer tools belong to `c:tools/mining_tool`.
- Licence: `LICENCE` separates textures and models, which keep the licence of their source work, from everything else, which is MIT. Processing uses original shapes and TFC Native Copper and Graphite Powder bases, colored from mineral-only ore overlays.
- `tools/textures/reference/sources.txt` indexes direct asset references, imports and retained shapes, including recolors. Omit palette-only references and wholly original artwork. `ja_jp` translates every name except the mod name, using TFC’s own Japanese terminology.
- Run `./gradlew runData`, `./gradlew classes build runGameTestServer`, then `node tests/e2e/asset-integrity.mjs` with the client harness running.

## M14 integrated verification

- `TFCMProcessingGameTests.everySeriesCompletesFiveProcessingSteps` verifies every enabled series against right-click crushing on hardened stone, one-ore consumption and Rocky Chunk output, both Sluice inputs and independent loot pools, Quern output, and appropriate heating. `pelletCompactingPreservesAmounts` checks Create compacting inputs and output, recipe availability, and the removal of compression and unpacking crafts. The FirmaLife GameTest run includes Chromite; the TFC-only run excludes it. The test also checks Native Naquadah, Mithril Matrix, and Dirty Pile absence.
- Verify static resources by parsing all JSON under `src/main/resources` and `src/generated/resources`, comparing the 42 metal IDs and forms and 37 processing series against `PROJECT.md`, and checking generated Quern and Sluice resources. Run `./gradlew runData` and inspect the generated resource diff for determinism.
- Run `./gradlew classes build runGameTestServer`, followed by the FirmaLife GameTest task, dedicated server and client startup, TFC equipment interactions, three-dimension generation with sample YAML, and client E2E in both configurations. The F-029 entries in `tests/acceptance.json` identify the GameTest evidence.
- Verification status: JSON parsing, 33-metal model/recipe coverage, and 35-series processing resource coverage passed by direct inspection. `./gradlew --offline --no-daemon runData compileGameTestJava` passed. GameTests passed with TFC/Patchouli (79 cases), FirmaLife 3.0.15 added (79 cases), and a fresh Common Config (1 case); the fresh config lists exactly 33 accepted metal IDs. The processed resources contain no removed-metal assets, and all 1,371 retained metal/processing PNGs match texture regeneration. The Hot or Not and disabled-content runs, client E2E, manual TFC equipment use, and three-dimension sample-YAML verification were not rerun for this change.
- Open Questions: None. No new gameplay values were introduced for M14.

## M15 Survivor's Butchery

- Optional integration targets Survivor's Butchery `2.0.8-beta` (`survivorsbutchercraft`, CurseForge file `9480854`, CC-BY-NC-SA-4.0) with Butchercraft `2.6.5` (file `7777338`) for Minecraft 1.21.1. TFCM loads after it on both sides and never references its classes unless the mod is present.
- TFCM registers `tfcm:metal/<part>/<metal>` for `butcher_knife`, `butcher_knife_head`, `skinning_knife`, `skinning_knife_head`, `bonesaw`, `bonesaw_head`, `gut_knife`, and `gut_knife_head` across Invar, Titanium, Netherite, and Tungsten Steel. The original nine TFC-metal items remain in the `survivorsbutchercraft` namespace.
- The public item implementations are Butchercraft's `ButcherKnifeItem`, vanilla `SwordItem` and `AxeItem`, and TFC `ToolItem`, matching Survivor's factories. Heads are plain items. All four heads use `punch_last`, `hit_second_last`, `upset_third_last`, their metal tier, and `apply_bonus`.
- The exact original assembly IDs `survivorsbutchercraft:crafting/metal/<tool>/<metal>` are intentionally overridden for Copper, Bismuth Bronze, Black Bronze, Bronze, Wrought Iron, Steel, Black Steel, Blue Steel, and Red Steel. All 52 finished tools use the M05 Knife or Saw component layout and `tfc:copy_forging_bonus`; the old head-and-stick layout is not retained.
- Process recognition uses `survivorsbutchercraft:butchering_tools`, `survivorsbutchercraft:skinning_tools`, `survivorsbutchercraft:beheading_tools`, and `survivorsbutchercraft:gutting_tools`. The optional compatibility hook extends the mod's existing dedicated-tool and HUD/JEI tables without changing yield, Fortune, durability, or carcass code.
- `ButcheryDataProvider` generates anvil, assembly, heating, item heat/size, model, and tag data. Each TFCM-metal file uses both `neoforge:mod_loaded` and `tfcm:metal_enabled`; collection tags use optional entries. Textures use the dedicated Butchercraft 2.6.5 finished-tool sprites and Survivor's Butchery 2.0.8-beta Wrought Iron head sprites as recoloring references (CC-BY-NC-SA-4.0); preserve the original handles and apply the existing metal L palette correction. Finished tools use `minecraft:item/handheld` as in the original models.
- Verification uses the standard no-mod run, `runGameTestServerSurvivorsButchery`, and `runGameTestServerSurvivorsButcheryDisabled`. JUnit reports are written under `gametest`, `gametest-survivorsbutchery`, and `gametest-survivorsbutchery-disabled`; the last run loads `disabledMetals=["titanium"]`. The six M15 tests passed in all three environments, `runData`, `classes`, `build`, texture regeneration checks, and E2E syntax checks passed. The full inherited GameTest chain still reports the pre-existing M11 Japanese translation failure for `tfcm.jei.ore_vein.y`; no M15 test failed. The client E2E scenario was not executed in this worktree.

## M16 Prospector's Drill

- Precision Prospecting dependency is removed. TFCM implements a standalone `ProspectorDrillItem` equivalent to Precision Prospecting's Prospector's Drill across all 13 `EquipmentMetal` values (TFC's 9 tool metals plus Invar, Titanium, Netherite, and Tungsten Steel), registered as `tfcm:metal/prospector_drill/<metal>` and `tfcm:metal/prospector_drill_head/<metal>`, along with `tfcm:ceramic/unfired_prospector_drill_head_mold` and `tfcm:ceramic/prospector_drill_head_mold` (400 mB).
- Default scan parameters in `TFCMConfig` match Prospector's Drill: `prospectorDrillPrimaryRadius = 3`, `prospectorDrillSecondaryRadius = 12`, `prospectorDrillDisplacement = 10`, cooldown `30` ticks, false-negative chance `0.3 - clamp(tier, 0, 5) * 0.06` (0% at Tier 5+), scanning `tfc:prospectable` and posting `ProspectedEvent` / `ProspectedPacket`.
- `OreProspecting.registerRepresentatives()` runs unconditionally in `FMLCommonSetupEvent` so all grades and host variants of TFCM ores, TFC dimension variants, and FirmaLife Chromite aggregate by ore series for both TFC's Propick and TFCM's Prospector's Drill.
- Drill heads are forged from same-metal Tuyere (`punch_last`, `hit_any`, `hit_any`, metal tier, `apply_bonus: true`) or cast for Copper, Bismuth Bronze, Black Bronze, and Bronze using the 400 mB mold. All 13 finished drills use the M05 Propick component assembly layout with `tfc:copy_forging_bonus` and remelt to 400 mB with `use_durability`.
- Legacy `tfcm:prospecting/*` shim tags are removed; cross-cutting equipment and mold tags (`tfc:unfired_molds`, `tfc:fired_molds`, `c:tools`, `tfc:tools/<metal>`, `tfc:metal_item/<metal>`, `tfc:usable_on_tool_rack`) are centralized in `EquipmentDataProvider`.
- Textures retain the Precision Prospecting 2.1 EUPL-1.2 sprites for TFC's 9 metals and ceramic molds, and regenerate Invar, Titanium, Netherite, and Tungsten Steel via `tools/textures/regenerate.py --check`. Verification runs in `runGameTestServer` via `TFCMProspectingGameTests`, with disabled-metal drill cleanup verified by M12 `TFCMContentConfigGameTests`.

## M17 Scraping Knives

- Standalone metal Scraping Knives equivalent to TFC Scraping Knives (1.21.1, MIT) are implemented across all 13 `EquipmentMetal` values as `tfcm:metal/scraping_knife/<metal>` and `tfcm:metal/scraping_knife_blade/<metal>`. No ceramic molds or casting recipes are registered.
- Scraping modes are tiered and tagged under `tfcm:scraping/{line,quarter,half,full}`: `LINE` (tier ≤ 2, 1×4), `QUARTER` (tier 3, 2×2), `HALF` (tier 4–5, 2×4), `FULL` (tier ≥ 6, 4×4). Each successful scrape costs 4 durability; waxed blocks and already-scraped areas consume no durability.
- Blades forge from `#c:sheets/<metal>` (`hit_last`, `draw_second_last`, `draw_third_last`, metal tier, `apply_bonus: true`). Finished knives assemble via `NGN`/`HXH` for every tier (N = leather string at tier ≤ 2, rivets at tier ≥ 3; G = glue) with `tfc:copy_forging_bonus` and remelt to 200 mB (`use_durability` on finished tool, Wrought Iron → `tfc:metal/cast_iron`).
- `ScrapingKnifeDataProvider` generates recipes, heat/size (`large`/`medium`), models, `c:tools/scraping_knife`, and `tfcm:scraping/*` tags; cross-cutting tags (`c:tools`, `tfc:sharp_tools`, `tfc:usable_on_tool_rack`, `tfc:tools/<metal>`, `tfc:metal_item/<metal>`) are centralized in `EquipmentDataProvider`. Scraping knives are intentionally excluded from `c:tools/knife`.
- All 26 textures are generated via OKLab palette transfer in `tools/textures/regenerate.py` using MIT-licensed TFC Scraping Knives reference sprites (`tools/textures/reference/tfcscraping/`) and TFC 4.2.12 `knife`/`knife_blade` lightness references. Verification runs in `TFCMScrapingKnifeGameTests`, `TFCMAssetIntegrityGameTests`, and M12 `TFCMContentConfigGameTests`.

## Texture regeneration (L)

- `python3 tools/textures/regenerate.py` stages all metal/processing PNGs in `.tmp/texture-L/generated/`; `--apply` installs and `--check` verifies them. Texture-only work needs no Gradle invocation. Add only production scripts and needed original PNGs under `tools/textures/reference/` (asset index: `sources.txt`); trials/reports stay in `.tmp/`. Do not add hash lookup tables, per-output recipe dumps, input archives or duplicate reference images.
- Choose the TFC reference by material category, brightness and surface pattern (`METAL_BASES` in the script). Apply the original ingot palette with its OKLab lightness interval fitted to the corresponding TFC form; preserve hue/chroma except for sRGB gamut fitting. Andesite Alloy uses Wrought Iron. Compressed Iron, Ferroboron, and Awakened Draconium retain their original palette ranges because TFC normalization washes out their dark or high-chroma appearance; keep their geometry bases. Naquadah and Neutronium retain their original palette ranges for their near-black appearance; keep Naquadah's Black Steel geometry.
- Crossguards and pommels use the TFC Metal Tools shade layout and the finished ingot palette sampled at `FITTING_SHADES` in `tools/textures/regenerate.py`. Preserve the original alpha except for the two outer corners at (5, 3) and (12, 10) in the Red Steel crossguard shape shared with Netherite and Tungsten Steel. Coordinates start at zero in the top left.
- Mining Hammer/Quarry Hammer and their heads use the project reference PNGs (`tools/textures/reference/project/`) as geometry for all 13 metals and are recolored with the same full TFC ingot lightness ramp as other TFC-style metal items of that metal, preserving the wooden handles. Excavator and its head keep the project reference geometry and blend their original coloring (the reference PNG for TFC metals, the TFC Shovel lightness range for the added metals) halfway in RGB with that full TFC ingot ramp, preserving the wooden handles. The Mining Hammer uses the same 9×9 head in the assembled tool and standalone item, with a silhouette symmetric across both diagonals. Quarry Hammer and its 11×11 head retain their geometry and eight shade positions. These rules apply to every regeneration. Preserve armor/shield/projectile UV layouts, wooden handles, bindings and fixed rock pixels. Equipment geometry is independent of the lightness reference: Invar uses Wrought Iron, Titanium uses Steel, and Netherite/Tungsten Steel use Red Steel (including tool heads, Crossguard/Pommel and Tongs). Keep Knife/Javelin sprites in their original TFC orientation; their model parents already supply the intended transforms. Decode the original TFC Shears PNGs by ignoring only a bad optional iCCP checksum in memory; retain their brown grips. Fishing Rod masks must compare rods with the same grip type (Red/Blue Steel have black grips).
- Weak Tungsten Steel uses the TFC Weak Steel ingot and smooth shapes with `metal_palette/weak_tungsten_steel.png`. The swatch averages each corresponding Black Steel and Tungsten ingot shade in sRGB, rounding half up. Insert a midpoint between the third and fourth shades to obtain eight colors. Preserve this range. The fluid and bucket tint use shade six (`0xFF4C575D`).
- Edit the 11 metal part shapes and Rod in `tools/textures/reference/project/tfcm/textures/item/metal/<form>.png` using the seven shades of `tfc/ingot/copper.png` except for Ring and Wire. Use the five Ring or thirteen Wire shades from `moreitems/<form>_palette/copper.png` for those two shapes. Keep each shade’s index even when a shape skips tones. Fit the metal’s Ingot palette to the chosen base metal’s Ingot range or the corresponding Ring/Wire range, preserving the exceptions above. Rod textures follow the original item namespace (`tfc`, `firmalife` or `tfcm`). All other parts use `tfcm`.
- All 42 processing series use mineral-only transparent block-ore-overlay palettes. Gray is not a rock-removal criterion. Use the shipped normal-grade overlays for TFCM ores and the reference overlays for TFC and FirmaLife. Edit the Chunks, Dirty Dust and Pellet bases under `tools/textures/reference/project/tfcm/textures/item/ore_processing/` with the ten shades of `tfc/powder/graphite.png`. Dirty Dust uses six additional stone pixels tinted with 24% mineral color. Keep the shared rock overlay and native TFC powders; do not introduce Dirty Pile. Generation verifies coverage, dimensions, alpha/fixed pixels, palette ranges. Build/GameTest/client rendering are separate checks.
- Area-tool wood uses the complete shared Wrought Iron/Steel Hammer palette; intersecting all area-tool silhouettes drops a wood highlight absent from some variants. For Steel/Black Steel armor, preserve the original brown leather in completed icons and worn layers; Black Bronze boots retain their cream bindings and brown footwear. Detect these materials in the original style, before recoloring, and exclude them from the metal lightness range. Do not classify arbitrary warm-colored metal as leather. Generate all four equipped horse-armor textures at `tfcm/textures/entity/horse/armor/horse_armor_<metal>.png`, as resolved by Minecraft AnimalArmorItem from the armor material ID; preserve the shared original saddle/cloth pixels.

- Desh、Ostrum、Calorite、EtriumはAd Astra 1.21.1のIngotから抽出したRGB色見本を使用する。Desh、Ostrum、Caloriteの鉱石ブロック用overlayと原石itemのPNGは手動管理し、再生成しない。加工品の色は手動管理の鉱石ブロック用overlay `src/main/resources/assets/tfcm/textures/block/ore/normal_<ore>.png` から採る。Etriumは金属素材として登録する。

- NuclearCraft: Neoteric 1.3.14のIngotをFerroboron、Tough Alloy、Zircaloy、HSLA Steel、Super Alloy、Neutronium、Extreme Alloy、Hard Carbonの色見本とする。Extreme Alloyは `extreme.png`、Hard Carbonは `hard_carbon.png` を使う。NeutroniumはBlack Steel形状と原色の明度を使い、17アイテム形状、メッキブロック、TFC Smoothを4フレーム・各2 tickでアニメーションさせる。Nuggetはフレームごとに回転する。
