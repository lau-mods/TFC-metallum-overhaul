# TFCM 開発ガイド

## 仕様と実装状態

- 新規実装の要求仕様は `PROJECT.md`。JavaコードとGradle設定にはM01の対応環境・依存関係基盤を実装済みであり、後続機能の実装済みを意味しない。
- GradleはNeoForge `21.1.265`、Mod IDは `tfcm`、基本パッケージは `net.claustra01.tfcm` を使用する。
- Minecraftは `[1.21.1]` に限定する。TFC `[4.2.12,)` とPatchouli `[1.21.1-93-NEOFORGE,)` は必須、FirmaLife `[3.0.15,)` は任意で、すべてTFCMより先に読み込む。鉱石粉砕にはLychee `[6.7.4+neoforge,)` が必須で、Lycheeが要求するKiwiも実行環境に含める。

## M01 verification

- `gameTest` source setを使用し、`runGameTestServer` はTFC・Patchouli・Lychee・Kiwiを使い、続けて`runGameTestServerFirmaLife` はFirmaLife 3.0.15を追加して実行する。
- 各runは`tfcm.gametest.report`と`tfcm.gametest.structures`を設定する。JUnit XMLはそれぞれ`build/test-results/gametest/`と`build/test-results/gametest-firmalife/`に出力する。
- `./gradlew classes build runGameTestServer`でcompile、build、両GameTest環境を検証する。`tests/e2e/foundation-boot.mjs`は必須Modを導入した専用サーバーとclient `tfcm-a`の接続を検証する。

## M02 metals

- 54金属の通常item IDは`tfcm:metal/<form>/<metal>`、block IDは`tfcm:metal/block/<metal>`、slab/stairsはblock ID末尾に`_slab`/`_stairs`を付ける。溶融流体は`tfcm:metal/<metal>`、bucketは`tfcm:bucket/metal/<metal>`を使用する。
- 高炭素中間素材は`tfcm:metal/ingot/high_carbon_tungsten_steel`、独立流体は`tfcm:molten_andesite`とする。金属別データには`tfcm:metal_enabled` load conditionを付ける。
- `MetalDataProvider`がcasting、anvil、welding、heating、alloy、fluid/item heat、item size、common item/block/fluid tag、採掘tag、block lootを`src/generated/resources`へ生成する。変更後は`./gradlew runData`で生成物を同期する。
- Double IngotとDouble SheetのWelding tierはTFCと同じく金属tierの1つ下（最小0）とし、同金属の金床を作る前に製作できるようにする。Metal Block、Slab、Stairsの表示名はTFCと同じ`<Metal> Plated Block/Slab/Stairs`とする。
- 合金の範囲はConstantan、Electrumが各40–60%、InvarがWrought Iron 60–70%とNickel 30–40%、Osmiridiumが60–80%と20–40%、SolderがAntimony 40–60%とBismuth・Tin各20–40%、Andesite Alloyが89–91%と9–11%とする。
- Metal BlockはTFCと同じくHammer損耗、Sheet 4個、`#minecraft:planks`から8個、Slabは3個から6個、Stairsは6個から8個を作る。High Carbon Tungsten SteelはTungsten IngotとBlack Steel Ingotのtier 6 Welding、Netherite IngotはNetherite ScrapとBlack Steel Ingotのtier 6 Weldingでも作り、Netherite ScrapにはNetherite Ingotと同じheatを定義する。
- M02のGameTestは登録参照、仕様値とheat、鋳造、金床・溶接、合金、Andesite Alloyを検証する。`./gradlew classes build runGameTestServer`でTFC単独とFirmaLife追加の両runを実行する。

- Manganese、Molybdenum、Neodymium、Vanadium、Hastelloy、High Speed Steelと既存のCobalt、Magnesium、Osmium、Platinum、Thorium、Titanium、Tungsten、Zirconiumのアイテム・ブロック・溶融流体のパレットはIG 0.9.1-b5526のIngotから採る。合金2種の比率はPROJECT.mdに従う。

## M03 metal forms

