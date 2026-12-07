package com.pmdeveloper.roombill;

import java.util.UUID;

/**
 * Pure-Java domain models for RoomBill offline dorm & rental meter billing.
 */
public final class RoomModels {

    public static final class DormSettings {
        public String dormName = "หอพักสุขใจ เรสซิเดนซ์";
        public String promptPayId = "0812345678";
        public String promptPayName = "PM Landlord";
        public double elecRatePerUnit = 7.0;
        public double waterRatePerUnit = 18.0;
        public double waterMinCharge = 100.0;
        public double commonFeeDefault = 0.0;
    }

    public static final class RoomUnit {
        public String id;
        public String roomNo;
        public String floor;
        public String tenantName;
        public String tenantPhone;
        public double monthlyRent;
        public int prevElec;
        public int currElec;
        public int prevWater;
        public int currWater;
        public double extraFee;
        public String extraNote;
        public boolean paid;
        public String billingMonth;

        public RoomUnit(String roomNo, String floor, String tenantName, double monthlyRent,
                        int prevElec, int currElec, int prevWater, int currWater, String billingMonth) {
            this.id = UUID.randomUUID().toString();
            this.roomNo = roomNo == null ? "101" : roomNo.trim();
            this.floor = floor == null ? "1" : floor.trim();
            this.tenantName = tenantName == null ? "" : tenantName.trim();
            this.tenantPhone = "";
            this.monthlyRent = Math.max(0.0, monthlyRent);
            this.prevElec = Math.max(0, prevElec);
            this.currElec = Math.max(0, currElec);
            this.prevWater = Math.max(0, prevWater);
            this.currWater = Math.max(0, currWater);
            this.extraFee = 0.0;
            this.extraNote = "";
            this.paid = false;
            this.billingMonth = billingMonth == null ? "" : billingMonth.trim();
        }
    }

    public static final class BillBreakdown {
        public int elecUnits;
        public double elecCost;
        public int waterUnits;
        public double waterCost;
        public boolean waterMinimumApplied;
        public double rent;
        public double commonFee;
        public double extraFee;
        public double totalDue;
    }

    public static final class MonthlySummary {
        public int totalRooms;
        public int paidRooms;
        public int pendingRooms;
        public double expectedTotal;
        public double collectedTotal;
        public double pendingTotal;
    }

    private RoomModels() {}
}
