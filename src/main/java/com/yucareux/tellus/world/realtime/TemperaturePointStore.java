package com.yucareux.tellus.world.realtime;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongList;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

/**
 * The grid points the players need a real-world temperature for, and when each was last fetched. Players share
 * the points they are near, so one temperature serves everyone in that area. Only the server thread uses it;
 * {@link #publish()} hands the readable {@link TemperatureField} to everyone else.
 */
final class TemperaturePointStore {
   // Air temperature drifts slowly, so half-hourly is plenty for snow or rain, melting and lake ice.
   static final long REFRESH_MS = 30L * 60L * 1000L;
   static final long RETRY_MS = 60L * 1000L;
   // A point keeps its last value through an outage this long; then the biome decides there again.
   static final long STALE_MS = 3L * 60L * 60L * 1000L;
   // A point nobody has been near this long is forgotten, along with its value.
   static final long FORGET_MS = 30L * 60L * 1000L;
   // Players mark their points every second; a point unmarked for longer has nobody near it right now.
   static final long WANTED_WINDOW_MS = 10L * 1000L;
   // Open-Meteo's free tier allows 600 calls a minute and 10,000 a day per address. These caps keep the
   // temperature fetches well inside both, leaving room for /tellus weather and real-time weather.
   static final int MAX_CALLS_PER_MINUTE = 60;
   static final int MAX_CALLS_PER_HOUR = 300;
   private static final long MINUTE_MS = 60L * 1000L;
   private static final long HOUR_MS = 60L * MINUTE_MS;
   private final Long2ObjectOpenHashMap<TemperaturePointStore.Entry> entries = new Long2ObjectOpenHashMap<>();
   private final ArrayDeque<Long> callTimes = new ArrayDeque<>();
   private int spacingBlocks;
   private boolean changed;

   int spacingBlocks() {
      return this.spacingBlocks;
   }

   int size() {
      return this.entries.size();
   }

   // A different spacing (a world with another scale) shares no points with the old one.
   void useSpacing(int spacingBlocks) {
      if (spacingBlocks != this.spacingBlocks) {
         this.spacingBlocks = spacingBlocks;
         this.entries.clear();
         this.changed = true;
      }
   }

   void clear() {
      if (!this.entries.isEmpty()) {
         this.changed = true;
      }

      this.entries.clear();
      this.spacingBlocks = 0;
   }

   // Marks the corners of every grid cell within radiusBlocks of the block, so the temperature is known wherever
   // the chunks around a player tick and right under the player's own feet.
   void want(int blockX, int blockZ, int radiusBlocks, long nowMs) {
      int spacing = this.spacingBlocks;
      if (spacing <= 0) {
         return;
      }

      int radius = Math.max(0, radiusBlocks);
      int minGridX = Math.floorDiv(blockX - radius, spacing);
      int maxGridX = Math.floorDiv(blockX + radius, spacing) + 1;
      int minGridZ = Math.floorDiv(blockZ - radius, spacing);
      int maxGridZ = Math.floorDiv(blockZ + radius, spacing) + 1;
      for (int gridZ = minGridZ; gridZ <= maxGridZ; gridZ++) {
         for (int gridX = minGridX; gridX <= maxGridX; gridX++) {
            this.entries.computeIfAbsent(TemperatureField.key(gridX, gridZ), unused -> new TemperaturePointStore.Entry()).wantedAtMs = nowMs;
         }
      }
   }

