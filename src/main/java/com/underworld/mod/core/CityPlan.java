package com.underworld.mod.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

public final class CityPlan {
   public static final int CELL = 32;
   public static final int LOT = 20;
   public static final int COLS = 5;
   public static final int ROWS = 4;
   public final List<CityPlan.Lot> lots = new ArrayList<>();
   public final List<CityPlan.Node> nodes = new ArrayList<>();
   private final Map<Integer, List<Integer>> edges = new HashMap<>();
   private static final CityPlan.Kind[][] LAYOUT = new CityPlan.Kind[][]{
      {CityPlan.Kind.APARTMENT, CityPlan.Kind.HOUSE, CityPlan.Kind.PARK, CityPlan.Kind.OFFICE, CityPlan.Kind.OFFICE},
      {CityPlan.Kind.HOUSE, CityPlan.Kind.APARTMENT, CityPlan.Kind.PIZZA, CityPlan.Kind.SHOP, CityPlan.Kind.OFFICE},
      {CityPlan.Kind.APARTMENT, CityPlan.Kind.PARKING, CityPlan.Kind.BAR, CityPlan.Kind.PARK, CityPlan.Kind.POLICE},
      {CityPlan.Kind.HOUSE, CityPlan.Kind.SHOP, CityPlan.Kind.HIDEOUT, CityPlan.Kind.WAREHOUSE, CityPlan.Kind.WAREHOUSE}
   };
   private static final String[] DISTRICTS = new String[]{"Residential", "Residential", "Commercial", "Downtown", "Downtown"};

   public CityPlan() {
      for (int r = 0; r <= 4; r++) {
         for (int c = 0; c <= 5; c++) {
            this.node(c * 32, r * 32);
         }
      }

      for (int r = 0; r <= 4; r++) {
         for (int c = 0; c <= 5; c++) {
            if (r < 4) {
               this.link(r * 6 + c, (r + 1) * 6 + c);
            }
         }
      }

      for (int r = 0; r <= 4; r++) {
         for (int cx = 0; cx < 5; cx++) {
            int west = r * 6 + cx;
            int east = west + 1;
            if (r == 0) {
               this.link(west, east);
            } else {
               int lr = r - 1;
               int id = this.lots.size();
               int curb = this.node(cx * 32 + 16, r * 32);
               int door = this.node(cx * 32 + 16, r * 32 - 6);
               this.link(west, curb);
               this.link(curb, east);
               this.link(curb, door);
               CityPlan.Kind k = LAYOUT[lr][cx];
               String district = lr == 3 && cx >= 3
                  ? "Industrial"
                  : (k == CityPlan.Kind.POLICE ? "Police" : (k == CityPlan.Kind.BAR ? "Entertainment" : DISTRICTS[cx]));
               String title = k.name().charAt(0) + k.name().substring(1).toLowerCase(Locale.ROOT);
               this.lots.add(new CityPlan.Lot(id, k, title + " " + (id + 1), district, cx * 32 + 6, lr * 32 + 6, door));
            }
         }
      }
   }

   private int node(int x, int z) {
      this.nodes.add(new CityPlan.Node(this.nodes.size(), x, z));
      return this.nodes.size() - 1;
   }

   private void link(int a, int b) {
      this.edges.computeIfAbsent(a, k -> new ArrayList<>()).add(b);
      this.edges.computeIfAbsent(b, k -> new ArrayList<>()).add(a);
   }

   public List<CityPlan.Lot> ofKind(CityPlan.Kind k) {
      return this.lots.stream().filter(l -> l.kind() == k).toList();
   }

   public CityPlan.Lot first(CityPlan.Kind k) {
      return this.ofKind(k).get(0);
   }

   public double distance(int a, int b) {
      CityPlan.Node p = this.nodes.get(a);
      CityPlan.Node q = this.nodes.get(b);
      return Math.hypot((double)(p.x() - q.x()), (double)(p.z() - q.z()));
   }

   public List<Integer> path(int from, int to, Set<Long> blocked) {
      Map<Integer, Double> cost = new HashMap<>();
      Map<Integer, Integer> parent = new HashMap<>();
      PriorityQueue<double[]> open = new PriorityQueue<>((a, b) -> Double.compare(a[1], b[1]));
      cost.put(from, 0.0);
      open.add(new double[]{(double)from, this.distance(from, to)});

      while (!open.isEmpty()) {
         int cur = (int)open.poll()[0];
         if (cur == to) {
            LinkedList<Integer> out = new LinkedList<>();

            for (int n = to; n != from; n = parent.get(n)) {
               out.addFirst(n);
            }

            return new ArrayList<>(out);
         }

         for (int next : this.edges.getOrDefault(cur, List.of())) {
            if (!blocked.contains(edgeKey(cur, next))) {
               double g = cost.get(cur) + this.distance(cur, next);
               if (g < cost.getOrDefault(next, Double.MAX_VALUE)) {
                  cost.put(next, g);
                  parent.put(next, cur);
                  open.add(new double[]{(double)next, g + this.distance(next, to)});
               }
            }
         }
      }

      return new ArrayList<>();
   }

   public static long edgeKey(int a, int b) {
      return (long)Math.min(a, b) << 32 | (long)Math.max(a, b);
   }

   public static enum Kind {
      PIZZA,
      APARTMENT,
      HOUSE,
      OFFICE,
      WAREHOUSE,
      PARK,
      POLICE,
      SHOP,
      BAR,
      HIDEOUT,
      PARKING;
   }

   public static record Lot(int id, CityPlan.Kind kind, String name, String district, int x, int z, int door) {
   }

   public static record Node(int id, int x, int z) {
   }
}
