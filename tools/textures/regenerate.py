#!/usr/bin/env python3
"""Rebuild all metal and processing textures from named reference PNGs.

Requires Python 3.10+ and Pillow. Default stages in .tmp/texture-L/generated.
--apply installs the complete verified result; --check compares it to resources.
Metal palettes use the accepted L method. Processing retains mineral-only colors.
No downloads, archives, hash tables, Gradle or game startup are involved.
"""
import argparse
import csv
import json
from pathlib import Path
import shutil

from PIL import Image
from palette_transfer import blend, lab, load, normalize, palette, pixels, recolor, recolor_smooth, rgb, sample

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
ASSETS = ROOT/'src/main/resources/assets'
REFERENCE = HERE/'reference'


# Material choices describe appearance, never gameplay tiers.
METAL_BASES = {'compressed_iron': 'wrought_iron',
 'platinum': 'silver',
 'naquadah': 'black_steel',
 'iridium': 'silver',
 'osmium': 'wrought_iron',
 'osmiridium': 'sterling_silver',
 'mithril': 'silver',
 'arcane': 'sterling_silver',
 'refined_glowstone': 'gold',
 'refined_obsidian': 'black_steel',
 'antimony': 'tin',
 'titanium': 'steel',
 'cobalt': 'nickel',
 'lithium': 'zinc',
 'aluminum': 'zinc',
 'constantan': 'brass',
 'invar': 'wrought_iron',
 'electrum': 'gold',
 'lead': 'bismuth',
 'uranium': 'black_steel',
 'tungsten': 'steel',
 'solder': 'tin',
 'tungsten_steel': 'black_steel',
 'weak_tungsten_steel': 'weak_steel',
 'high_carbon_tungsten_steel': 'high_carbon_black_steel',
 'netherite': 'black_steel',
 'dawnstone': 'brass',
 'andesite_alloy': 'wrought_iron',
 'draconium': 'black_steel',
 'awakened_draconium': 'red_steel',
 'boron': 'steel',
 'thorium': 'brass',
 'magnesium': 'tin',
 'beryllium': 'tin',
 'zirconium': 'wrought_iron',
 'manganese': 'wrought_iron',
 'molybdenum': 'silver',
 'neodymium': 'copper',
 'vanadium': 'wrought_iron',
 'hastelloy': 'nickel',
 'high_speed_steel': 'steel',
 'signalum': 'copper',
 'lumium': 'gold',
 'enderium': 'blue_steel',
 'desh': 'copper',
 'ostrum': 'black_steel',
 'calorite': 'red_steel',
 'etrium': 'sterling_silver',
 'ferroboron': 'wrought_iron',
 'tough_alloy': 'black_steel',
 'zircaloy': 'tin',
 'hsla_steel': 'blue_steel',
 'super_alloy': 'steel',
 'neutronium': 'black_steel',
 'extreme_alloy': 'black_steel',
 'hard_carbon': 'black_steel',
 'chromium': 'steel',
 'stainless_steel': 'steel',
 'bismuth_bronze': 'bismuth_bronze',
 'tin': 'tin',
 'black_steel': 'black_steel',
 'black_bronze': 'black_bronze',
 'bronze': 'bronze',
 'bismuth': 'bismuth',
 'nickel': 'nickel',
 'wrought_iron': 'wrought_iron',
 'cast_iron': 'cast_iron',
 'brass': 'brass',
 'copper': 'copper',
 'silver': 'silver',
 'sterling_silver': 'sterling_silver',
 'red_steel': 'red_steel',
 'rose_gold': 'rose_gold',
 'blue_steel': 'blue_steel',
 'zinc': 'zinc',
 'steel': 'steel',
 'gold': 'gold'}
INTERMEDIATE_INGOTS = {'weak_tungsten_steel', 'high_carbon_tungsten_steel'}
TFC_METALS = set("bismuth bismuth_bronze black_bronze black_steel blue_steel brass bronze cast_iron copper gold nickel red_steel rose_gold silver steel sterling_silver tin wrought_iron zinc".split())
FIRMALIFE_METALS = {'chromium', 'stainless_steel'}
ARMOR_BASES = dict(invar='wrought_iron', titanium='black_steel', tungsten_steel='steel', netherite='black_bronze')
PROJECTILE_BASES = dict(invar=('wrought_iron','steel'), titanium=('steel','wrought_iron'), tungsten_steel=('red_steel','blue_steel'), netherite=('red_steel','blue_steel'))
# Geometry follows the established equipment design, independently of METAL_BASES
# (the material chosen for lightness). Red Steel tool silhouettes must not become
# Black Steel silhouettes when the palette's lightness reference changes.
TOOL_SHAPES = PROJECTILE_BASES
STANDARD = {'ingot','double_ingot','sheet','double_sheet'}
PARTS = {'rod','plate','dust','nugget','foil','gear','nail','ring','rivet','screw','stamen','wire'}
ARMOR = {'helmet','chestplate','greaves','boots','unfinished_helmet','unfinished_chestplate','unfinished_greaves','unfinished_boots','horse_armor'}
FIXED_TOOLS = {'fishing_rod','pickaxe','propick','axe','shovel','hoe','chisel','hammer','saw','javelin','sword','mace','knife','scythe','shears'}
BUTCHERY = {'butcher_knife': 'knife', 'butcher_knife_head': 'knife_blade',
             'skinning_knife': 'knife', 'skinning_knife_head': 'knife_blade',
             'bonesaw': 'saw', 'bonesaw_head': 'saw_blade',
             'gut_knife': 'knife', 'gut_knife_head': 'knife_blade'}
