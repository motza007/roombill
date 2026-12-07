package com.pmdeveloper.roombill;

import com.pmdeveloper.roombill.RoomModels.BillBreakdown;
import com.pmdeveloper.roombill.RoomModels.DormSettings;
import com.pmdeveloper.roombill.RoomModels.MonthlySummary;
import com.pmdeveloper.roombill.RoomModels.RoomUnit;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Pure-Java billing math, minimum water charge rule, monthly rollover, and LINE text invoice builder.
 */
public final class RoomCore {

    public static final int FREE_ROOM_LIMIT = 5;

    private RoomCore() {}

    public static String currentMonthKey() {
        return new SimpleDateFormat("yyyy-MM", Locale.US).format(new Date());
    }

    public static String nextMonthKey(String yyyyMm) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM", Locale.US);
            Date d = sdf.parse(yyyyMm);
            if (d != null) {
                Calendar c = Calendar.getInstance();
                c.setTime(d);
                c.add(Calendar.MONTH, 1);
                return sdf.format(c.getTime());
            }
        } catch (Throwable ignored) {}
        return currentMonthKey();
    }

    public static BillBreakdown computeBill(RoomUnit room, DormSettings settings) {
        BillBreakdown b = new BillBreakdown();
        if (room == null) return b;
        DormSettings cfg = settings != null ? settings : new DormSettings();

        b.elecUnits = Math.max(0, room.currElec - room.prevElec);
        b.elecCost = round2(b.elecUnits * Math.max(0.0, cfg.elecRatePerUnit));

        b.waterUnits = Math.max(0, room.currWater - room.prevWater);
        double rawWater = round2(b.waterUnits * Math.max(0.0, cfg.waterRatePerUnit));
        if (cfg.waterMinCharge > 0.0 && rawWater < cfg.waterMinCharge) {
            b.waterCost = round2(cfg.waterMinCharge);
            b.waterMinimumApplied = true;
        } else {
            b.waterCost = rawWater;
            b.waterMinimumApplied = false;
        }

        b.rent = round2(Math.max(0.0, room.monthlyRent));
        b.commonFee = round2(Math.max(0.0, cfg.commonFeeDefault));
        b.extraFee = round2(Math.max(0.0, room.extraFee));
        b.totalDue = round2(b.rent + b.elecCost + b.waterCost + b.commonFee + b.extraFee);
        return b;
    }

    public static MonthlySummary summarize(List<RoomUnit> rooms, DormSettings settings) {
        MonthlySummary s = new MonthlySummary();
        if (rooms == null) return s;
        s.totalRooms = rooms.size();
        for (RoomUnit r : rooms) {
            BillBreakdown b = computeBill(r, settings);
            s.expectedTotal += b.totalDue;
            if (r.paid) {
                s.paidRooms++;
                s.collectedTotal += b.totalDue;
            } else {
                s.pendingRooms++;
                s.pendingTotal += b.totalDue;
            }
        }
        s.expectedTotal = round2(s.expectedTotal);
        s.collectedTotal = round2(s.collectedTotal);
        s.pendingTotal = round2(s.pendingTotal);
        return s;
    }

    public static void rolloverToNextMonth(List<RoomUnit> rooms, String nextMonth) {
        if (rooms == null) return;
        for (RoomUnit r : rooms) {
            if (r.currElec >= r.prevElec) {
                r.prevElec = r.currElec;
            }
            if (r.currWater >= r.prevWater) {
                r.prevWater = r.currWater;
            }
            r.extraFee = 0.0;
            r.extraNote = "";
            r.paid = false;
            r.billingMonth = nextMonth;
        }
    }

    public static String formatLineTextInvoice(RoomUnit r, BillBreakdown b, DormSettings s, boolean thai) {
        String dorm = s != null && !s.dormName.isEmpty() ? s.dormName : "RoomBill";
        StringBuilder sb = new StringBuilder();
        if (thai) {
            sb.append("ใบแจ้งค่าเช่า ").append(dorm).append(" • ห้อง ").append(r.roomNo);
            if (r.billingMonth != null && !r.billingMonth.isEmpty()) {
                sb.append(" (").append(r.billingMonth).append(")");
            }
            sb.append("\nค่าห้อง: ").append(fmtMoney(b.rent));
            sb.append("\nค่าไฟ (").append(r.prevElec).append(" -> ").append(r.currElec).append(" = ")
                    .append(b.elecUnits).append(" หน่วย): ").append(fmtMoney(b.elecCost));
            sb.append("\nค่าน้ำ (").append(r.prevWater).append(" -> ").append(r.currWater).append(" = ")
                    .append(b.waterUnits).append(" หน่วย): ").append(fmtMoney(b.waterCost));
            if (b.waterMinimumApplied) sb.append(" (ขั้นต่ำ)");
            if (b.commonFee > 0.01) sb.append("\nค่าส่วนกลาง: ").append(fmtMoney(b.commonFee));
            if (b.extraFee > 0.01) sb.append("\nค่าใช้จ่ายอื่น: ").append(fmtMoney(b.extraFee));
            sb.append("\nยอดรวมชำระ: ").append(fmtMoney(b.totalDue)).append(" บาท");
            if (s != null && PromptPayQr.isValidTarget(s.promptPayId)) {
                sb.append("\nพร้อมเพย์: ").append(PromptPayQr.normalizeDisplayId(s.promptPayId));
            }
        } else {
            sb.append("Rent Invoice • ").append(dorm).append(" • Room ").append(r.roomNo);
            if (r.billingMonth != null && !r.billingMonth.isEmpty()) {
                sb.append(" (").append(r.billingMonth).append(")");
            }
            sb.append("\nRent: ").append(fmtMoney(b.rent));
            sb.append("\nElectricity (").append(r.prevElec).append(" -> ").append(r.currElec).append(" = ")
                    .append(b.elecUnits).append(" u): ").append(fmtMoney(b.elecCost));
            sb.append("\nWater (").append(r.prevWater).append(" -> ").append(r.currWater).append(" = ")
                    .append(b.waterUnits).append(" u): ").append(fmtMoney(b.waterCost));
            if (b.commonFee > 0.01) sb.append("\nCommon Fee: ").append(fmtMoney(b.commonFee));
            if (b.extraFee > 0.01) sb.append("\nExtra: ").append(fmtMoney(b.extraFee));
            sb.append("\nTotal Due: ").append(fmtMoney(b.totalDue));
        }
        return sb.toString();
    }

    public static String fmtMoney(double v) {
        return String.format(Locale.US, "%,.2f", v);
    }

    public static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
