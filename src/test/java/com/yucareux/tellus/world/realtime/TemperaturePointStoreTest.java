package com.yucareux.tellus.world.realtime;

import it.unimi.dsi.fastutil.longs.LongList;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TemperaturePointStoreTest {
   private static final int SPACING = 1000;
   private static final long START = 1_000_000_000L;

   @Test
   void aPlayerInTheMiddleOfACellNeedsItsFourCorners() {
      TemperaturePointStore store = store();
      store.want(500, 500, 200, START);
      assertEquals(4, store.size());
   }

   @Test
   void aPlayerNearACornerNeedsNinePoints() {
      TemperaturePointStore store = store();
      store.want(990, 990, 200, START);
      assertEquals(9, store.size());
   }

   @Test
   void playersCloseTogetherSharePoints() {
      TemperaturePointStore store = store();
      store.want(400, 400, 100, START);
      store.want(600, 600, 100, START);
      assertEquals(4, store.size());
   }

   @Test
   void fetchedPointsAreNotDueAgainUntilTheRefresh() {
      TemperaturePointStore store = store();
      store.want(500, 500, 0, START);
      LongList due = store.takeDue(START, 9);
      assertEquals(4, due.size());
      for (int i = 0; i < due.size(); i++) {
         store.complete(due.getLong(i), SPACING, new TemperatureField.Point(1.0F, 1.0F, START));
      }

      store.want(500, 500, 0, START + TemperaturePointStore.REFRESH_MS - 1L);
      assertTrue(store.takeDue(START + TemperaturePointStore.REFRESH_MS - 1L, 9).isEmpty());
      store.want(500, 500, 0, START + TemperaturePointStore.REFRESH_MS);
      assertEquals(4, store.takeDue(START + TemperaturePointStore.REFRESH_MS, 9).size());
   }

   @Test
   void pointsInFlightOrJustFailedWait() {
      TemperaturePointStore store = store();
      store.want(500, 500, 0, START);
      LongList due = store.takeDue(START, 9);
      assertTrue(store.takeDue(START, 9).isEmpty());
      for (int i = 0; i < due.size(); i++) {
         store.fail(due.getLong(i), SPACING);
      }

      store.want(500, 500, 0, START + 1000L);
      assertTrue(store.takeDue(START + 1000L, 9).isEmpty());
      long retry = START + TemperaturePointStore.RETRY_MS;
      store.want(500, 500, 0, retry);
      assertEquals(4, store.takeDue(retry, 9).size());
   }

   @Test
   void pointsWithoutAValueComeFirst() {
      TemperaturePointStore store = store();
      store.want(500, 500, 0, START);
      LongList first = store.takeDue(START, 9);
      for (int i = 0; i < first.size(); i++) {
         store.complete(first.getLong(i), SPACING, new TemperatureField.Point(1.0F, 1.0F, START));
      }

      long later = START + TemperaturePointStore.REFRESH_MS;
      store.want(500, 500, 0, later);
      store.want(1500, 500, 0, later);
      LongList due = store.takeDue(later, 2);
      assertEquals(2, due.size());
      for (int i = 0; i < due.size(); i++) {
         assertEquals(2, TemperatureField.gridX(due.getLong(i)));
      }
   }

   @Test
   void nobodyNearMeansNoFetch() {
      TemperaturePointStore store = store();
      store.want(500, 500, 0, START);
      assertTrue(store.takeDue(START + TemperaturePointStore.WANTED_WINDOW_MS + 1L, 9).isEmpty());
   }

   @Test
   void forgottenPointsDropTheirValues() {
      TemperaturePointStore store = store();
      store.want(500, 500, 0, START);
      LongList due = store.takeDue(START, 9);
      for (int i = 0; i < due.size(); i++) {
         store.complete(due.getLong(i), SPACING, new TemperatureField.Point(1.0F, 1.0F, START));
      }

      assertEquals(4, store.publish().size());
      store.expire(START + TemperaturePointStore.FORGET_MS + 1L);
      assertEquals(0, store.size());
      assertTrue(store.publish().isEmpty());
   }

   @Test
   void staleValuesGoButThePointStays() {
      TemperaturePointStore store = store();
      store.want(500, 500, 0, START);
      LongList due = store.takeDue(START, 9);
      for (int i = 0; i < due.size(); i++) {
         store.complete(due.getLong(i), SPACING, new TemperatureField.Point(1.0F, 1.0F, START));
      }

      store.publish();
      long late = START + TemperaturePointStore.STALE_MS + 1L;
      store.want(500, 500, 0, late);
      store.expire(late);
      assertEquals(4, store.size());
      assertTrue(store.publish().isEmpty());
   }

   @Test
   void publishOnlyWhenSomethingChanged() {
      TemperaturePointStore store = store();
      store.want(500, 500, 0, START);
      assertNotNull(store.publish());
      assertNull(store.publish());
   }

   @Test
   void resultsFromAnOldSpacingAreIgnored() {
      TemperaturePointStore store = store();
      store.want(500, 500, 0, START);
      LongList due = store.takeDue(START, 9);
      store.useSpacing(2000);
      store.want(500, 500, 0, START);
      store.complete(due.getLong(0), SPACING, new TemperatureField.Point(1.0F, 1.0F, START));
      store.publish();
      assertEquals(4, store.takeDue(START, 9).size());
   }

   @Test
   void callsStayWithinTheHourlyCap() {
      // Far more points than the caps allow: about 1,700 wanted, asked for ten times a minute.
      TemperaturePointStore store = store();
      int fetched = 0;
      long now = START;
      for (int round = 0; round < 120; round++) {
         now += 60_000L;
         store.want(0, 0, 20_000, now);
         int thisMinute = 0;
         for (int request = 0; request < 10; request++) {
            LongList due = store.takeDue(now, 9);
            thisMinute += due.size();
            for (int i = 0; i < due.size(); i++) {
               store.complete(due.getLong(i), SPACING, new TemperatureField.Point(1.0F, 1.0F, now));
            }
         }

         assertTrue(thisMinute <= TemperaturePointStore.MAX_CALLS_PER_MINUTE);
         fetched += thisMinute;
         if (round == 59) {
            assertEquals(TemperaturePointStore.MAX_CALLS_PER_HOUR, fetched);
         }
      }

      assertEquals(2 * TemperaturePointStore.MAX_CALLS_PER_HOUR, fetched);
   }

   private static TemperaturePointStore store() {
      TemperaturePointStore store = new TemperaturePointStore();
      store.useSpacing(SPACING);
      return store;
   }
}
