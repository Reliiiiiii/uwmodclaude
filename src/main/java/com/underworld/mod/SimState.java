package com.underworld.mod;

import com.underworld.mod.core.SaveCodec;
import com.underworld.mod.core.Simulation;
import net.minecraft.world.PersistentState;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import org.slf4j.LoggerFactory;

public class SimState extends PersistentState {
   public Simulation sim;
   public byte[] unreadable;
   public int originY;
   public long lastTime;
   public long ticks;

   public static SimState get(MinecraftServer server) {
      return (SimState)server.getOverworld().getPersistentStateManager().getOrCreate(SimState::read, SimState::new, "underworld");
   }

   private static SimState read(NbtCompound nbt) {
      SimState s = new SimState();
      if (nbt.contains("sim")) {
         byte[] data = nbt.getByteArray("sim");

         try {
            s.sim = SaveCodec.load(data);
         } catch (RuntimeException var4) {
            s.unreadable = data;
            LoggerFactory.getLogger("underworld").error("City save is unreadable; keeping it untouched", var4);
         }
      }

      s.originY = nbt.getInt("y");
      s.lastTime = nbt.getLong("lastTime");
      s.ticks = nbt.getLong("ticks");
      return s;
   }

   public NbtCompound writeNbt(NbtCompound nbt) {
      if (this.sim != null) {
         nbt.putByteArray("sim", SaveCodec.save(this.sim));
      } else if (this.unreadable != null) {
         nbt.putByteArray("sim", this.unreadable);
      }

      nbt.putInt("y", this.originY);
      nbt.putLong("lastTime", this.lastTime);
      nbt.putLong("ticks", this.ticks);
      return nbt;
   }
}