- 54金属すべてに`foil`、`gear`、`heavy_sheet`、`nail`、`ring`、`rivet`、`screw`、`stamen`、`wire`、`plate`、`nugget`、`dust`を常設し、IDは`tfcm:metal/<form>/<metal>`とする。
- FoilはSheet 1→2、GearはDouble Sheet 1→1、Nail/Rivet/ScrewはStamen 1→5、RingはStamen 1→2、Stamen/WireはRod 1→2、PlateはIngot 1→1を金属tierのAnvilで作る。Heavy SheetはDouble Sheet 1とSheet 1→1のWeldingだけで作る。
- Gearは`punch_last,hit_second_last,upset_third_last`、Nailは`punch_last,hit_not_last,bend_not_last`、Ringは`hit_last,draw_second_last,draw_third_last`、Rivetは`draw_not_last,bend_any,hit_any`、Screwは`hit_any,hit_any,draw_last`、Stamenは`bend_last,draw_second_last,draw_third_last`、それ以外のAnvil形状はTFC Sheet/Rodと同じ`hit_last,hit_second_last,hit_third_last`を使用する。TFC 4.2.12本体には拡張形状とPlateの同名レシピはないため、拡張形状の数値・操作列はTFC本体からは照合できない。
- Nuggetは金属tierのAnvilで`#c:rods/<metal>` 1本から5個を作る。最後の3手は打撃（`hit_last,hit_second_last,hit_third_last`）とする。Ingotとの相互クラフトは廃止し、Ingotに戻すには1個10 mBで溶解して100 mBを再成形する。DustはIngot 1→Dust 1のTFC Quern加工で、Create導入時はMillstone（200 tick）、IE導入時はCrusher（3,000 FE）でも同じ加工ができる。IEのArc Furnaceは`#c:dusts/<metal>` 1個を同金属のIngot 1個へ戻す（添加物なし、100 tick、51,200 FE）。CrusherとArc FurnaceはIE本体に同じ加工がある場合は同一IDを置換し、金属無効時は共通タグ経由の加工を残す。Nuggetの画像は元の横向きの輪郭を時計回りに90度回転し、Vanilla Gold Nuggetと同じ向きにする。PlateとDustの溶融量は各100 mB。Dustは鉱石Powderと別アイテム・別タグにする。
- 金属別common item tagは`c:<form>s/<metal>`（Heavy Sheetは`c:heavy_sheets/<metal>`）を用い、集合タグ`c:<form>s`にも含める。各形状のHeating、item heat、size/weight、翻訳、modelとtextureを生成・登録する。
- TFC More Items・TFC Metal Tools相当として、SheetとRodを持つTFC 4.2.12の19金属（`TfcMetal`: Bismuth、Bismuth Bronze、Black Bronze、Black Steel、Blue Steel、Brass、Bronze、Cast Iron、Copper、Gold、Nickel、Red Steel、Rose Gold、Silver、Steel、Sterling Silver、Tin、Wrought Iron、Zinc）にもF-004・F-005の12形状を`tfcm:metal/<form>/<metal>`で常設する。加工規則、個数、溶融量、size/weightは上記の同形状と同じとし、Anvil・Welding tierはTFC本体の同金属Rod/Sheetレシピに合わせる（TFCがtierを持たない金属は省略）。熱特性はTFCの同金属Ingot item heatとfluid heat、溶融先は`tfc:metal/<metal>`。`c:<form>s/<metal>`と集合タグへ含め、textureはTFC More Itemsの同金属形状へ同金属IngotパレットをL補正して適用する。専用形状のPlate・Nugget・Dustは既存の輪郭を維持する。
- FirmaLife 3.0.15のChromium、Stainless Steel（`TfcMetal`内）はFirmaLife導入時だけ上記12形状を登録する。tierは4、溶融先は`firmalife:metal/<metal>`、熱特性はFirmaLifeの値で、recipeには`neoforge:mod_loaded`条件を付ける。TFCのitem heat/sizeとtagは読込条件を見ないため、heat/sizeは`c:<form>s/<metal>`経由、tagは任意entryとする。textureはFirmaLifeのIngotパレットをSteel系の明度幅へL補正して適用する。専用形状のPlate・Nugget・Dustは既存の輪郭を維持する。
- `./gradlew runData`で生成物を同期し、`./gradlew classes build runGameTestServer`でTFC単独とFirmaLife追加の両GameTest runを検証する。M03 GameTestは9拡張形状の登録・加工・熱、Plate、Nugget、Dust、54金属への適用を確認する。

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
- 工具組立にはF-006のHandle、Binding、Tool Riveting由来のCrossguard/Pommelと、F-004のRing・Rivet・Wireを使用する。Crossguard/Pommelは専用アートが確定するまで中立な小金属部品モデルを用いる。
- Tong PartとTongsは`tfchotornot`導入時だけ登録し、Tongsは同Modの公開`TongsItem`を使用する。`tfchotornot:tongs`へ統合するが`insulating`には追加せず、独自の耐熱倍率や保持効果を付けない。
- Heavy SheetのWelding tierはDouble Sheetと同じ金属tierの1つ下とする。TFC More Itemsの一律tier 1は採らない。形状のAnvil tierと熱特性はF-002、TFCの同金属Sheet/Rodレシピと量比例の計算を正とし、参照元の値へ揃えない。Crossguard 25 mBとPommel 24 mBの熱容量も同じ計算とする。
- Fishing RodはTFCと同じ` S/ SL/SXL`（X=Fish Hook）で組み立てる。
- `TfcToolAssemblyDataProvider`はTFC Metal Tools 1.0.7の組立をTFCの工具金属9種へ適用する。13工具の完成品はTFCの同一ID `tfc:crafting/metal/<tool>/<metal>`を置換し、tier 2以下は`NX/HG`、tier 3以上は` NX/GHR/RL `を基本にする。CopperのPickaxe/Propickは`NX/HN`（`#c:string/plant`）、Sawは`GX/HG`（`#c:string`）の紐組立とする。工具ごとの例外は同classの表を正本とし、Headの鍛造bonusは`input_row`/`input_column`で引き継ぐ。Shearsは`tfcm:crafting/metal/shears/<metal>`を追加し、TFCのWeldingも残す。
- 9金属のCrossguardはRod 1→2のAnvil（`bend_last,draw_second_last,draw_third_last`、bonusあり）、PommelはRing 2個のtier 1 Weldingで作り、溶融量は25/24 mBとする。textureはTFC Metal Toolsの各金属の画像をそのまま使う（金属ごとに輪郭が異なる）。
- 4金属の金床はTFCと同じく`noOcclusion`、`SoundType.ANVIL`、`strength(10, 10)`、blockstateの回転は`north=90,east=180,south=270,west=0`とする。tierは`3/5/6/7`。同金属のDouble Ingot 7個で製作し、Heatingで同金属1400 mBへ戻す。TFC Anvil block entityと`tfc:anvils`、pickaxe採掘tagへ統合する。
- `tfc:blast_furnace_tuyeres`、`tfc:trip_hammers`、`tfc:holds_large_fishing_bait`、`tfc:anvils`（item）、`tfc:tools/<metal>`、`tfc:metal_item/<metal>`へ該当品を追加する。`tfc:sheets`、`tfc:double_sheets`、`tfc:double_ingots`は旧TFCMの別名で`c:`の同名tagを含む。Anvil recipeの鍛造bonus指定はTFC 4.2.12のcodecどおり`apply_bonus`であり、`apply_forging_bonus`ではない。
- `EquipmentDataProvider`が装備のAnvil/Welding/Crafting/Heating、item heat・size、tool/tag、model、金床のrecipe・loot・blockstateを`src/generated/resources`へ生成する。変更後は`./gradlew runData`、`./gradlew classes build runGameTestServer`、`node tests/e2e/equipment-anvils.mjs`で検証する。

## M06 ores and gems

