package com.underworld.mod;

import net.minecraft.util.Hand;
import net.minecraft.util.ActionResult;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import net.minecraft.text.Text;

public class NpcEntity extends PathAwareEntity {
   public int npcId;

   public NpcEntity(EntityType<? extends PathAwareEntity> type, World world) {
      super(type, world);
      this.setInvulnerable(true);
   }

   public boolean shouldSave() {
      return false;
   }

   protected ActionResult interactMob(PlayerEntity player, Hand hand) {
      if (hand == Hand.MAIN_HAND && !this.getWorld().isClient && this.npcId > 0) {
         SimState state = SimState.get(this.getServer());
         if (state.sim != null) {
            String line = state.sim.talk(this.npcId);
            player.sendMessage(Text.literal(state.sim.npc(this.npcId).name + ": " + line), false);
            state.markDirty();
         }
      }

      return ActionResult.success(this.getWorld().isClient);
   }
}