PROSPECTING_TOOLS = ('prospector_drill',)
PROSPECTING = {*PROSPECTING_TOOLS, *(tool+'_head' for tool in PROSPECTING_TOOLS)}
SCRAPING = {'scraping_knife': 'knife', 'scraping_knife_blade': 'knife_blade'}
SCRAPING_WOOD = {(40, 30, 11), (73, 54, 21), (86, 59, 9), (104, 78, 30), (137, 103, 39)}
SCRAPING_LOW_TIER = {'copper', 'bismuth_bronze', 'black_bronze', 'bronze'}
# Precision Prospecting uses a larger metal fitting on tier 5 tools than on
# tier 3 tools. Keep the highest existing tier's design for tiers 6 and 7.
PROSPECTING_SHAPES = dict(invar='wrought_iron', titanium='red_steel',
                          netherite='red_steel', tungsten_steel='red_steel')
TOOL_METALS = 'copper bismuth_bronze black_bronze bronze wrought_iron steel black_steel blue_steel red_steel'.split()
AREA = {'mining_hammer', 'quarry_hammer', 'excavator'}
# Authored wooden handles in the project area-tool references, including the
# darker shade used by the Bismuth Bronze, Black Bronze and Black Steel quarry hammers.
AREA_WOOD = {(40, 30, 11), (55, 41, 16), (73, 54, 21), (86, 59, 9), (104, 78, 30), (137, 103, 39)}
PRESERVED_TFC_FORMS = set(PROSPECTING)
# Shade positions along the finished ingot palette, measured on a 0–6 scale.
FITTING_SHADES = {
    ('crossguard', 4): (.45, 1.5, 2.65, 4.25),
    ('crossguard', 5): (.45, 1.55, 2.35, 3.05, 4.4),
    ('pommel', 5): (.85, 1.85, 2.9, 3.8, 4.85),
}
# TFC's ranges wash out these dark, bright, or high-chroma materials and
# their source identity. Preserve the original values with the base geometry.
SOURCE_RANGE = {'compressed_iron', 'ferroboron', 'awakened_draconium',
                'naquadah', 'neutronium', 'weak_tungsten_steel'}

# Raw items and block overlays are maintained directly in the assets.
AD_ASTRA_METALS = {'desh', 'ostrum', 'calorite', 'etrium'}
NEOTERIC_METALS = {'ferroboron', 'tough_alloy', 'zircaloy', 'hsla_steel', 'super_alloy',
                   'neutronium', 'extreme_alloy', 'hard_carbon'}
PROCESSING_FORMS = ('chunks', 'dirty_dust', 'powder', 'pellet')


def part_paths():
    for metal in [*TOOL_METALS, *TOOL_SHAPES]:
        for form in ('crossguard', 'pommel'):
            yield ASSETS / 'tfcm/textures/item/metal' / form / f'{metal}.png'
    for metal in METAL_BASES.keys() - INTERMEDIATE_INGOTS:
        for form in PARTS:
            namespace = 'tfcm'
            if form == 'rod':
                if metal in TFC_METALS:
                    namespace = 'tfc'
                elif metal in FIRMALIFE_METALS:
                    namespace = 'firmalife'
            yield ASSETS / namespace / 'textures/item/metal' / form / f'{metal}.png'


def recolor_fitting(shape, ingot, form, trim_corners):
    colors = palette(ingot)
    shades = []
    for position in FITTING_SHADES[form, len(palette(shape))]:
        index = position * (len(colors) - 1) / 6
        left = int(index)
        # Round half up to match the approved pixel art.
        shades.append(tuple(int(a + (b - a) * (index - left) + .5)
                            for a, b in zip(colors[left], colors[left + 1])))
    result = recolor(shape, shades)
    if trim_corners:
        # Bevel the outer elbows of the Red Steel guard without shortening the hooks.
        for point in ((5, 3), (12, 10)):
            assert result.getpixel(point)[3] == 255
            result.putpixel(point, (0, 0, 0, 0))
    return result