- 独自鉱石は品位あり18種と品位なし7種を`Ore`で定義する。各TFC母岩、Netherrack、End Stone版は`tfcm:ore/<ore item name>/<host>`、Small Oreと地表sampleは`tfcm:ore/small_<ore>`を使用する。
- TFCの12×3品位鉱石と17品位なし鉱石にはNetherrack・End Stone版を追加し、元のTFC鉱石itemをdropする。FirmaLife Chromite 3品位×2版はFirmaLife導入時だけ登録し、生成データはmod-loaded conditionを付ける。
- Nether鉱石は硬度3・耐爆10、End鉱石は硬度3・耐爆9、TFC母岩版はTFCの母岩category hardnessを使用する。全鉱石blockを`c:ores`、`minecraft:mineable/pickaxe`、`tfc:prospectable`、`tfc:mineable/propick`へ追加する。探鉱表示は標準block translation key末尾の`.prospected`を使用する。
- 鉱石blockの英語名はTFCと同じ`<Grade> <Host> <Ore>`（品位なしは`<Host> <Ore>`）、`.prospected`は品位と母岩を含まない鉱石名とする。Desh、Ostrum、Caloriteの表示名は`Raw Desh`、`Raw Ostrum`、`Raw Calorite`とし、既存の`<Host> <Ore>`・`Small <Ore>`・`.prospected`規則をそのまま適用する。ja_jpは`デッシュの原石`等、ru_ruは`Необработанный деш`等を用いる。
- Small OreのitemはTFCと同じく`tfcm:item/ore/small_<ore>`を貼った平面modelとし、地表の立体modelはblockだけに使う。地表modelはparentを持たず`IndicatorModels`が晶癖別の形状で全elementを生成し、textureはTFCと同じく品位ありが`tfcm:item/ore/normal_<ore>`、品位なしがraw itemとする。各面のUVは生成時にtextureを読み、面と同寸の不透明矩形（輪郭を除く内部画素を優先）から決定的に選び、透明画素を使わない。形状割当はNuggets A=Native Platinum・Native Osmium、Nuggets B=Native Iridium・Native Naquadah、Chunk A=Mithril Matrix・Magnesite・Cinnabar、Chunk B=Uraninite・Lapis Lazuli・Cryolite、Blades A=Rutile・Stibnite・Pyrolusite、Blades B=Wolframite、Cubes A=Galena・Pyrite・Sylvite、Cubes B=Fluorite・Carobbiite・Thorianite、Cubes C=Halite・Cobaltite、Crystals A=Quartz・Rose Quartz、Crystals B=Amethyst・Nether Quartz、Crystals C=Spodumene・Monazite・Zircon・Emerald・Topaz、Gem A=Diamond、Gem B=Ruby・Sapphire、Pebbles=Bauxite・Opal、Crust A=Saltpeter・Sulfur・Borax、Crust B=Gypsum、Lumps A=Bituminous Coal・Graphite、Lumps B=Ligniteとし、座標は同classの表を正本とする。DeshはNuggets A、OstrumはCubes A、CaloriteはBlades Aを用いる。当たり判定はTFC `GroundcoverBlock.looseOre`のまま変えない。
- 品位なし鉱石の地表sampleは`tfcm:ore/small_<ore>`のblockだけを登録し、BlockItemを作らない。対象はFluorite、Quartz、Rose Quartz、Carobbiite、`TfcOre.UNGRADED`の17種、Bituminous Coal、Halite、Lignite、Nether Quartz、Desh、Ostrum、Caloriteの計28種で、壊すと元のraw item（Nether Quartzは`minecraft:quartz`）を落とす。
- 鉱石itemを`tfc:metal_ores`、`tfc:ore_pieces`、`tfc:small_ore_pieces`、`c:ores`、`c:ores/<ore>`、`c:ores/<ore>/<grade>`、`c:ores/<metal>/<grade>`へ追加する。
- QuartzとRose Quartzはraw ore itemとgemの両方から、Fluoriteはraw ore itemから、TFC本体のQuernと同じ形式で各Powder 4個にし、各PowderをTFC gem powder・bowl powder tagへ追加する。Certus Quartz Powder `tfcm:powder/certus_quartz` はCertus Quartz gemのみからQuernで4個作り、同じpowder tagと`c:dusts/certus_quartz`・`c:dusts`へ追加する。Rose Quartzは鉱石ブロック・small ore・Raw Rose Quartz・Rose Quartz gem・Powderを持ち、Raw Rose QuartzをTFC SandpaperでRose Quartz gemへ研磨する。Cut QuartzはTFC Sandpaperの損耗を使い、Certus Quartzとは別itemとして登録する。Cut Quartzは`c:gems/quartz`、Rose Quartzは`c:gems/rose_quartz`、Certus QuartzはAE2の`c:gems/certus_quartz`（AE2の`ae2:all_certus_quartz`が参照）へ入れ、`c:gems`は3つを参照する。Rose QuartzのPowderは`c:dusts/rose_quartz`として`c:dusts`に含める。Rose QuartzとCertus QuartzのPowder textureはQuartzの形状を各gemの色に合わせて再着色する。
- Quartz、Rose Quartz、Fluorite、Certus Quartzに加え、TFCのgem powder 9種（Amethyst、Diamond、Emerald、Lapis Lazuli、Opal、Pyrite、Ruby、Sapphire、Topaz）も、Create導入時はMillstone（200 tick）、IE導入時はCrusher（3,200 FE）で同じ4個を生成する。入力はQuernと同じgem・raw oreの組合せとし、TFCM鉱物のレシピには`tfcm:ore_enabled`を付ける。
- `OreDataProvider`がblockstate、model、loot、tag、heating、quern、研磨を`src/generated/resources`へ生成し、langは`src/main/resources/assets/tfcm/lang/`で手動管理する。変更後は`./gradlew runData`と両GameTest runで機能を検証し、`node tests/e2e/ore-samples.mjs`で全19形状の地表sampleの表示を検証する。

## M07 ore processing

