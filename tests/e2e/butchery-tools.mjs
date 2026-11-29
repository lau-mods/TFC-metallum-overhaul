const { scenario, command, camera, screenshot, mct } = await import(process.env.HARNESS_E2E_LIB);

await scenario(async ({ clients }) => {
  const client = clients[0];
  command(client, 'gamemode creative');
  command(client, 'execute if entity @e[type=minecraft:item_frame] run kill @e[type=minecraft:item_frame]');
  command(client, 'execute if entity @e[type=tfc:cow] run kill @e[type=tfc:cow]');
  command(client, 'execute if entity @e[type=minecraft:item] run kill @e[type=minecraft:item]');
  command(client, 'fill -9 0 -8 9 9 5 minecraft:air');
  command(client, 'fill -9 0 -7 9 0 5 minecraft:smooth_stone');
  command(client, 'fill -8 1 5 8 8 5 minecraft:deepslate_tiles');
  command(client, 'time set day');
  command(client, 'gamerule sendCommandFeedback false');
  const metals = ['invar', 'titanium', 'netherite', 'tungsten_steel'];
  const parts = [
    'butcher_knife', 'butcher_knife_head', 'skinning_knife', 'skinning_knife_head',
    'bonesaw', 'bonesaw_head', 'gut_knife', 'gut_knife_head'
  ];
  let customModelData = 1;
  for (const [column] of metals.entries()) {
    for (const [row] of parts.entries()) {
      const x = -6 + column * 4;
      const y = 8 - row;
      command(client, `summon minecraft:item_frame ${x} ${y} 4.49 {Facing:2b,Fixed:1b,Invisible:1b,Item:{id:"tfcm:plant_block",count:1,components:{"minecraft:custom_model_data":${customModelData}}}}`);
      customModelData++;
    }
  }
  await camera(client, { x: 0.5, y: 4.7, z: -7, yaw: 0, pitch: 0 });
  await mct(client, 'wait', '--ticks', '20');
  screenshot(client, 'AC-F030-005', 'four-metal-tools-and-heads');
});
