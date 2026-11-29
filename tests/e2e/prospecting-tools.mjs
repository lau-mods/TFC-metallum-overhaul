const { scenario, command, camera, screenshot, waitFor, mct } = await import(process.env.HARNESS_E2E_LIB);

async function settleCamera(client, position) {
  await camera(client, position);
  await mct(client, 'wait', '--ticks', '20');
  await camera(client, position);
}

async function enterDimension(client, dimension, x, y, z) {
  command(client, `execute in ${dimension} run teleport @s ${x} ${y} ${z} 0 0`);
  const world = await waitFor(
    () => mct(client, 'status', 'world'),
    value => value.dimension === dimension,
    30000,
    500
  );
  if (world.dimension !== dimension) {
    throw new Error(`Expected ${dimension}, found ${world.dimension}`);
  }
  await mct(client, 'wait', '--ticks', '40');
}

await scenario(async ({ clients }) => {
  const client = clients[0];
  command(client, 'gamemode creative');
  command(client, 'execute if entity @e[type=minecraft:item_frame] run kill @e[type=minecraft:item_frame]');
  command(client, 'execute if entity @e[type=minecraft:item] run kill @e[type=minecraft:item]');
  command(client, 'fill -14 0 -12 14 42 12 minecraft:air');
  command(client, 'fill -14 0 -12 14 0 12 minecraft:smooth_stone');
  command(client, 'fill -10 1 6 10 9 6 minecraft:deepslate_tiles');
  command(client, 'time set day');
  command(client, 'gamerule sendCommandFeedback false');
  command(client, 'effect give @s minecraft:night_vision infinite 0 true');

  const metals = ['invar', 'titanium', 'netherite', 'tungsten_steel'];
  const parts = [
    'prospector_hammer', 'prospector_hammer_head',
    'prospector_drill', 'prospector_drill_head',
    'mineral_prospector', 'mineral_prospector_head'
  ];
  for (let column = 0; column < metals.length; column++) {
    for (let row = 0; row < parts.length; row++) {
      const item = `tfcm:metal/${parts[row]}/${metals[column]}`;
      command(client, `item replace entity @s weapon.mainhand with ${item}`);
      await mct(client, 'inventory', 'held', '--wait', '5', '--type', item);
      const x = -7.5 + column * 5;
      const y = 8 - row;
      command(client, `summon minecraft:item_frame ${x} ${y} 5.49 {Facing:2b,Fixed:1b,Invisible:1b,Item:{id:"${item}",count:1}}`);
    }
  }
  command(client, 'item replace entity @s weapon.mainhand with minecraft:air');
  await settleCamera(client, { x: 0.5, y: 5, z: -8.5, yaw: 0, pitch: 0 });
  await screenshot(client, 'AC-F031-001', 'four-metal-tools-and-heads');

  await mct(client, 'input', 'key', 'press', 'e');
  await mct(client, 'gui', 'wait-open');
  const layout = await mct(client, 'gui', 'layout');
  await mct(client, 'input', 'click', String(Math.round(layout.scaledWidth - 90)),
    String(Math.round(layout.scaledHeight - 12)));
  await mct(client, 'input', 'type', '@tfcm prospector');
  await mct(client, 'wait', '--ticks', '20');
  await screenshot(client, 'AC-F031-001', 'jei-prospecting-tool-models');
  await mct(client, 'gui', 'close');

  command(client, 'kill @e[type=minecraft:item_frame]');
  command(client, 'fill -7 1 3 7 7 3 minecraft:stone');
  command(client, 'setblock -4 4 2 tfcm:ore/poor_native_platinum/granite');
  command(client, 'setblock 0 4 2 tfcm:ore/normal_native_platinum/netherrack');
  command(client, 'setblock 4 4 2 tfcm:ore/rich_native_platinum/end_stone');
  command(client, 'item replace entity @s weapon.mainhand with tfcm:metal/prospector_hammer/netherite');
  await settleCamera(client, { x: 0.5, y: 4, z: -5.5, yaw: 0, pitch: 0 });
  await mct(client, 'block', 'interact', '0', '4', '2');
  await mct(client, 'wait', '--ticks', '20');
  await screenshot(client, 'AC-F031-005', 'graded-host-variants-of-one-series');

  command(client, 'fill -7 2 2 7 6 2 minecraft:deepslate_tiles');
  command(client, 'setblock -5 4 1 tfcm:ore/quartz/granite');
  command(client, 'setblock -2 4 1 tfcm:ore/fluorite/netherrack');
  command(client, 'setblock 1 4 1 tfcm:ore/carobbiite/end_stone');
  command(client, 'setblock 4 4 1 tfcm:ore/amethyst/end_stone');
  command(client, 'item replace entity @s weapon.mainhand with tfcm:metal/mineral_prospector/titanium');
  await settleCamera(client, { x: 0.5, y: 4, z: -5.5, yaw: 0, pitch: 0 });
  await mct(client, 'block', 'interact', '-5', '4', '1');
  await mct(client, 'wait', '--ticks', '20');
  await screenshot(client, 'AC-F031-006', 'mineral-inclusions-and-metal-exclusion');

  command(client, 'fill 14 0 -4 26 10 18 minecraft:air');
  command(client, 'fill 14 0 -4 26 0 18 minecraft:smooth_stone');
  command(client, 'fill 16 1 6 24 9 6 minecraft:stone');
  command(client, 'setblock 17 5 6 tfcm:ore/poor_native_platinum/granite');
  command(client, 'setblock 23 5 6 tfcm:ore/rich_native_platinum/end_stone');
  command(client, 'setblock 20 5 16 tfcm:ore/normal_native_platinum/granite');
  command(client, 'item replace entity @s weapon.mainhand with tfcm:metal/prospector_hammer/titanium');
  await settleCamera(client, { x: 20.5, y: 5, z: -2.5, yaw: 0, pitch: 0 });
  await mct(client, 'block', 'interact', '20', '5', '6');
  await mct(client, 'wait', '--ticks', '20');
  await screenshot(client, 'AC-F031-004', 'changed-config-wall-displacement');

  command(client, 'fill 4 32 -2 8 32 2 minecraft:stone');
  command(client, 'setblock 4 32 0 tfcm:ore/poor_native_platinum/granite');
  command(client, 'setblock 8 32 0 tfcm:ore/rich_native_platinum/end_stone');
  command(client, 'setblock 6 7 0 tfcm:ore/normal_native_platinum/granite');
  command(client, 'item replace entity @s weapon.mainhand with tfcm:metal/prospector_drill/titanium');
  await settleCamera(client, { x: 6.5, y: 35, z: 0.5, yaw: 0, pitch: 90 });
  await mct(client, 'block', 'interact', '6', '32', '0');
  await mct(client, 'wait', '--ticks', '20');
  await screenshot(client, 'AC-F031-004', 'changed-config-floor-displacement');

  command(client, 'fill -26 1 -6 -14 44 6 minecraft:air');
  command(client, 'fill -24 18 -4 -16 18 4 minecraft:deepslate_tiles');
  command(client, 'setblock -23 18 0 tfcm:ore/quartz/netherrack');
  command(client, 'setblock -17 18 0 tfcm:ore/quartz/end_stone');
  command(client, 'setblock -20 43 0 tfcm:ore/quartz/granite');
  command(client, 'item replace entity @s weapon.mainhand with tfcm:metal/mineral_prospector/titanium');
  await settleCamera(client, { x: -19.5, y: 13, z: 0.5, yaw: 0, pitch: -90 });
  await mct(client, 'block', 'interact', '-20', '18', '0');
  await mct(client, 'wait', '--ticks', '20');
  await screenshot(client, 'AC-F031-004', 'changed-config-ceiling-displacement');

  await enterDimension(client, 'minecraft:the_nether', 128.5, 120, 122.5);
  command(client, 'execute in minecraft:the_nether run forceload add 112 112 143 143');
  await mct(client, 'wait', '--ticks', '20');
  command(client, 'execute in minecraft:the_nether run fill 121 76 120 135 86 133 minecraft:air');
  command(client, 'execute in minecraft:the_nether run fill 121 76 120 135 76 133 minecraft:netherrack');
  command(client, 'execute in minecraft:the_nether run fill 123 77 131 133 84 131 minecraft:netherrack');
  command(client, 'execute in minecraft:the_nether run fill 123 84 130 133 84 130 minecraft:shroomlight');
  command(client, 'execute in minecraft:the_nether run setblock 125 80 130 tfcm:ore/normal_native_gold/netherrack');
  command(client, 'execute in minecraft:the_nether run setblock 131 80 130 tfcm:ore/normal_chromite/netherrack');
  command(client, 'item replace entity @s weapon.mainhand with tfcm:metal/prospector_hammer/netherite');
  await mct(client, 'wait', '--ticks', '20');
  await settleCamera(client, { x: 128.5, y: 80, z: 123.5, yaw: 0, pitch: 0 });
  await mct(client, 'block', 'interact', '131', '80', '130');
  await mct(client, 'wait', '--ticks', '20');
  await screenshot(client, 'AC-F031-007', 'nether-tfc-and-firmalife-ores');

  command(client, 'execute in minecraft:the_end run forceload add 240 240 271 271');
  await mct(client, 'wait', '--ticks', '20');
  command(client, 'execute in minecraft:the_end run fill 249 79 248 263 89 261 minecraft:air');
  command(client, 'execute in minecraft:the_end run fill 249 79 248 263 79 261 minecraft:end_stone');
  command(client, 'execute in minecraft:the_end run fill 251 80 259 261 87 259 minecraft:end_stone');
  command(client, 'execute in minecraft:the_end run fill 251 87 258 261 87 258 minecraft:sea_lantern');
  command(client, 'execute in minecraft:the_end run setblock 256 83 258 tfcm:ore/normal_native_gold/end_stone');
  await mct(client, 'wait', '--ticks', '20');
  await enterDimension(client, 'minecraft:the_end', 256.5, 80, 251.5);
  await settleCamera(client, { x: 256.5, y: 80, z: 251.5, yaw: 0, pitch: 0 });
  await mct(client, 'block', 'interact', '256', '83', '258');
  await mct(client, 'wait', '--ticks', '20');
  await screenshot(client, 'AC-F031-007', 'end-stone-ore-in-the-end');
});