- 40系列の中間item IDは`tfcm:ore_processing/<form>/<series>`（`rocky_chunks`、`chunks`、`dirty_dust`、`powder`、`pellet`）、7色の砂は`tfcm:ore_processing/sand_pile/<color>`を用いる。Dirty Pileはitem、recipe、loot、tag、lang、modelのいずれにも生成しない。
- TFC単独経路は`ProcessingSeries`を定義の正本とし、各行を`砂/主岩/副岩/Gem/副産物B/回収先`で表す。Native Copper=`red/basalt/andesite/opal/hematite/copper`、Native Gold=`yellow/quartzite/granite/quartz/native_silver/gold`、Hematite=`red/quartzite/shale/なし/sulfur/cast_iron`、Native Silver=`white/gneiss/granite/amethyst/galena/silver`、Cassiterite=`white/granite/gneiss/topaz/monazite/tin`、Bismuthinite=`black/granite/schist/pyrite/galena/bismuth`、Garnierite=`green/gabbro/basalt/opal/limonite/nickel`、Malachite=`green/limestone/dolomite/opal/limonite/copper`、Magnetite=`black/gabbro/basalt/なし/hematite/cast_iron`、Limonite=`brown/claystone/shale/opal/pyrolusite/cast_iron`、Sphalerite=`brown/dolomite/limestone/amethyst/galena/zinc`、Tetrahedrite=`black/schist/dolomite/pyrite/sphalerite/copper`、Galena=`black/limestone/dolomite/amethyst/sphalerite/lead`、Magnesite=`white/dolomite/gabbro/opal/limonite/magnesium`、Bauxite=`red/claystone/shale/sapphire/hematite/aluminum`、Uraninite=`black/granite/gneiss/なし/galena/uranium`、Chromite=`black/gabbro/basalt/ruby/cobaltite/chromium`、Rutile=`red/gneiss/schist/sapphire/hematite/titanium`、Zircon=`brown/granite/gneiss/topaz/monazite/zirconium`、Cobaltite=`black/gabbro/schist/pyrite/sulfur/cobalt`、Stibnite=`black/shale/slate/amethyst/galena/antimony`、Native Platinum=`black/gabbro/basalt/なし/chromite/platinum`、Wolframite=`black/granite/gneiss/quartz/cassiterite/tungsten`、Pyrolusite=`brown/limestone/shale/なし/limonite/manganese`、Monazite=`white/granite/gneiss/quartz/zircon/neodymium`、Thorianite=`black/granite/gneiss/なし/galena/thorium`、Native Iridium=`black/gabbro/basalt/なし/native_platinum/iridium`、Native Osmium=`black/gabbro/basalt/なし/native_platinum/osmium`、Spodumene=`white/granite/gneiss/topaz/cassiterite/lithium`、Carobbiite=`white/granite/gneiss/emerald/native_platinum/beryllium`、Native Naquadah=`black/gabbro/basalt/なし/native_osmium/naquadah`、Mithril Matrix=`white/gneiss/granite/amethyst/native_platinum/mithril`、Cinnabar=`red/quartzite/schist/ruby/sulfur/redstone_dust`、Cryolite=`white/granite/gneiss/topaz/spodumene/redstone_dust`、Graphite=`black/schist/phyllite/diamond/hematite/graphite_powder`、Sulfur=`yellow/tuff/basalt/pyrite/hematite/sulfur_powder`、Borax=`white/granite/gneiss/topaz/graphite/borax_powder`とする。Chromiteの加工itemとdataはFirmaLife導入時だけ有効にする。TFCのitem heatとDepositは読込条件を見ないため、heatは`c:metal/<form>/chromite`経由で参照し、DepositはFirmaLife導入時に`TFCM`のreload listenerで追加し、Native Platinumの副産物poolにも導入条件を付ける。
- 鉱石を手に持って`#c:stones/hardened`を右クリックすると、Lycheeの`block_interacting`レシピが鉱石を1個消費し、Small/Poor/Normal/Richを`2/3/5/7`個、品位なし金属を5個、非金属を7個のRocky Chunkへ加工してその場に落とす。一次SluiceはChunk 100%、主岩30%、副岩15%、定義済みGemだけ0.02%の独立pool、QuernはChunk 1→同系列Dirty Dust 1とする。
- 二次SluiceはPowder 100%、Sand Pile 15%、同系列Dirty Dust 5%、副産物BのDirty Dust 1%を独立poolで出す。金属系列とBorax（Boron回収）のHeatingはPowder 5 mB、Pellet 100 mBとする。Create導入時のみ`create:compacting`で同系列のPowder 20個からPellet 1個を作る。圧縮・解体のクラフトレシピは生成しない。溶融レシピのないCinnabar、Cryolite、Graphite、Sulfurは流体を定義せず、Pelletも登録しない。
- TFC 4.2.12の12系列とFirmaLife 3.0.15のChromiteについて、Poor/Normal/Richの既存Heating IDを同名のfalse conditionで無効化する。Small Oreの直接溶融は維持し、TFCM鉱石には元からPoor/Normal/Rich直接溶融を生成しない。
- Sand Pile 4個とSand 1個は7色とも相互にクラフトできる。洗浄工程を迂回するTFCのQuern（品位あり12系列の4段階、Sulfur、Graphite、Redstone）は同一IDで無効化する。TFC 4.2.12に同名のPowderがある12系列、Graphite、Sulfurの洗浄結果は`tfc:powder/<系列>`そのもので、TFCMに同じPowderを登録しない。
- 中間itemを`c:metal/<form>`と`c:metal/<form>/<series>`へ追加し、`c:ores/clean_dusts`は`c:metal/powder`を含む。Dirty Pileのtagは作らない。
- 処理itemのmodelはM06の鉱石ごとの`textureSource`とTFC powderを意図的に再利用する。Rocky/Chunkおよび粉体の工程差は形状別modelで表し、新しい第三者textureは追加しない。
- 変更後は`./gradlew runData`で生成物を同期し、`./gradlew classes build runGameTestServer`でTFC単独とFirmaLife追加の両runを検証する。GameTestは独立した40行の期待表と生成loot JSONを照合する。
- Create・IEの追加経路はF-010の表に従い、`MachineProcessingDataProvider`から`data/tfcm/recipe/compat/`へ生成する。共通の中間素材を使い、TFC単独経路は維持する。副産物Aは追加経路のStep 3のみ。CreateのMithril Matrixの副産物BはNative Silver、既存TFC SluiceはNative Platinumとする。
- 実装はDataGeneratorと通常のレシピJSONに限定する。`neoforge:mod_loaded`と`tfcm:ore_enabled`、ChromiteにはFirmaLife条件を付ける。副産物が利用不能でも主処理を残すため、副産物あり・なしの排他的なレシピを生成する。独自serializer・Mixinは使用しない。
- 処理値はCreate 6.0.10本体のRaw Ore Crushing 400・Granite Milling 200、IE 12.4.2本体のOre/Raw Ore Crusher 6,000 FEを基準にする。Splashingは時間を指定せずCreateのFan設定に従う。IEの洗浄レシピは追加しない。