   // The points to fetch now, at most max and within the call caps: points nobody has a value for yet first, then
   // the oldest values. Points nobody is near right now wait until someone is.
   LongList takeDue(long nowMs, int max) {
      this.trimCallTimes(nowMs);
      int allowed = Math.min(max, Math.min(this.callsLeft(nowMs, MINUTE_MS, MAX_CALLS_PER_MINUTE), this.callsLeft(nowMs, HOUR_MS, MAX_CALLS_PER_HOUR)));
      LongArrayList due = new LongArrayList();
      if (allowed <= 0) {
         return due;
      }

      List<Long2ObjectMap.Entry<TemperaturePointStore.Entry>> candidates = new ArrayList<>();
      for (Long2ObjectMap.Entry<TemperaturePointStore.Entry> candidate : this.entries.long2ObjectEntrySet()) {
         TemperaturePointStore.Entry entry = candidate.getValue();
         if (!entry.inFlight
            && nowMs - entry.wantedAtMs <= WANTED_WINDOW_MS
            && (entry.data == null || nowMs - entry.data.updatedAtMs() >= REFRESH_MS)
            && (entry.attemptedAtMs == 0L || nowMs - entry.attemptedAtMs >= RETRY_MS)) {
            candidates.add(candidate);
         }
      }

      candidates.sort(Comparator.comparingLong(candidate -> {
         TemperaturePointStore.Entry entry = candidate.getValue();
         return entry.data == null ? Long.MIN_VALUE : entry.data.updatedAtMs();
      }));
      for (int i = 0; i < candidates.size() && due.size() < allowed; i++) {
         Long2ObjectMap.Entry<TemperaturePointStore.Entry> candidate = candidates.get(i);
         TemperaturePointStore.Entry entry = candidate.getValue();
         entry.inFlight = true;
         entry.attemptedAtMs = nowMs;
         due.add(candidate.getLongKey());
         this.callTimes.addLast(nowMs);
      }

      return due;
   }

   // spacingBlocks is the spacing the point was fetched at; a result from before a spacing change is not for this grid.
   void complete(long key, int spacingBlocks, TemperatureField.Point data) {
      TemperaturePointStore.Entry entry = spacingBlocks == this.spacingBlocks ? this.entries.get(key) : null;
      if (entry != null) {
         entry.inFlight = false;
         if (data != null && Float.isFinite(data.temperatureC())) {
            entry.data = data;
            this.changed = true;
         }
      }
   }

   void fail(long key, int spacingBlocks) {
      TemperaturePointStore.Entry entry = spacingBlocks == this.spacingBlocks ? this.entries.get(key) : null;
      if (entry != null) {
         entry.inFlight = false;
      }
   }

   // Forgets points nobody has been near for FORGET_MS and drops values older than STALE_MS.
   void expire(long nowMs) {
      Iterator<Long2ObjectMap.Entry<TemperaturePointStore.Entry>> iterator = this.entries.long2ObjectEntrySet().iterator();
      while (iterator.hasNext()) {
         TemperaturePointStore.Entry entry = iterator.next().getValue();
         if (!entry.inFlight && nowMs - entry.wantedAtMs > FORGET_MS) {
            if (entry.data != null) {
               this.changed = true;
            }

            iterator.remove();
         } else if (entry.data != null && nowMs - entry.data.updatedAtMs() > STALE_MS) {
            entry.data = null;
            this.changed = true;
         }
      }
   }

   // The readable field, or null when nothing changed since the last call.
   TemperatureField publish() {
      if (!this.changed) {
         return null;
      }

      this.changed = false;
      Long2ObjectOpenHashMap<TemperatureField.Point> points = new Long2ObjectOpenHashMap<>();
      for (Long2ObjectMap.Entry<TemperaturePointStore.Entry> entry : this.entries.long2ObjectEntrySet()) {
         if (entry.getValue().data != null) {
            points.put(entry.getLongKey(), entry.getValue().data);
         }
      }

      return points.isEmpty() ? TemperatureField.EMPTY : new TemperatureField(this.spacingBlocks, points);
   }

   private int callsLeft(long nowMs, long windowMs, int cap) {
      int recent = 0;
      for (Iterator<Long> iterator = this.callTimes.descendingIterator(); iterator.hasNext(); ) {
         if (nowMs - iterator.next() >= windowMs) {
            break;
         }

         recent++;
      }

      return cap - recent;
   }

   private void trimCallTimes(long nowMs) {
      while (!this.callTimes.isEmpty() && nowMs - this.callTimes.peekFirst() >= HOUR_MS) {
         this.callTimes.removeFirst();
      }
   }

   private static final class Entry {
      private TemperatureField.Point data;
      private long wantedAtMs;
      private long attemptedAtMs;
      private boolean inFlight;
   }
}