def recolor_processing(shape, colors, graphite, dirty):
    """Keep the same ten shade positions even when a shape skips some tones."""
    shades = {tone: sample(colors, i / (len(graphite) - 1)) for i, tone in enumerate(graphite)}
    # Dirty Dust's six stone pixels are outside the graphite ramp. Give them a
    # little mineral color while retaining the stone's own light and shadow.
    for tone in palette(shape):
        if tone not in shades:
            assert dirty, tone
            shades[tone] = sample([tone, sample(colors, 1 / 3)], .24)
    result = Image.new('RGBA', shape.size)
    result.putdata([(*shades[p[:3]], p[3]) if p[3] else p for p in pixels(shape)])
    return result


def sparkle_gem_palette(source):
    """Build an 8-tone crystalline gem powder palette with bright specular glints."""
    cols = palette(source)
    base = [sample(cols, i / 5) for i in range(6)]
    top_rich = max(cols[len(cols) // 2:], key=lambda c: (max(c) - min(c), sum(c)))
    _, a_r, b_r = lab(top_rich)
    if lab(base[0])[0] > 0.65:
        for idx, shift in ((0, -0.15), (1, -0.11), (2, -0.07)):
            L, a, b = lab(base[idx])
            base[idx] = rgb(max(0.50, L + shift), a * 1.35, b * 1.35)
    L5, a5, b5 = lab(base[5])
    base[5] = rgb(min(0.90, max(L5, 0.80)), a5, b5)
    c6 = rgb(min(0.955, max(lab(cols[-1])[0] + 0.07, 0.91)), a_r * 0.40, b_r * 0.40)
    c7 = rgb(0.992, a_r * 0.10, b_r * 0.10)
    return [*base, c6, c7]


def animate_metal(shape, source, smooth_ingot, ramp):
    frame_size = source.width
    assert source.height % frame_size == 0
    frames = []
    for y in range(0, source.height, frame_size):
        frame = source.crop((0, y, frame_size, y + frame_size))
        painted = (recolor_smooth(shape, frame, smooth_ingot, shape) if smooth_ingot is not None
                   else recolor(shape, palette(frame), ramp=ramp))
        frames.append(painted)
    assert len({frame.tobytes() for frame in frames}) > 1
    width, height = frames[0].size
    strip = Image.new('RGBA', (width, height * len(frames)))
    for index, frame in enumerate(frames):
        strip.paste(frame, (0, index * height))
    return strip, frames


def build_recipes(image):
    """Derive recipes from form rules and actual named PNGs, not a per-file table."""
    recipes = []
    used = set()
    def ref(path):
        assert (REFERENCE/path).is_file(), path
        used.add(path)
        return path
    def tfc(form, metal):
        return ref(f'tfc/{form}/{metal}.png')
    def original(metal):
        swatch = f'metal_palette/{metal}.png'
        if (REFERENCE/swatch).is_file():
            return ref(swatch)
        if metal in AD_ASTRA_METALS:
            return ref(f'ad_astra/{metal}.png')
        ig = f'immersivegeology/{metal}.png'
        if (REFERENCE/ig).is_file():
            return ref(ig)
        return tfc('ingot',metal) if metal in TFC_METALS else ref(f'original/{metal}.png')
    def project(path):
        return ref('project/'+str(path.relative_to(ASSETS)))
    def fixed(shape, comparisons):
        a = pixels(image(shape))
        others = [pixels(image(p)) for p in comparisons]
        assert all(len(p)==len(a) for p in others)
        return [i for i,p in enumerate(a) if p[3] and all(v[i]==p for v in others)]
    def tool_fixed(form, shape, comparisons):
        result=set(fixed(shape,comparisons))
        a=pixels(image(shape));others=[pixels(image(p)) for p in comparisons]
        def brown(p):
            return p[3] and p[0]-p[1]>=8 and p[1]-p[2]>=5
        # Knife/shears grip shading differs by a few RGB steps across original
        # TFC metals. Exact color equality alone would recolor those grip pixels.
        result.update(i for i,p in enumerate(a) if brown(p) and all(
            brown(q[i]) and max(abs(x-y) for x,y in zip(p,q[i]))<=5 for q in others))
        if form=='shears':
            # Shears share the same grip outline across metals. Use the neutral
            # Wrought Iron original to identify the whole brown grip, including
            # blended boundary pixels, then keep this shape's actual TFC colors.
            grip=pixels(image(tfc('shears','wrought_iron')))
            result.update(i for i,p in enumerate(grip) if brown(p))
        return sorted(result)
    def other(base, form=None):
        # Red/Blue Steel fishing rods have a black grip; other tiers have wood.
        # Compare the same grip type when identifying the fixed, nonmetal pixels.
        if base=='black_steel' and form=='fishing_rod':
            return 'steel'
        return 'red_steel' if base=='black_steel' else 'steel' if base=='wrought_iron' else 'wrought_iron'
    def armor_fixed(shape):
        # These original TFC styles have brown leather against cool metal.
        # Restrict material detection to those styles, before palette transfer:
        # brown pixels in a warm-colored metal are not automatically leather.
        path=Path(shape);base=path.stem.split('_layer_')[0]
        leather=(base in ('steel','black_steel') and
                 path.parent.name in ('chestplate','greaves','boots','armor'))
        # Black Bronze boots also have cream bindings and dark brown footwear.
        bindings=base=='black_bronze' and path.parent.name=='boots'
        return [i for i,(r,g,b,a) in enumerate(pixels(image(shape)))
                if a and ((leather and r>g>b) or (bindings and r>=g>b))]
    def add(path, shape, palette_source=None, tone=None, **options):
        size=Image.open(path).size if path.exists() else image(shape).size
        if path.stem == 'neutronium':
            source = image(palette_source)
            width, height = image(shape).size
            size = (width, height * (source.height // source.width))
            options['animation'] = ref(palette_source + '.mcmeta')
        recipe = dict(output=str(path.relative_to(ASSETS)), shape=shape, size=list(size), **options)
        if palette_source:
            recipe['palette'] = palette_source
        if tone and Path(path).stem not in SOURCE_RANGE:
            recipe['tone'] = tone
        recipes.append(recipe)
    item_metal = ASSETS/'tfcm/textures/item/metal'
    item_paths = set(item_metal.glob('*/*.png'))
    item_paths.update(part_paths())
    item_paths.update(item_metal/f'ingot/{name}.png' for name in INTERMEDIATE_INGOTS)
    item_paths.update(item_metal/f'{form}/{metal}.png'
                      for metal in AD_ASTRA_METALS | NEOTERIC_METALS for form in STANDARD)
    for path in sorted(item_paths):
        form,metal = path.parent.name,path.stem
        if form in BUTCHERY or form in PROSPECTING or form in SCRAPING:
            continue
        suffix = ''
        if form=='shield' and metal.endswith(('_front','_back')):
            metal,suffix=metal.rsplit('_',1);suffix='_'+suffix
        base=METAL_BASES[metal];options={};tone=None;colors=original(metal)
        if form in STANDARD:
            shape=tone=tfc(form,base)
        elif form in PARTS:
            shape = project(item_metal/f'{form}.png')
            if form in ('ring', 'wire'):
                # Keep the narrower lightness range of the original thin parts.
                tone = ref(f'moreitems/{form}_palette/{base}.png')
                options['ramp'] = ref(f'moreitems/{form}_palette/copper.png')
            else:
                tone = tfc('ingot', base)
                options['ramp'] = tfc('ingot', 'copper')
        elif form.removesuffix('_head') in AREA:
            shape=project(path)
            # Hammer tools and heads use the same full ingot ramp as every
            # other TFC-style metal item, including the brightest highlight.
            tone=tfc('ingot',base)
            if not form.endswith('_head'):
                options['fixed']=[i for i,p in enumerate(pixels(image(shape)))
                                  if p[3] and p[:3] in AREA_WOOD]
            if form.removesuffix('_head') == 'excavator':
                # Excavator sits halfway between its original Shovel-range
                # palette (the reference PNG for TFC metals) and the full
                # ingot ramp used by the hammer tools.
                if metal in TFC_METALS:
                    options['blend_reference'] = True
                else:
                    tool='shovel'
                    options['blend_tone']=tfc(tool+('_head' if form.endswith('_head') else ''),base)
                    if not form.endswith('_head'):
                        options['blend_tone_fixed']=fixed(options['blend_tone'],[tfc(tool,other(base))])
        elif form in ('crossguard','pommel'):
            shape_base=TOOL_SHAPES[metal][0] if metal in TOOL_SHAPES else base
            shape=ref(f'metaltools/{form}/{shape_base}.png')
            tone = tfc('ingot', base)
            options['fitting'] = form
            options['trim_corners'] = form == 'crossguard' and shape_base == 'red_steel'
        elif form in ('tongs','tong_part'):
            shape_base,comparison=TOOL_SHAPES[metal]
            shape=ref(f'hotornot/{form}/{shape_base}.png')
            tone=ref(f'hotornot/{form}/{base}.png')
            options['fixed']=fixed(shape,[ref(f'hotornot/{form}/{comparison}.png')])
            options['tone_fixed']=fixed(tone,[ref(f'hotornot/{form}/{other(base)}.png')])
        elif form=='shield':
            shape=tfc(form,ARMOR_BASES[metal]+suffix)
            tone=tfc(form,base) if base=='wrought_iron' else [tfc(form,base+'_front'),tfc(form,base+'_back')] if not suffix else tfc(form,base+suffix)
        elif form in ARMOR:
            shape=tfc(form,ARMOR_BASES[metal]);tone=tfc(form,base)
            if form=='horse_armor':
                comparisons=[tfc(form,m) for m in TOOL_METALS]
                options['fixed']=fixed(shape,comparisons);options['tone_fixed']=fixed(tone,comparisons)
            else:
                options['fixed']=armor_fixed(shape);options['tone_fixed']=armor_fixed(tone)
        else:
            shape_base,comparison=TOOL_SHAPES[metal]
            shape=tfc(form,shape_base);tone=tfc(form,base)
            if form in FIXED_TOOLS:
                options['fixed']=tool_fixed(form,shape,[tfc(form,comparison)])
                options['tone_fixed']=tool_fixed(form,tone,[tfc(form,other(base,form))])
        add(path,shape,colors,tone,**options)
    for form,source_form in BUTCHERY.items():
        head = form.endswith('_head')
        namespace = 'survivorsbutchercraft' if head else 'butchercraft'
        shape = ref(f'{namespace}/{form}.png')
        # Butchercraft's metal pixels are achromatic; colored pixels are the
        # original wooden grip. Use TFC's material-specific brightness range
        # without borrowing its Knife/Saw geometry.
        grip = [i for i,(r,g,b,a) in enumerate(pixels(image(shape)))
                if a and not r == g == b] if not head else []
        for metal in TOOL_SHAPES:
            path = ASSETS/f'tfcm/textures/item/metal/{form}/{metal}.png'
            base = METAL_BASES[metal]
            tone = tfc(source_form,base)
            options = {'fixed': grip}
            if not head:
                options['tone_fixed'] = tool_fixed(source_form,tone,[tfc(source_form,other(base,source_form))])
            add(path,shape,original(metal),tone,**options)
    for form in sorted(PROSPECTING):
        head = form.endswith('_head')
        head_form = form if head else form+'_head'
        for metal in TOOL_METALS:
            path = ASSETS/f'tfcm/textures/item/metal/{form}/{metal}.png'
            add(path, ref(f'precisionprospecting/{form}/{metal}.png'))
        for metal,shape_base in PROSPECTING_SHAPES.items():
            path = ASSETS/f'tfcm/textures/item/metal/{form}/{metal}.png'
            base = METAL_BASES[metal]
            shape = ref(f'precisionprospecting/{form}/{shape_base}.png')
            tone = ref(f'precisionprospecting/{head_form}/{base}.png')
            options = {}
            if not head:
                # The corresponding original head contains the full metal
                # palette, including shades used on the fittings. Classify
                # by color, not by positions shared with a different tier.
                head_palette = set(palette(image(ref(f'precisionprospecting/{head_form}/{shape_base}.png'))))
                options['fixed'] = [i for i,p in enumerate(pixels(image(shape)))
                                    if p[3] and p[:3] not in head_palette]
            add(path,shape,original(metal),tone,**options)
    for form,source_form in SCRAPING.items():
        head = form.endswith('_blade')
        for metal in [*TOOL_METALS, *TOOL_SHAPES]:
            path = ASSETS/f'tfcm/textures/item/metal/{form}/{metal}.png'
            base = METAL_BASES[metal]
            shape = (ref('tfcscraping/scraping_knife_blade/wrought_iron.png') if head
                     else ref(f'tfcscraping/scraping_knife/{"copper" if metal in SCRAPING_LOW_TIER else "wrought_iron"}.png'))
            tone = tfc(source_form, base)
            options = {}
            if not head:
                options['fixed'] = [i for i, p in enumerate(pixels(image(shape)))
                                    if p[3] and p[:3] in SCRAPING_WOOD]
                options['tone_fixed'] = tool_fixed(source_form, tone, [tfc(source_form, other(base, source_form))])
            add(path, shape, original(metal), tone, **options)
    for namespace,form in [('tfcm','block'),('tfcm','smooth'),('tfc','smooth')]:
        root = ASSETS/f'{namespace}/textures/block/metal/{form}'
        paths = set(root.glob('*.png'))
        if (namespace, form) in (('tfcm', 'block'), ('tfc', 'smooth')):
            paths.update(root/f'{metal}.png' for metal in AD_ASTRA_METALS | NEOTERIC_METALS)
        if (namespace, form) == ('tfc', 'smooth'):
            paths.update(root/f'{metal}.png' for metal in INTERMEDIATE_INGOTS)
        for path in sorted(paths):
            shape=tfc(form,METAL_BASES[path.stem])
            options = {'smooth_ingot': tfc('ingot',METAL_BASES[path.stem])} if form == 'smooth' else {}
            add(path,shape,original(path.stem),shape,**options)
    for path in sorted((ASSETS/'tfcm/textures/models/armor').glob('*.png')):
        metal,layer=path.stem.split('_layer_')
        shape=ref(f'tfc/armor/{ARMOR_BASES[metal]}_layer_{layer}.png')
        tone=ref(f'tfc/armor/{METAL_BASES[metal]}_layer_{layer}.png')
        add(path,shape,original(metal),tone,fixed=armor_fixed(shape),tone_fixed=armor_fixed(tone))
    # AnimalArmorItem resolves this entity texture from the armor material ID;
    # an inventory horse-armor icon alone does not cover the equipped horse.
    horse_sources=[tfc('horse_armor_entity',m) for m in sorted(set(ARMOR_BASES.values()))]
    # All four styles share the cloth UVs, but use different cloth colors.
    # Black Steel's red cloth distinguishes those pixels from its gray metal;
    # keep each source style's actual cloth color at the corresponding UVs.
    horse_cloth={i for i,(r,g,b,a) in enumerate(pixels(image(tfc('horse_armor_entity','black_steel'))))
                 if a and r>g and r>b}
    def horse_fixed(shape):
        return sorted(set(fixed(shape,horse_sources)) | horse_cloth)
    for metal,base in ARMOR_BASES.items():
        path=ASSETS/f'tfcm/textures/entity/horse/armor/horse_armor_{metal}.png'
        shape=tfc('horse_armor_entity',base);tone=tfc('horse_armor_entity',METAL_BASES[metal])
        add(path,shape,original(metal),tone,
            fixed=horse_fixed(shape),tone_fixed=horse_fixed(tone))
    for path in sorted((ASSETS/'tfcm/textures/entity/projectiles').glob('*.png')):
        metal=path.stem.removesuffix('_javelin');old,comparison=PROJECTILE_BASES[metal];base=METAL_BASES[metal]
        def projectile(name):return ref(f'tfc/projectiles/{name}_javelin.png')
        shape=projectile(old);tone=projectile(base)
        add(path,shape,original(metal),tone,fixed=fixed(shape,[projectile(comparison)]),tone_fixed=fixed(tone,[projectile(other(base))]))
    processing = ASSETS/'tfcm/textures/item/ore_processing'
    models = ASSETS/'tfcm/models/item/ore_processing'
    ores = {}
    for model in sorted((models/'chunks').glob('*.json')):
        name = model.stem
        overlay = f'tfcm/textures/block/ore/normal_{name}.png'
        if (ASSETS/overlay).is_file():
            ores[name] = overlay
        else:
            group = 'firmalife' if name == 'chromite' else 'tfc'
            stem = name if (REFERENCE/f'{group}/ore/{name}.png').is_file() else 'normal_' + name
            ores[name] = ref(f'{group}/ore/{stem}.png')

    rock = processing/'rocky_chunks/rock_overlay.png'
    add(rock, project(rock))
    rocky_models = sorted((models/'rocky_chunks').glob('*.json'))
    assert {model.stem for model in rocky_models} == set(ores)
    for model in rocky_models:
        textures = json.loads(model.read_text(encoding='utf-8'))['textures']
        assert textures['layer0'] == f'tfcm:item/ore_processing/chunks/{model.stem}', model
        assert textures['layer1'] == 'tfcm:item/ore_processing/rocky_chunks/rock_overlay', model

    sand = project(processing/'sand_pile.png')
    assert len(palette(image(sand))) == 10
    for model in sorted((models/'sand_pile').glob('*.json')):
        name = model.stem + '.png'
        add(processing/'sand_pile'/name, sand, ref(f'tfc/sand/{name}'))

    # Rocky Chunks layer these same chunks under the shared stone texture.
    # External powders and series without pellets have no local item model.
    graphite = ref('tfc/powder/graphite.png')
    copper = ref('tfc/powder/native_copper.png')
    for form in PROCESSING_FORMS:
        for model in sorted((models/form).glob('*.json')):
            path = processing/form/(model.stem + '.png')
            if form == 'powder':
                add(path, graphite if model.stem in ('borax', 'cryolite') else copper, ores[model.stem])
            else:
                add(path, project(processing/f'{form}.png'), ores[model.stem], processing=form)
    gem_shape = ref('project/tfcm/textures/item/powder/gem_shape.png')
    for swatch in sorted((REFERENCE/'gem_powder/tfc').glob('*.png')):
        target = ASSETS/'tfc/textures/item/powder'/swatch.name
        add(target, gem_shape, ref(str(swatch.relative_to(REFERENCE))), sparkle=True)
    for name, source in (('quartz', 'tfcm/textures/item/gem/cut_quartz.png'),
                         ('rose_quartz', 'tfcm/textures/item/gem/rose_quartz.png')):
        add(ASSETS/f'tfcm/textures/item/powder/{name}.png', gem_shape, source, sparkle=True)
    add(ASSETS/'tfcm/textures/item/powder/fluorite.png', ref('tfc/powder/graphite.png'),
        'tfcm/textures/block/ore/fluorite.png')
    add(ASSETS/'tfcm/textures/item/powder/apatite.png', ref('tfc/powder/graphite.png'),
        'tfcm/textures/block/ore/apatite.png')
    return recipes,ores,used


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    modes = parser.add_mutually_exclusive_group()
    modes.add_argument('--apply', action='store_true')
    modes.add_argument('--check', action='store_true')
    parser.add_argument('--output', type=Path, default=ROOT/'.tmp/texture-L/generated')
    args = parser.parse_args()
    images = {}
    def image(name):
        if name not in images:
            images[name] = load((ASSETS if name.startswith("tfcm/textures/") else REFERENCE)/name)
        return images[name]
    recipes,ore_palettes,used_references = build_recipes(image)
    outputs = set()
    sidecars = set()
    differences = []
    records = []
    cache = {}
    for r in recipes:
        relative = r['output']
        assert relative not in outputs, relative
        outputs.add(relative)
        shape = image(r['shape'])
        ramp = palette(image(r['ramp'])) if 'ramp' in r else None
        fixed = r.get('fixed', [])
        if 'palette' not in r:
            result = shape.copy()
            records.append([relative,0,'copy',len(palette(shape)),len(palette(shape)),len(fixed)])
        elif 'animation' in r:
            source = image(r['palette'])
            smooth = image(r['smooth_ingot']) if 'smooth_ingot' in r else None
            result, frames = animate_metal(shape, source, smooth, ramp)
            for index, frame in enumerate(frames):
                colors = palette(source.crop((0, index * source.width, source.width, (index + 1) * source.width)))
                records.append([relative,index,'animated source palette',len(colors),len(palette(frame)),0])
        else:
            source = image(r['palette'])
            if r['palette'].startswith(('immersivegeology/', 'ad_astra/', 'gem_powder/', 'metal_palette/')):
                assert source.height == 1, relative
            else:
                assert source.height == source.width, relative
            if '/ore_processing/' in relative and Path(relative).stem in ore_palettes:
                assert r['palette'] == ore_palettes[Path(relative).stem]
                assert '/ore/' in r['palette'] and 'tone' not in r
                assert source.getchannel('A').getextrema()[0] == 0
            correction = None
            if 'tone' in r:
                names = [r['tone']] if isinstance(r['tone'],str) else r['tone']
                key = (r['palette'],tuple(names),tuple(r.get('tone_fixed',[])))
                if key not in cache:
                    original = palette(source)
                    target = sorted({c for name in names for c in palette(image(name),r.get('tone_fixed',[]))},
                                    key=lambda c:(.2126*c[0]+.7152*c[1]+.0722*c[2],c))
                    corrected = normalize(original,target)
                    lo,hi = min(lab(c)[0] for c in target),max(lab(c)[0] for c in target)
                    # Account for half an sRGB code value per channel. A fixed
                    # OKLab tolerance is too small near black and too large near white.
                    assert all(lab(tuple(max(0,v-.501) for v in c))[0] <= hi+1e-6
                               and lab(tuple(min(255,v+.501) for v in c))[0] >= lo-1e-6
                               for c in corrected),relative
                    cache[key] = dict(zip(original,corrected))
                correction = cache[key]
            base_colors = sparkle_gem_palette(source) if r.get('sparkle') else palette(source)
            colors = [correction[c] for c in base_colors] if correction else base_colors
            blend_colors = None
            if 'blend_tone' in r:
                names = [r['blend_tone']]
                key = (r['palette'],tuple(names),tuple(r.get('blend_tone_fixed',[])))
                if key not in cache:
                    original = palette(source)
                    target = sorted({c for name in names for c in palette(image(name),r.get('blend_tone_fixed',[]))},
                                    key=lambda c:(.2126*c[0]+.7152*c[1]+.0722*c[2],c))
                    corrected = normalize(original,target)
                    cache[key] = dict(zip(original,corrected))
                blend_colors = [cache[key][c] for c in base_colors]
            if 'fitting' in r:
                # Rebuild the ingot in memory so generation never depends on installed outputs.
                ingot = recolor(image(r['tone']), colors)
                result = recolor_fitting(shape, ingot, r['fitting'], r['trim_corners'])
            elif 'processing' in r:
                result = recolor_processing(shape, colors, palette(image('tfc/powder/graphite.png')),
                                            r['processing'] == 'dirty_dust')
            elif 'smooth_ingot' in r:
                result = recolor_smooth(shape, source, image(r['smooth_ingot']), shape)
            else:
                result = recolor(shape, colors, fixed, ramp=ramp)
            if 'blend_reference' in r:
                result = blend(result, shape)
            elif blend_colors is not None:
                result = blend(result, recolor(shape, blend_colors, fixed, ramp=ramp))
            method = 'D smooth' if 'smooth_ingot' in r else 'gem sparkle' if r.get('sparkle') else 'L' if correction else 'source palette'
            records.append([relative,0,method,len(colors),len(palette(result,fixed)),len(fixed)])
        assert list(result.size) == r['size'],(relative,result.size,r['size'])
        target = args.output/relative
        target.parent.mkdir(parents=True,exist_ok=True)
        if 'palette' not in r:
            shutil.copyfile(REFERENCE/r['shape'],target)
        else:
            result.save(target,optimize=True)
        if 'animation' in r:
            sidecar = relative + '.mcmeta'
            sidecars.add(sidecar)
            metadata = (REFERENCE / r['animation']).read_bytes()
            (args.output / sidecar).write_bytes(metadata)
            installed = ASSETS / sidecar
            if not installed.exists() or installed.read_bytes() != metadata:
                differences.append(sidecar)
        current = load(ASSETS/relative) if (ASSETS/relative).exists() else None
        if current is None or current.size != result.size or current.tobytes() != result.tobytes():
            differences.append(relative)
    roots = ['tfc/textures/item/powder','tfcm/textures/item/metal','tfcm/textures/block/metal','tfc/textures/block/metal/smooth',
             'tfcm/textures/models/armor','tfcm/textures/entity/projectiles','tfcm/textures/item/ore_processing',
             'tfcm/textures/entity/horse/armor','tfc/textures/item/metal/rod','firmalife/textures/item/metal/rod']
    expected = {str(p.relative_to(ASSETS)) for directory in roots for p in (ASSETS/directory).rglob('*.png')}
    expected.update(str(path.relative_to(ASSETS)) for path in part_paths())
    expected.update(f'tfcm/textures/item/metal/ingot/{name}.png' for name in INTERMEDIATE_INGOTS)
    expected.update(f'tfc/textures/block/metal/smooth/{name}.png' for name in INTERMEDIATE_INGOTS)
    expected.update(f'tfcm/textures/item/metal/{form}/{metal}.png'
                    for form in BUTCHERY for metal in TOOL_SHAPES)
    expected.update(f'tfcm/textures/item/metal/{form}/{metal}.png'
                    for form in PROSPECTING for metal in PROSPECTING_SHAPES)
    expected.update(f'tfcm/textures/item/metal/{form}/{metal}.png'
                    for form in SCRAPING for metal in [*TOOL_METALS, *TOOL_SHAPES])
    expected.update(f'tfcm/textures/entity/horse/armor/horse_armor_{m}.png' for m in ARMOR_BASES)
    for metal in AD_ASTRA_METALS | NEOTERIC_METALS:
        expected.update(f'tfcm/textures/item/metal/{form}/{metal}.png' for form in STANDARD)
        expected.add(f'tfcm/textures/block/metal/block/{metal}.png')
        expected.add(f'tfc/textures/block/metal/smooth/{metal}.png')
    expected.update(f'tfcm/textures/item/ore_processing/{form}/{model.stem}.png'
                    for form in PROCESSING_FORMS
                    for model in (ASSETS/'tfcm/models/item/ore_processing'/form).glob('*.json'))
    expected.add('tfcm/textures/item/ore_processing/rocky_chunks/rock_overlay.png')
    expected.update(r['output'] for r in recipes if '/item/powder/' in r['output'])
    assert outputs == expected,{'missing':sorted(expected-outputs),'extra':sorted(outputs-expected)}
    assert len(ore_palettes) == 42
    args.output.mkdir(parents=True,exist_ok=True)
    with (args.output/'color-counts.csv').open('w',newline='') as f:
        writer = csv.writer(f)
        writer.writerow(['texture','frame','method','palette_colors','output_metal_colors','fixed_pixels'])
        writer.writerows(records)
    for r in recipes:
        if Path(r['output']).parent.name in PRESERVED_TFC_FORMS and Path(r['output']).stem in TFC_METALS:
            assert (args.output/r['output']).read_bytes()==(REFERENCE/r['shape']).read_bytes()
            if args.check:
                assert (ASSETS/r['output']).read_bytes()==(REFERENCE/r['shape']).read_bytes()
    if args.check and differences:
        raise SystemExit(f'{len(differences)} textures differ: {differences[:5]}')
    if args.apply:
        for relative in sorted(outputs | sidecars):
            (ASSETS/relative).parent.mkdir(parents=True,exist_ok=True)
            shutil.copyfile(args.output/relative,ASSETS/relative)
    print(f'{len(outputs)} textures; {len(differences)} pixel changes; '
          f'{"applied" if args.apply else "checked" if args.check else "staged"}.')


if __name__ == '__main__':
    main()