## M08 surface resources

- 4鉱石×21岩石の既存DepositにはTFC本体のloot tableを使う。JEIは`tfc:is_sluice`を真として`minecraft:alternatives`を順に評価し、同一アイテムの排他的な出力確率を合算する。独自のDeposit定義とlootは`tfcm`名前空間を使用する。
- Gravel、Sand、Rock PowderのDeposit定義は`data/tfcm/tfc/deposit/surface_resource/`、loot IDは`tfcm:surface_resource/...`とし、loot pool名は出力と確率を表す一意名（Sandだけは表順の`output_<index>`）を使用する。
- Gravel、7色Sand、Rock Powderの各出力は確率を正規化せず、出力ごとに独立したloot poolを生成する。GravelとSandのPowder、およびRock PowderのDirty DustはM07の処理itemへ直接接続する。
- 地表資源および鉱石処理DepositのPan表示はmaterialごとの`tfcm:item/pan/<name>_full`、`_half`と共通の`tfcm:item/pan/empty`を使う。`<name>`は`gravel/<rock>`、`sand/<color>`、`rock_powder`、`rocky_chunks/<series>`、`dirty_dust/<series>`で、親はTFCの同名modelとする。materialは不透明なblock textureとし、Gravel/Sandは同じ素材、Rock Powderは`minecraft:block/gravel`、Rocky Chunkは系列の主岩のGravel、Dirty Dustは系列のSandを使う。TFCは自身の4鉱石分しかPan modelを登録しないため、`TFCMClient`が`models/item/pan`を`ModelEvent.RegisterAdditional`へ登録する。
- Sluiceの内容はJEI（任意、API `19.32.0.358`をcompileOnly）の`tfcm:sluice`カテゴリに表示する。レシピの起点はTFCの`tfc:sluices`タグの全アイテムで、Panは起点にしない。追加アドオンのSluiceもこのタグへ入れれば同じ扱いになる。loot tableはクライアントへ同期されないため、`SluiceRecipe.build`がサーバーのDeposit全件と読込済みloot tableから入力・出力・確率を作り、`OnDatapackSyncEvent`（ログインと`/reload`）で`tfcm:sluice_recipes`ペイロードとして送る。データパックの変更も表示へ反映され、TFCのDepositも含む。
- Rock Powderは`tfcm:ore_processing/rock_powder`として登録し、専用texture `tfcm:item/ore_processing/rock_powder`を使用するが、製作・採取レシピは追加しない。変更後は`./gradlew runData`と両GameTest runで生成データとTFC Deposit登録を検証する。

## M09 範囲採掘工具

- Mining HammerとExcavatorは起点中央の3×3、Quarry Hammerは床・天井で起点中央の5×5、壁で起点の上3・下1・左右2の5×5を処理する。各工具の採掘速度は素材tierの40%とする。
- 追加候補ごとにmineable tagとtierを確認し、個別のBreak Eventと通常のサーバー破壊・loot処理を通す。Survivalでは1ブロックごとに耐久1を消費し、Creativeではdropと耐久消費を行わない。多層blockは通常破壊経路を通して1層だけ減らし、追加破壊を再帰起動しない。
- 3工具の攻撃補正はMining/Quarry Hammer 1.0、Excavator 0.9、攻撃速度補正は-3.1で、属性はTFCの`ToolItem.productAttributes`で作る。工具とHeadのrarityは金属のrarityとする。Quarry Hammer HeadはMining Hammer HeadとHeavy Sheetの金属tier Welding（bonusは`copy_best`）または焼成済みMoldへの800 mB鋳造で作る。金属量はHead 800 mB、完成工具850 mB、Moldの容量は800 mBで、Mining HammerとExcavatorはHead 200 mB、完成工具250 mBとする。
- 3工具とHeadはTFCの工具金属9種とInvar、Titanium、Netherite、Tungsten Steelへ展開する。Mining Hammer HeadはDouble Ingot 1個から`punch_last,upset_second_last,upset_third_last`、Excavator HeadはSheet 1個から`bend_last,upset_second_last,draw_third_last`を金属tierの金床で加工する。鋳造可能な4金属は焼成済みMoldで鋳造する。
- 完成工具の組立はTFC Mining HammerのTFC Metal Tools版を常に使い、`crafting/metal/<tool>/<metal>`へ条件なしで生成する。tier 2以下は` NX/ HG`（`#c:rivets/<metal>`、Head、`#c:rods/<metal>`、`#c:glue`）、tier 3以上は` NX/GHR/RL `で`#c:rings/<metal>`とLeather（Mining/Quarry Hammerは`#c:leather/string`、Excavatorは`#c:leather/strip`）を加え、Headの鍛造bonusを引き継ぐ。
- 3工具の持ち手は同金属のHammer（TFC金属はTFC 4.2.12、TFCM金属はTFCM）の柄に合わせ、木材色は共通、Head直下の上3段と末端3段の金属部（キャップ・カラーの有無と形）だけを金属ごとに変える。
- 未焼成MoldのKnapping patternはMining Hammer=`  ###/    #/#   #/#    /###  `、Quarry Hammer=`   ##/   ##/     /##   /##   `、Excavator=`#####/#   #/#   #/#   #/#   #`とし、1399℃で焼成する。
- 完成工具・Headのitem heatは金属固有値を使う。サイズ/重量は完成工具が`very_large/very_heavy`、Headが`large/medium`、Moldが`small/light`とする。外観はTFCのHammer、Mace、Shovelと各Head/Mold modelを再利用する。
- 3工具を`c:tools`と`tfc:tools/<metal>`へ、Mining HammerとQuarry Hammerを`tfc:deals_crushing_damage`へ追加する。
- 範囲工具データ変更後は`./gradlew runData`で同期し、`./gradlew classes build runGameTestServer`と`node tests/e2e/area-tools.mjs`で検証する。

