package com.underworld.mod;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.underworld.mod.core.CityPlan;
import com.underworld.mod.core.Npc;
import com.underworld.mod.core.Relationship;
import com.underworld.mod.core.Shop;
import com.underworld.mod.core.Simulation;
import com.underworld.mod.core.Types;
import java.util.Locale;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.command.CommandManager;
import net.minecraft.util.math.Vec3d;
import net.minecraft.text.Text;
import net.minecraft.server.network.ServerPlayerEntity;

final class Commands {
   private Commands() {
   }

   static void register(CommandDispatcher<ServerCommandSource> d) {
      d.register(
         ((((((((((((((((CommandManager.literal(
                                                               "uw"
                                                            )
                                                            .then(
                                                               ((CommandManager.literal("start")
                                                                        .requires(s -> s.hasPermissionLevel(2)))
                                                                     .executes(c -> start(c, false)))
                                                                  .then(CommandManager.literal("confirm").executes(c -> start(c, true)))
                                                            ))
                                                         .then(
                                                            simple(
                                                               "status",
                                                               (c, s, lot) -> String.format(
                                                                     Locale.ROOT,
                                                                     "Day %d %02d:%02d | cash %d | reputation %.0f | clean %d | orders %d | suspicion %.0f",
                                                                     s.day() + 1L,
                                                                     s.minuteOfDay() / 60,
                                                                     s.minuteOfDay() % 60,
                                                                     s.shop.cash,
                                                                     s.shop.reputation,
                                                                     s.shop.cleanliness,
                                                                     s.shop.orders.size(),
                                                                     s.underground.suspicion
                                                                  )
                                                            )
                                                         ))
                                                      .then(simple("npcs", (c, s, lot) -> {
                                                         StringBuilder b = new StringBuilder();

                                                         for (Npc n : s.npcs) {
                                                            b.append(n.id)
                                                               .append(". ")
                                                               .append(n.name)
                                                               .append(" (")
                                                               .append(n.job)
                                                               .append(", ")
                                                               .append(n.activity)
                                                               .append(")\n");
                                                         }

                                                         return b.toString().trim();
                                                      })))
                                                   .then(
                                                      simple(
                                                         "help",
                                                         (c, s, lot) -> "Underworld commands: /uw status, /uw npcs, /uw citizen <id>, /uw profile <id>, /uw report, /uw restock <pizza> <amount>, /uw price <pizza> <amount>, /uw toggle <pizza>, /uw cook, /uw clean, /uw upgrade, /uw hire <id>, /uw raise <id>, /uw job, /uw deliver. Start a new city with /uw start."
                                                      )
                                                   ))
                                                .then(
                                                   withPerson(
                                                      "citizen",
                                                      (c, s, lot) -> {
                                                         Npc n = s.npc(person(c));
                                                         Relationship r = s.relation(0, n.id);
                                                         String home = s.city.lots.get(n.home).kind().name().toLowerCase(Locale.ROOT);
                                                         String work = s.city.lots.get(n.work).kind().name().toLowerCase(Locale.ROOT);
                                                         String memories = n.memories.isEmpty()
                                                            ? "none"
                                                            : n.memories.stream().map(m -> m.kind()).distinct().reduce((a, b) -> a + ", " + b).orElse("none");
                                                         return String.format(
                                                            Locale.ROOT,
                                                            "%s, age %d | %s | %s / %s | home: %s, work: %s | hunger %.0f, energy %.0f, social %.0f, comfort %.0f, happiness %.0f, stress %.0f | cash %d, loyalty %d, visits %d | relationship: %s | memories: %s",
                                                            n.name,
                                                            n.age,
                                                            n.job,
                                                            n.mood,
                                                            n.activity,
                                                            home,
                                                            work,
                                                            n.hunger,
                                                            n.energy,
                                                            n.social,
                                                            n.comfort,
                                                            n.happiness,
                                                            n.stress,
                                                            n.money,
                                                            n.loyalty,
                                                            n.visits,
                                                            r.level(),
                                                            memories
                                                         );
                                                      }
                                                   )
                                                ))
                                             .then(
                                                simple(
                                                   "report",
                                                   (c, s, lot) -> s.shop.reports.isEmpty()
                                                         ? "No business day has closed yet."
                                                         : s.shop.reports.get(s.shop.reports.size() - 1).toString()
                                                )
                                             ))
                                          .then(withPerson("profile", (c, s, lot) -> {
                                             Npc n = s.npc(person(c));
                                             Relationship r = s.relation(0, n.id);
                                             String known = r.familiarity >= 20.0 ? " | likes " + n.favourite + " | " + n.traits : "";
                                             return n.name + " | " + n.job + " | " + n.activity + " | " + n.mood + " | " + r.level() + known;
                                          })))
                                       .then(withPerson("hire", (c, s, lot) -> s.hire(person(c)) ? "Hired." : "They can't be hired.")))
                                    .then(withPerson("raise", (c, s, lot) -> s.giveRaise(person(c)) ? "Raise given." : "That person does not work for you.")))
                                 .then(
                                    CommandManager.literal("restock")
                                       .then(
                                          CommandManager.argument("pizza", StringArgumentType.word())
                                             .then(
                                                CommandManager.argument("amount", IntegerArgumentType.integer(1, 64))
                                                   .executes(
                                                      c -> run(
                                                            c,
                                                            (x, s, lot) -> s.shop.restock(pizza(x), IntegerArgumentType.getInteger(x, "amount"))
                                                                  ? "Restocked."
                                                                  : "Not enough cash or unknown pizza."
                                                         )
                                                   )
                                             )
                                       )
                                 ))
                              .then(
                                 CommandManager.literal("price")
                                    .then(
                                       CommandManager.argument("pizza", StringArgumentType.word())
                                          .then(CommandManager.argument("amount", IntegerArgumentType.integer(1, 100)).executes(c -> run(c, (x, s, lot) -> {
                                                s.shop.price.put(pizza(x), IntegerArgumentType.getInteger(x, "amount"));
                                                return "Price updated.";
                                             })))
                                    )
                              ))
                           .then(
                              CommandManager.literal("toggle")
                                 .then(CommandManager.argument("pizza", StringArgumentType.word()).executes(c -> run(c, (x, s, lot) -> {
                                       Types.Pizza p = pizza(x);
                                       if (!s.shop.enabled.remove(p)) {
                                          s.shop.enabled.add(p);
                                       }

                                       return "Menu: " + s.shop.enabled;
                                    })))
                           ))
                        .then(simple("cook", (c, s, lot) -> {
                           if (!inShop(s, lot)) {
                              return "You need to be in the pizza shop.";
                           } else if (s.shop.orders.stream().noneMatch(o -> o.state == Shop.State.WAITING)) {
                              return "No orders waiting.";
                           } else {
                              s.cook(2.0, 100);
                              return "The pizza is ready.";
                           }
                        })))
                     .then(simple("clean", (c, s, lot) -> {
                        if (!inShop(s, lot)) {
                           return "You need to be in the pizza shop.";
                        } else {
                           s.clean(20);
                           return "Cleanliness " + s.shop.cleanliness;
                        }
                     })))
                  .then(simple("upgrade", (c, s, lot) -> s.shop.upgradeDecoration() ? "Redecorated." : "Not possible.")))
               .then(simple("job", (c, s, lot) -> s.underground.accept(s, lot))))
            .then(simple("deliver", (c, s, lot) -> s.underground.deliver(s, lot)))
      );
   }

