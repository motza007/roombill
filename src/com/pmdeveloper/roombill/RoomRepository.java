package com.pmdeveloper.roombill;

import android.content.Context;
import android.content.SharedPreferences;

import com.pmdeveloper.roombill.RoomModels.DormSettings;
import com.pmdeveloper.roombill.RoomModels.RoomUnit;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Local JSON persistence for RoomBill rooms and dormitory billing settings.
 */
public final class RoomRepository {

    private static final String PREFS = "roombill_data";
    private static final String KEY_SETTINGS = "dorm_settings_json";
    private static final String KEY_ROOMS = "rooms_json";
    private static final String KEY_SEEDED = "seeded_v1";

    private RoomRepository() {}

    public static DormSettings loadSettings(Context ctx) {
        DormSettings s = new DormSettings();
        String raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_SETTINGS, "");
        if (raw.isEmpty()) return s;
        try {
            JSONObject o = new JSONObject(raw);
            s.dormName = o.optString("dormName", s.dormName);
            s.promptPayId = o.optString("promptPayId", s.promptPayId);
            s.promptPayName = o.optString("promptPayName", s.promptPayName);
            s.elecRatePerUnit = o.optDouble("elecRate", s.elecRatePerUnit);
            s.waterRatePerUnit = o.optDouble("waterRate", s.waterRatePerUnit);
            s.waterMinCharge = o.optDouble("waterMin", s.waterMinCharge);
            s.commonFeeDefault = o.optDouble("commonFee", s.commonFeeDefault);
        } catch (Throwable ignored) {}
        return s;
    }

    public static void saveSettings(Context ctx, DormSettings s) {
        try {
            JSONObject o = new JSONObject();
            o.put("dormName", s.dormName);
            o.put("promptPayId", s.promptPayId);
            o.put("promptPayName", s.promptPayName);
            o.put("elecRate", s.elecRatePerUnit);
            o.put("waterRate", s.waterRatePerUnit);
            o.put("waterMin", s.waterMinCharge);
            o.put("commonFee", s.commonFeeDefault);
            ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_SETTINGS, o.toString()).apply();
        } catch (Throwable ignored) {}
    }

    public static List<RoomUnit> loadRooms(Context ctx) {
        SharedPreferences prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (!prefs.getBoolean(KEY_SEEDED, false)) {
            List<RoomUnit> sample = buildSampleRooms();
            saveRooms(ctx, sample);
            prefs.edit().putBoolean(KEY_SEEDED, true).apply();
            return sample;
        }
        List<RoomUnit> list = new ArrayList<>();
        String raw = prefs.getString(KEY_ROOMS, "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                RoomUnit r = new RoomUnit(
                        o.optString("roomNo", "101"),
                        o.optString("floor", "1"),
                        o.optString("tenantName", ""),
                        o.optDouble("monthlyRent", 3500.0),
                        o.optInt("prevElec", 0),
                        o.optInt("currElec", 0),
                        o.optInt("prevWater", 0),
                        o.optInt("currWater", 0),
                        o.optString("billingMonth", RoomCore.currentMonthKey())
                );
                r.id = o.optString("id", r.id);
                r.tenantPhone = o.optString("tenantPhone", "");
                r.extraFee = o.optDouble("extraFee", 0.0);
                r.extraNote = o.optString("extraNote", "");
                r.paid = o.optBoolean("paid", false);
                list.add(r);
            }
        } catch (Throwable ignored) {}
        return list;
    }

    public static void saveRooms(Context ctx, List<RoomUnit> rooms) {
        try {
            JSONArray arr = new JSONArray();
            for (RoomUnit r : rooms) {
                JSONObject o = new JSONObject();
                o.put("id", r.id);
                o.put("roomNo", r.roomNo);
                o.put("floor", r.floor);
                o.put("tenantName", r.tenantName);
                o.put("tenantPhone", r.tenantPhone);
                o.put("monthlyRent", r.monthlyRent);
                o.put("prevElec", r.prevElec);
                o.put("currElec", r.currElec);
                o.put("prevWater", r.prevWater);
                o.put("currWater", r.currWater);
                o.put("extraFee", r.extraFee);
                o.put("extraNote", r.extraNote);
                o.put("paid", r.paid);
                o.put("billingMonth", r.billingMonth);
                arr.put(o);
            }
            ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_ROOMS, arr.toString()).apply();
        } catch (Throwable ignored) {}
    }

    private static List<RoomUnit> buildSampleRooms() {
        String ym = RoomCore.currentMonthKey();
        List<RoomUnit> list = new ArrayList<>();
        RoomUnit r1 = new RoomUnit("101", "1", "Somchai K.", 3800.0, 1210, 1325, 410, 418, ym);
        r1.paid = true;
        RoomUnit r2 = new RoomUnit("102", "1", "Nicha W.", 4200.0, 980, 1110, 305, 309, ym);
        RoomUnit r3 = new RoomUnit("201", "2", "Anan P.", 4500.0, 1540, 1685, 512, 520, ym);
        list.add(r1);
        list.add(r2);
        list.add(r3);
        return list;
    }
}