## M10 geodes

- Quartz、Amethyst、Certus Quartzは`mineral/<mineral>_block`、`mineral/budding_<mineral>`、`mineral/small_<mineral>_bud`、`mineral/medium_<mineral>_bud`、`mineral/large_<mineral>_bud`、`mineral/<mineral>_cluster`を使用する。
- 成熟ClusterはQuartzがCut Quartz 2個、AmethystがTFC Amethyst Gem 2個、Certus QuartzがCertus Quartz 2個を落とす。Budding BlockはSmall、Medium、Large、Clusterの順に成長させる。
- Budding Blockはrandom tickの1/5で6方向から1方向を等確率に選び、その方向の空気または水源に成長する。既存Budは向きを保ち、最初のSmall Budは選択方向を向く。
- Bud/Clusterの高さと底面幅はSmall=`3/4`、Medium=`4/3`、Large=`5/3`、Cluster=`7/3`。Amethyst系はVanilla Amethystのblock・bud・cluster textureを再利用し、全Bud/Cluster modelはcutoutで描画する。
- 3種の標準晶洞は外殻TFC Hardened Basalt、中間Raw Quartzite、内層Budding:鉱物:Raw Quartziteを2:5:1とする。層厚設定はfilling/inner/middle/outer=`1.7/2.2/3.2/4.2`。Bud配置はalternate層を必須とせず、内層候補に含まれるBudding Blockから成長できる。
- 配置はY -48..32、各300チャンクに平均1回、`underground_ores` stepで行う。TFC 4.2.12に全Overworld biome用tagがないため`tfcm:tfc_overworld`をTFC biome registryから生成し、`tfcm:geode_blocks`には6 block種すべてを含めてpickaxe採掘tagへ接続する。
- `GeodeDataProvider`がmodel、blockstate、loot、configured/placed feature、biome modifierを`src/generated/resources`へ生成する。変更後は`./gradlew runData`、`./gradlew classes build runGameTestServer`、`node tests/e2e/geodes.mjs`で検証する。

## M11 YAML worldgen

- Common Configの`enableCustomVeinGeneration`（既定値`true`）が有効な場合、`config/tfcm/overworld.yaml`、`nether.yaml`、`end.yaml`を正規パスとして読み込む。旧パス・旧構文は扱わない。
- 起動時に、存在しないファイルだけを同梱の`src/main/resources/tfcm/worldgen/*.yaml`からコピーし、既存ファイルは上書きしない。同梱Overworldは旧実装の鉱脈45件（FirmaLife未導入時は該当2件を警告で除外）とQuartz・Amethystの標準晶洞2種、Nether/Endは空定義とする。既定で鉱脈がある独自鉱石はBauxite、Galena、Uraniniteだけで、他の独自鉱石は既定では生成しない。
- 各YAMLは`veins`と`geodes`の配列を持つ。Veinは`id`、`type`、`ymin`、`ymax`、`blocks`が必須で、`type`は`tfc:cluster_vein`、`tfc:disc_vein`、`tfc:kaolin_disc_vein`、`tfc:pipe_vein`のいずれかとする。`blocks`は`block`と省略時1の正有限`weight`を持ち、`rocks`はOverworldで必須、Nether/Endでは省略時にそれぞれ`minecraft:netherrack`/`minecraft:end_stone`を使う。
- Veinの既定値は`rarity=1`、`density=1`、`size=1`、`height=1`、`radius=1`、`min_skew=max_skew=min_slant=max_slant=0`、`sign=0`、`project=false`、`project_offset=false`、`near_lava=false`。`tier`は品位名から正整数weightへのmapで、`{rock}`と`{tier}`を展開し、最終weightはblock weight×tier weightとする。`seed`指定を優先し、未指定時は`random_name`（既定は`id`）のMinecraft hash seedの上下64 bitをXORした値を使う。
- `indicator`は`block`が必須で、`rarity`は0を許容し、既定値は`rarity=1`、`depth=0`、`underground_rarity=1`、`underground_count=0`。Veinの`ymin`/`ymax`は必須で、type別の`density`、`size`、`height`、`radius`、`min_skew`、`max_skew`、`min_slant`、`max_slant`、`sign`と投影・溶岩条件をTFC configへ渡す。
- Geodeは`id`、`ymin`、`ymax`、`outer`、`middle`、`inner`、`filling`、`inner_placements`を持ち、`type`は省略時を含め`minecraft:geode`、`rarity`は省略時1とする。`inner`、`filling`、`inner_placements`は`{block, weight}`配列で、`outer`と`middle`は単一blockを指定する。
- Overworldに有効なYAML鉱脈があればTFCの鉱石鉱脈だけを置換し、なければTFC鉱脈を維持する。既存のGravel・Dike等は維持する。標準TFCM晶洞は除外してYAML晶洞だけを追加する。
- 置換対象は`tfc:vein/`と`firmalife:vein/`配下のplaced featureのうち`vein/gravel`、`vein/kaolin_disc`、`*_dike`以外とする。`GeodeDataProvider`がmodifier入口の`custom_worldgen.json`を生成する。
- Nether・Endは各YAMLに明示された鉱脈・晶洞だけを追加し、空設定では追加しない。未登録block、不正type・数値、重複IDは警告してエントリ単位で除外し、重複は先頭を採用する。
- JEI（任意）の`tfcm:ore_vein`カテゴリに、`enableCustomVeinGeneration`が有効なサーバーのYAML鉱脈を、`tfcm:geode`カテゴリにYAML晶洞を表示する。値は`CustomWorldgenBiomeModifier`がサーバー起動時に読んだ定義を使い（YAMLの再読込はしない）、`OnDatapackSyncEvent`で`tfcm:ore_veins`ペイロード（鉱脈と晶洞の2リスト）として送る。無効時は両方とも空リストを送る。
- 1鉱脈は母岩（入力）、`{tier}`/`blocks`展開後の各entry（出力、母岩と同じ順で揃えて同期cycle表示）、indicator（出力）で構成する。割合はentry weight÷全weight。itemのないblockは表示から除外し、割合の分母には残す。ただしitemのないindicator（品位なし地表sample等）は、サーバーが読み込んだそのblockのloot tableの最初のitemで表示する。見出しは各entryの先頭blockの`<translation key>.prospected`（無ければblock名）を重複なく`, `で連結した鉱石名とし、IDは表示しない。情報欄はディメンション、type、Y範囲、rarity、density、typeが読むshape値（cluster=size、disc/kaolin=size・height、pipe=height・radius）とする。indicator tooltipはTFC `VeinFeature`どおり地表`1/rarity`（0は無し）と`depth`、地下`underground_count`×`1/underground_rarity`。出力は6個までを1行に20 px間隔で並べ、scrollしない（7個以上は考慮しない）。
- 1晶洞は`inner_placements`のうちblock IDのpathが`cluster`で終わるblock（Budは除く）だけを重複なく出力として1行に20 px間隔で並べ、Clusterが無い晶洞は表示しない。見出しは各Clusterの`<translation key>.mineral`（無ければblock名）を重複なく連結した鉱物名（TFCMの3種とVanilla Amethyst Clusterに定義）、情報欄はディメンション、Y範囲、rarityとする。
- M11 GameTestは3ディメンション分離、rock/tier template・weight・indicatorのTFC config展開、無効入力と空設定fallback、JEI表示データの母岩対応・割合・ペイロード往復・無効時の空送信、晶洞表示データのCluster抽出・Clusterの無い晶洞の除外・ペイロード往復を検証する。

