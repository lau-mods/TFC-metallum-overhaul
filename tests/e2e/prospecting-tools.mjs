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

  const metals = [
    'copper', 'bismuth_bronze', 'black_bronze', 'bronze', 'wrought_iron',
    'steel', 'black_steel', 'blue_steel', 'red_steel',
    'invar', 'titanium', 'netherite', 'tungsten_steel'
  ];
  const parts = ['prospector_drill', 'prospector_drill_head'];
  for (let column = 0; column < metals.length; column++) {
    for (let row = 0; row < parts.length; row++) {
      const item = `tfcm:metal/${parts[row]}/${metals[column]}`;
      command(client, `item replace entity @s weapon.mainhand with ${item}`);
      await mct(client, 'inventory', 'held', '--wait', '5', '--type', item);
      const x = -6 + column;
      const y = 6 - row * 2;
      command(client, `summon minecraft:item_frame ${x} ${y} 5.49 {Facing:2b,Fixed:1b,Invisible:1b,Item:{id:"${item}",count:1}}`);
    }
  }
  command(client, 'item replace entity @s weapon.mainhand with minecraft:air');
  await settleCamera(client, { x: 0.5, y: 5, z: -8.5, yaw: 0, pitch: 0 });
  await screenshot(client, 'AC-F031-001', 'thirteen-metal-drills-and-heads');

  command(client, 'kill @e[type=minecraft:item_frame]');
  command(client, 'fill -7 1 3 7 7 3 minecraft:stone');
  command(client, 'setblock -4 4 2 tfcm:ore/poor_native_platinum/granite');
  command(client, 'setblock 0 4 2 tfcm:ore/normal_native_platinum/netherrack');
  command(client, 'setblock 4 4 2 tfcm:ore/rich_native_platinum/end_stone');
  command(client, 'item replace entity @s weapon.mainhand with tfcm:metal/prospector_drill/netherite');
  await settleCamera(client, { x: 0.5, y: 4, z: -5.5, yaw: 0, pitch: 0 });
  await mct(client, 'block', 'interact', '0', '4', '2');
  await mct(client, 'wait', '--ticks', '20');
  await screenshot(client, 'AC-F031-003', 'graded-host-variants-of-one-series');

  await enterDimension(client, 'minecraft:the_nether', 128.5, 120, 122.5);
  command(client, 'execute in minecraft:the_nether run forceload add 112 112 143 143');
  await mct(client, 'wait', '--ticks', '20');
  command(client, 'execute in minecraft:the_nether run fill 121 76 120 135 86 133 minecraft:air');
  command(client, 'execute in minecraft:the_nether run fill 121 76 120 135 76 133 minecraft:netherrack');
  command(client, 'execute in minecraft:the_nether run fill 123 77 131 133 84 131 minecraft:netherrack');
  command(client, 'execute in minecraft:the_nether run fill 123 84 130 133 84 130 minecraft:shroomlight');
  command(client, 'execute in minecraft:the_nether run setblock 125 80 130 tfcm:ore/normal_native_gold/netherrack');
  command(client, 'execute in minecraft:the_nether run setblock 131 80 130 tfcm:ore/normal_chromite/netherrack');
  command(client, 'item replace entity @s weapon.mainhand with tfcm:metal/prospector_drill/netherite');
  await mct(client, 'wait', '--ticks', '20');
  await settleCamera(client, { x: 128.5, y: 80, z: 123.5, yaw: 0, pitch: 0 });
  await mct(client, 'block', 'interact', '131', '80', '130');
  await mct(client, 'wait', '--ticks', '20');
  await screenshot(client, 'AC-F031-003', 'nether-tfc-and-firmalife-ores');
});
