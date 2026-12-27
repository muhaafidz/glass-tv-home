package com.gathin.tvhome;

import static org.junit.Assert.*;

import org.junit.Test;

import java.util.Calendar;
import java.util.TimeZone;

/** Which prayer zone a place gets, what a typed location finds, and when a kept timetable may be used. */
public class PrayerZoneTest {

    private static String zone(String stationId) {
        for (AppLocationManager.Station s : AppLocationManager.getPresetStations()) {
            if (s.id.equals(stationId)) return Location.zoneFor(s.id, s.lat, s.lon);
        }
        throw new AssertionError("no station " + stationId);
    }

    private static String found(String query) {
        AppLocationManager.Station s = AppLocationManager.findStationByQuery(query);
        return s == null ? null : s.id;
    }

    /** Every covered station has a real zone, in its own state and near by; every other one has none. */
    @Test
    public void everyStationHasAZoneInItsOwnState() {
        for (AppLocationManager.Station s : AppLocationManager.getPresetStations()) {
            String code = Location.zoneFor(s.id, s.lat, s.lon);
            boolean malaysia = s.country.equals("Malaysia");
            if (!malaysia && !s.country.equals("Singapore") && !s.country.equals("Indonesia")) {
                assertEquals(s.name, "", code);
                continue;
            }
            Location.Zone z = Location.byCode(code);
            assertNotNull(s.name + " -> " + code, z);
            if (malaysia) {
                String state = s.state.startsWith("W.P.") ? "Wilayah Persekutuan" : s.state;
                assertEquals(s.name, state, z.state);
            } else {
                assertTrue(s.name + " -> " + code, code.startsWith(s.country.equals("Singapore") ? "SGP" : "ID_"));
            }
            assertTrue(s.name + " is far from " + z.town, Math.hypot(s.lat - z.lat, s.lon - z.lon) < 0.7);
        }
    }

    /** The stations that used to get a neighbour's zone, or another country's. */
    @Test
    public void stationsFollowJakimDistricts() {
        String[][] expected = {
            {"CA09P", "PNG01"},   // Balik Pulau, not Bali
            {"CA23N", "NGS03"}, {"CA24N", "NGS03"}, {"CA25N", "NGS03"},
            {"CA31J", "JHR04"}, {"CA33J", "JHR03"}, {"CA66J", "JHR04"},
            {"CA11A", "PRK06"}, {"CA13A", "PRK05"},
            {"CA05K", "KDH06"}, {"CA40C", "PHG03"}, {"CA42T", "TRG04"},
            {"CA49S", "SBH01"}, {"CA50S", "SBH04"},
            {"CA55Q", "SWK02"}, {"CA58Q", "SWK03"}, {"CA59Q", "SWK04"},
            {"ID02", "ID_SBY"}, {"ID05", "ID_DPS"}, {"ID07", "ID_JOG"}, {"ID08", "ID_UPG"},
            {"BN01", ""}, {"JP01", ""},
        };
        for (String[] e : expected) assertEquals(e[0], e[1], zone(e[0]));
    }

    @Test
    public void otherPlacesTakeTheNearestZoneWhenThereIsOne() {
        assertEquals("PRK05", Location.zoneFor("CUSTOM", 4.02, 101.02));   // Teluk Intan
        assertEquals("KDH02", Location.zoneFor("CUSTOM", 5.75, 100.48));   // by Gunung Jerai, not its summit
        assertEquals("", Location.zoneFor("CUSTOM", 51.5, -0.1));
    }

    @Test
    public void documentedLocationNamesAreFound() {
        String[][] expected = {
            {"Putrajaya", "CA17W"}, {"Cheras", "CA16W"}, {"Shah Alam", "CA20B"}, {"Melaka", "CA28M"},
            {"JB", "CA30J"}, {"Johor Bahru", "CA30J"}, {"Penang", "CA08P"}, {"Pulau Pinang", "CA08P"},
            {"Kuantan", "CA38C"}, {"Kuching", "CA54Q"}, {"KK", "CA48S"}, {" kota  kinabalu ", "CA48S"},
            {"KL", "CA16W"}, {"Kuala Lumpur", "CA16W"}, {"ca55q", "CA55Q"}, {"Singapore", "SG01"},
            {"Bali", "ID05"}, {"Balik Pulau", "CA09P"}, {"Seremb", "CA23N"},
        };
        for (String[] e : expected) assertEquals(e[0], e[1], found(e[0]));
    }

    /** Every station can be found by its own name. */
    @Test
    public void everyStationIsFoundByItsName() {
        for (AppLocationManager.Station s : AppLocationManager.getPresetStations()) assertEquals(s.id, found(s.name));
    }

    @Test
    public void nothingIsFoundInsideAWord() {
        assertNull(found("okk"));
        assertNull(found("Atlantis"));
        assertNull(found("  "));
        assertNull(found("?"));
        assertNull(found(null));
    }

    private static Calendar at(String tz, int year, int month, int day, int hour, int minute) {
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone(tz));
        c.clear();
        c.set(year, month - 1, day, hour, minute);
        return c;
    }

    /** A timetable is used for its own dates only: not next month's same day, nor last year's. */
    @Test
    public void keptTimesAreOnlyForTheirOwnDate() {
        String my = "Asia/Kuala_Lumpur";
        long subuh = at(my, 2026, 11, 27, 5, 44).getTimeInMillis();
        long isyak = at(my, 2026, 11, 27, 20, 12).getTimeInMillis();
        for (int hour : new int[]{0, 12, 23}) {
            Calendar day = at(my, 2026, 11, 27, hour, 59);
            assertTrue(PrayerTimes.onDate(subuh, day));
            assertTrue(PrayerTimes.onDate(isyak, day));
        }
        assertFalse(PrayerTimes.onDate(subuh, at(my, 2026, 12, 27, 9, 0)));
        assertFalse(PrayerTimes.onDate(subuh, at(my, 2027, 11, 27, 9, 0)));
        assertFalse(PrayerTimes.onDate(0, at(my, 2026, 11, 27, 9, 0)));
        // 31 December: tomorrow is 1 January, not the 1 December still in the kept month.
        assertFalse(PrayerTimes.onDate(at(my, 2026, 12, 1, 5, 45).getTimeInMillis(), at(my, 2027, 1, 1, 0, 0)));
    }

    /** A timetable arriving next to an azan leaves its alarm alone; otherwise the alarm is set again. */
    @Test
    public void newTimesDoNotDisturbAnAzan() {
        long now = 1_800_000_000_000L, min = 60_000L;
        assertFalse(Azan.settled(now, now + 3000, 0));
        assertFalse(Azan.settled(now, now + 70 * min, now - min));
        assertTrue(Azan.settled(now, now + 70 * min, now - 200 * min));
        assertTrue(Azan.settled(now, 0, 0));
    }
}