## M12 content toggles

- Common Configの`disabledMetals`は`Metal`の33 ID、`disabledOres`は`Ore`、`ProcessingSeries`、`TfcOre`（地表sampleのみの4種を含む）のIDを受け付ける。指定可能な全IDは設定ファイルのコメントへ自動出力する。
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
- Licence: `LICENCE` separates textures and models, which keep the licence of their source work, from everything else, which is MIT. Heavy Sheet shapes come from TFC More Items. Processing uses TFC Ore Washing Graphite/Chromium shapes and TFC Graphite Powder, colored from mineral-only ore overlays; neutral rock remains fixed.
- Asset source: published TFC Metallum Overhaul `tfcm-1.5.1-mc1.21.1.jar`, https://www.curseforge.com/minecraft/mc-mods/tfc-metallum-overhaul/files/8553056, MIT licence (https://www.curseforge.com/minecraft/mc-mods/tfc-metallum-overhaul/license). Imported paths are `assets/tfcm/textures/block/metal/`, `block/mineral/`, `block/ore/`, `entity/projectiles/`, `item/gem/`, `item/metal/`, `item/ore/`, `item/powder/`, and `models/armor/`. The nugget, Mining Hammer, and Quarry Hammer textures are project-created derivatives of the imported metal palette. Plate retains its project-created riveted shape; Dust retains the Quartz Powder shape, the same shape as Rock Powder. Metal colors now come from upstream ingots with the L correction described below. Rock Powder (Quartz Powder shape), Leather String (Bamboo String shape), and Certus Quartz Powder (Quartz Powder shape) are project-created recolors. `ja_jp` translates every name except the mod name; TFC terms come from TFC's own `ja_jp`.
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

## M16 Precision Prospecting

- Optional integration targets Precision Prospecting `2.1` (`precisionprospecting`, Modrinth version `6byVqPH3`) for Minecraft 1.21.1 and NeoForge. The published jar declares EUPL-1.2 and TFC `4.2.8+`. TFCM loads after it on both sides and does not load compatibility classes unless `ModList` reports it present.
- The audited public construction API is `ProspectorType.create(LevelTier, Item.Properties)`, which creates the public `ProspectorItem` implementation. Its public scan operation and the normal `ItemStack.useOn` path retain PP's range, direction, centre displacement, false-negative, count selection, cooldown, durability and `ProspectedEvent` behavior. The server config keys are `prosHammerMoldCapacity`, `prosHammerPrimaryRadius`, `prosHammerSecondaryRadius`, `prosHammerDisplacement`, the corresponding `prosDrill*` keys, and `minProsMoldCapacity`, `minProsPrimaryRadius`, `minProsSecondaryRadius`, `minProsDisplacement`.
- TFCM conditionally registers six items for each of Invar, Titanium, Netherite and Tungsten Steel: `prospector_hammer`, `prospector_drill`, `mineral_prospector` and their `_head` items. The original PP metals are Copper, Bismuth Bronze, Black Bronze, Bronze, Wrought Iron, Steel, Black Steel, Blue Steel and Red Steel; their exact `precisionprospecting:crafting/metal/<tool>/<metal>` recipe IDs are replaced with the M05 Propick component layouts.
- Hammer and Mineral Prospector heads use Double Ingot and 200 mB; Drill heads use Tuyere and 400 mB. The four-metal head recipes use their metal tier and `apply_bonus`; all 39 assemblies select the head through `input_row`/`input_column` and `tfc:copy_forging_bonus`. Finished-tool heating uses `use_durability`. TFCM item data has both `neoforge:mod_loaded` and `tfcm:metal_enabled`; override recipes have only the PP load condition and collection tags use optional entries.
- Mineral detection uses `precisionprospecting:prospectable_mineral`. Quartz, Fluorite and the 17 ungraded TFC Nether/End variants are added, while Carobbiite, graded metal ores, indicators, processing items and geodes are excluded. `PropickItem.registerRepresentative` and `getRepresentative` are the public representative-ore mechanism: all grades and hosts map to one canonical block per ore series, including TFC dimension variants and FirmaLife Chromite, without merging distinct series that produce the same metal.
- The 24 textures use Precision Prospecting 2.1 dedicated tool and head sprites (EUPL-1.2). Use Wrought Iron geometry for Invar (tier 3) and Red Steel geometry for Titanium (tier 5), Netherite (tier 6), and Tungsten Steel (tier 7), retaining the top-tier fitting layout instead of inventing new ones. Detect the metal pixels from the matching original head palette, preserving all wooden grip pixels and the tier-dependent metal fittings. Normalize the metal palette using the original Precision Prospecting head and `METAL_BASES` brightness reference. `tools/textures/regenerate.py --check` covers every generated texture.
- Verification runs the standard no-PP GameTest, `runGameTestServerPrecisionProspecting`, `runGameTestServerPrecisionProspectingFirmaLife`, and `runGameTestServerPrecisionProspectingDisabled`. The PP runs stage `src/gameTest/resources/m16/precision-prospecting.toml` with changed radii/displacements; the disabled run also stages Titanium/Galena disablement. Reports are under `gametest`, `gametest-precisionprospecting`, `gametest-precisionprospecting-firmalife` and `gametest-precisionprospecting-disabled`. Run `./gradlew runData`, `./gradlew classes build runGameTestServer`, `python3 tools/textures/regenerate.py --check`, and `node tests/e2e/prospecting-tools.mjs` with PP, FirmaLife and JEI present in the E2E runtime.