   private static int start(CommandContext<ServerCommandSource> c, boolean overwrite) throws CommandSyntaxException {
      ServerPlayerEntity player = ((ServerCommandSource)c.getSource()).getPlayerOrThrow();
      SimState state = SimState.get(((ServerCommandSource)c.getSource()).getServer());
      if (state.sim != null) {
         return say(c, "This world already has a city.");
      } else if (state.unreadable != null) {
         return say(c, "This world has a city save that could not be read. Nothing was changed; see latest.log.");
      } else {
         return !UnderworldMod.start(player, state, overwrite)
            ? say(c, "The area around 0,0 is not bare flat grass. Use a new Superflat world, or /uw start confirm to overwrite whatever is there.")
            : say(c, "Welcome to Underworld City. The pizza shop is in front of you.");
      }
   }

   private static int say(CommandContext<ServerCommandSource> c, String text) {
      ((ServerCommandSource)c.getSource()).sendFeedback(() -> Text.literal(text), false);
      return 1;
   }

   private static int run(CommandContext<ServerCommandSource> c, Commands.Action action) {
      SimState state = SimState.get(((ServerCommandSource)c.getSource()).getServer());
      if (state.sim == null) {
         return say(c, "Run /uw start first.");
      } else {
         Vec3d pos = ((ServerCommandSource)c.getSource()).getPosition();
         int lot = -1;

         for (CityPlan.Lot l : state.sim.city.lots) {
            if (pos.x >= (double)l.x()
               && pos.x < (double)(l.x() + 20)
               && pos.z >= (double)l.z()
               && pos.z < (double)(l.z() + 20 + 2)) {
               lot = l.id();
            }
         }

         String result;
         try {
            result = action.run(c, state.sim, lot);
         } catch (IndexOutOfBoundsException | IllegalArgumentException var7) {
            result = "Unknown pizza or resident.";
         }

         state.markDirty();
         return say(c, result);
      }
   }

   private static LiteralArgumentBuilder<ServerCommandSource> simple(String name, Commands.Action a) {
      return CommandManager.literal(name).executes(c -> run(c, a));
   }

   private static LiteralArgumentBuilder<ServerCommandSource> withPerson(String name, Commands.Action a) {
      return CommandManager.literal(name)
         .then(CommandManager.argument("id", IntegerArgumentType.integer(1)).executes(c -> run(c, a)));
   }

   private static int person(CommandContext<ServerCommandSource> c) {
      return IntegerArgumentType.getInteger(c, "id");
   }

   private static Types.Pizza pizza(CommandContext<ServerCommandSource> c) {
      return Types.Pizza.valueOf(StringArgumentType.getString(c, "pizza").toUpperCase(Locale.ROOT));
   }

   private static boolean inShop(Simulation s, int lot) {
      return lot == s.city.first(CityPlan.Kind.PIZZA).id();
   }

   private interface Action {
      String run(CommandContext<ServerCommandSource> var1, Simulation var2, int var3);
   }
}
