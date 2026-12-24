package com.underworld.mod;

import com.underworld.mod.core.CityPlan;
import com.underworld.mod.core.Npc;
import com.underworld.mod.core.Simulation;
import com.underworld.mod.core.Types;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.block.Blocks;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.server.MinecraftServer;

public class UnderworldMod implements ModInitializer {
   private static final double VIEW = 64.0;
   private static final int MAX_BODIES = 30;
   public static final EntityType<NpcEntity> NPC = FabricEntityTypeBuilder.create(SpawnGroup.MISC, NpcEntity::new)
      .dimensions(EntityDimensions.fixed(0.6F, 1.95F))
      .disableSummon()
      .build();
   private final Map<Integer, NpcEntity> bodies = new HashMap<>();
   private boolean autoStartTried;

   public void onInitialize() {
      Registry.register(Registries.ENTITY_TYPE, new Identifier("underworld", "npc"), NPC);
      FabricDefaultAttributeRegistry.register(NPC, MobEntity.createMobAttributes().add(EntityAttributes.GENERIC_FOLLOW_RANGE, 48.0));
      CommandRegistrationCallback.EVENT.register((CommandRegistrationCallback)(dispatcher, access, env) -> Commands.register(dispatcher));
      ServerTickEvents.END_SERVER_TICK.register(this::autoStart);
      ServerTickEvents.END_SERVER_TICK.register(this::tick);
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)server -> {
         this.bodies.clear();
         this.autoStartTried = false;
      });
   }

   /** Builds the city the first time a player is in a world without one. Never overwrites terrain. */
   private void autoStart(MinecraftServer server) {
      if (this.autoStartTried || server.getPlayerManager().getPlayerList().isEmpty()) {
         return;
      }

      this.autoStartTried = true;
      SimState state = SimState.get(server);
      if (state.sim != null) {
         return;
      }

      ServerPlayerEntity player = server.getPlayerManager().getPlayerList().get(0);
      if (state.unreadable != null) {
         player.sendMessage(Text.literal("The city save could not be read. Nothing was changed; see latest.log."), false);
      } else if (start(player, state, false)) {
         player.sendMessage(Text.literal("Welcome to Underworld City. The pizza shop is in front of you."), false);
         player.sendMessage(Text.literal("First step: right-click a resident to talk to them."), false);
      } else {
         player.sendMessage(Text.literal("No city was built: the area around 0,0 is not bare flat grass. Create a new Superflat world."), false);
      }
   }

   private void tick(MinecraftServer server) {
      SimState state = SimState.get(server);
      if (state.sim != null) {
         ServerWorld world = server.getOverworld();
         long now = world.getTimeOfDay();
         long delta = now - state.lastTime;
         if (delta < 0L) {
            delta = Math.floorMod(delta, 24000L);
         }

         state.lastTime = now;
         state.ticks = state.ticks + Math.min(delta, 24000L) * 60L;

         for (int i = 0; i < 100 && state.ticks >= 1000L; i++) {
            state.ticks -= 1000L;
            state.sim.step();
            state.markDirty();
         }

         if (server.getTicks() % 10 == 0) {
            this.updateBodies(world, state);
         }
      }
   }

   private void updateBodies(ServerWorld world, SimState state) {
      Simulation sim = state.sim;

      for (Npc n : sim.npcs) {
         CityPlan.Node node = sim.city.nodes.get(n.node);
         double x = (double)(node.x() + n.id % 5 - 2) + 0.5;
         double z = (double)(node.z() + n.id / 5 % 3) + 0.5;
         double y = (double)(state.originY + 1);
         boolean indoorsAsleep = n.activity == Types.Activity.SLEEP && n.node == n.destination;
         ServerPlayerEntity player = world.getPlayers().isEmpty() ? null : (ServerPlayerEntity)world.getPlayers().get(0);
         boolean visible = !indoorsAsleep && player != null && player.squaredDistanceTo(x, y, z) < 4096.0;
         NpcEntity body = this.bodies.get(n.id);
         if (body != null && body.isRemoved()) {
            this.bodies.remove(n.id);
            body = null;
         }

         if (!visible) {
            if (body != null) {
               body.discard();
               this.bodies.remove(n.id);
            }
         } else if (body == null) {
            if (this.bodies.size() < 30) {
               body = new NpcEntity(NPC, world);
               body.npcId = n.id;
               body.setCustomName(Text.literal(n.name));
               body.refreshPositionAndAngles(x, y, z, 0.0F, 0.0F);
               if (world.spawnEntity(body)) {
                  this.bodies.put(n.id, body);
               }
            }
         } else if (body.squaredDistanceTo(x, y, z) > 576.0) {
            body.refreshPositionAndAngles(x, y, z, body.getYaw(), 0.0F);
         } else {
            body.getNavigation().startMovingTo(x, y, z, 0.6);
         }
      }
   }

   private static boolean isBareGround(ServerWorld world, int y) {
      BlockPos.Mutable pos = new BlockPos.Mutable();

      for (int x = -4; x <= 164; x++) {
         for (int z = -4; z <= 132; z++) {
            world.getChunk(x >> 4, z >> 4);
            if (world.getTopY(Heightmap.Type.WORLD_SURFACE, x, z) - 1 != y || !world.getBlockState(pos.set(x, y, z)).isOf(Blocks.GRASS_BLOCK)) {
               return false;
            }
         }
      }

      return true;
   }

   static boolean start(ServerPlayerEntity player, SimState state, boolean overwrite) {
      ServerWorld world = player.getServer().getOverworld();
      world.getChunk(0, 0);
      int y = world.getTopY(Heightmap.Type.WORLD_SURFACE, 0, 0) - 1;
      if (!overwrite && !isBareGround(world, y)) {
         return false;
      } else {
         state.originY = y;
         state.sim = Simulation.create(world.getSeed(), 30);
         CityBuilder.build(world, state.sim.city, state.originY);
         world.setTimeOfDay(0L);
         state.lastTime = 0L;
         state.ticks = 0L;
         CityPlan.Node door = state.sim.city.nodes.get(state.sim.door(state.sim.city.first(CityPlan.Kind.PIZZA).id()));
         player.teleport(world, (double)door.x() + 0.5, (double)(state.originY + 1), (double)door.z() + 0.5, 180.0F, 0.0F);
         state.markDirty();
         return true;
      }
   }
}