## Texture regeneration (L)

- `python3 tools/textures/regenerate.py` stages all metal/processing PNGs in `.tmp/texture-L/generated/`; `--apply` installs and `--check` verifies them. Texture-only work needs no Gradle invocation. Add only production scripts and needed original PNGs under `tools/textures/reference/` (origins: `sources.txt`); trials/reports stay in `.tmp/`. Do not add hash lookup tables, per-output recipe dumps, input archives or duplicate reference images.
- Choose the TFC reference by material category, brightness and surface pattern (`METAL_BASES` in the script). Apply the original ingot palette with its OKLab lightness interval fitted to the corresponding TFC form; preserve hue/chroma except for sRGB gamut fitting. Andesite Alloy uses Wrought Iron. Compressed Iron, Ferroboron, and Awakened Draconium retain their original palette ranges because TFC normalization washes out their dark or high-chroma appearance; keep their geometry bases. Naquadah and Neutronium retain their original palette ranges for their near-black appearance; keep Naquadah's Black Steel geometry.
- TFC metals' Pommel/Crossguard are TFC Metal Tools originals and must remain byte-identical. TFC-metal Mining Hammer/Quarry Hammer/Excavator and their heads also retain their project reference PNGs (`tools/textures/reference/project/`) byte for byte; only the four added equipment metals are recolored. The Mining Hammer Head reference shapes are the original 6×6 diagonal heads enlarged 1.4× along the head axis (8×8), still smaller than the Quarry Hammer Head. These preservation rules apply to every regeneration. Preserve armor/shield/projectile UV layouts, wooden handles, bindings and fixed rock pixels. Authored Plate uses the chosen Sheet range, Nugget/Dust use Ingot, and area tools use Hammer/Shovel ranges with their own shapes. Equipment geometry is independent of the lightness reference: Invar uses Wrought Iron, Titanium uses Steel, and Netherite/Tungsten Steel use Red Steel (including tool heads, Crossguard/Pommel and Tongs). Keep Knife/Javelin sprites in their original TFC orientation; their model parents already supply the intended transforms. Decode the original TFC Shears PNGs by ignoring only a bad optional iCCP checksum in memory; retain their brown grips. Fishing Rod masks must compare rods with the same grip type (Red/Blue Steel have black grips).
- All 40 processing series use mineral-only transparent block-ore-overlay palettes. Gray is not a rock-removal criterion. Keep the existing rock overlay and native TFC powders; do not introduce Dirty Pile. Generation verifies coverage, dimensions, alpha/fixed pixels, palette ranges. Build/GameTest/client rendering are separate checks.
- Area-tool wood uses the complete shared Wrought Iron/Steel Hammer palette; intersecting all area-tool silhouettes drops a wood highlight absent from some variants. For Steel/Black Steel armor, preserve the original brown leather in completed icons and worn layers; Black Bronze boots retain their cream bindings and brown footwear. Detect these materials in the original style, before recoloring, and exclude them from the metal lightness range. Do not classify arbitrary warm-colored metal as leather. Generate all four equipped horse-armor textures at `tfcm/textures/entity/horse/armor/horse_armor_<metal>.png`, as resolved by Minecraft AnimalArmorItem from the armor material ID; preserve the shared original saddle/cloth pixels.

- Desh、Ostrum、Calorite、EtriumはAd Astra 1.21.1のIngotから抽出したRGB色見本を使用する。Desh、Ostrum、Caloriteの鉱石ブロック用overlayと原石itemのPNGは手動管理し、再生成しない。加工品の色は手動管理の鉱石ブロック用overlay `src/main/resources/assets/tfcm/textures/block/ore/<ore>.png` から採る。Etriumは金属素材として登録する。

- NuclearCraft: Neoteric 1.3.14のIngotをFerroboron、Tough Alloy、Zircaloy、HSLA Steel、Super Alloy、Neutronium、Extreme Alloy、High Carbonの色見本とする。Extreme Alloyは `extreme.png`、High Carbonは `hard_carbon.png` を使う。NeutroniumはBlack Steel形状と原色の明度を使い、17アイテム形状、メッキブロック、TFC Smoothを4フレーム・各2 tickでアニメーションさせる。Nuggetはフレームごとに回転する。
