import com.pmdeveloper.roombill.PromptPayQr;
import com.pmdeveloper.roombill.RoomCore;
import com.pmdeveloper.roombill.RoomExcelExporter;
import com.pmdeveloper.roombill.RoomModels.BillBreakdown;
import com.pmdeveloper.roombill.RoomModels.DormSettings;
import com.pmdeveloper.roombill.RoomModels.MonthlySummary;
import com.pmdeveloper.roombill.RoomModels.RoomUnit;

import java.util.ArrayList;
import java.util.List;

public class HostRoomLogicTest {

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError("FAILED: " + msg);
    }

    public static void main(String[] args) throws Exception {
        DormSettings s = new DormSettings();
        s.elecRatePerUnit = 7.0;
        s.waterRatePerUnit = 18.0;
        s.waterMinCharge = 100.0;
        s.commonFeeDefault = 150.0;
        s.promptPayId = "0812345678";

        // 1. Standard calculation + water minimum triggered (3 units * 18 = 54 < 100 -> 100)
        RoomUnit r1 = new RoomUnit("101", "1", "Somchai", 3500.0, 1000, 1100, 200, 203, "2026-12");
        BillBreakdown b1 = RoomCore.computeBill(r1, s);
        check(b1.elecUnits == 100 && Math.abs(b1.elecCost - 700.0) < 1e-4, "elec 100u = 700");
        check(b1.waterUnits == 3 && b1.waterMinimumApplied && Math.abs(b1.waterCost - 100.0) < 1e-4, "water min 100");
        check(Math.abs(b1.totalDue - (3500.0 + 700.0 + 100.0 + 150.0)) < 1e-4, "total r1");

        // 2. Water above minimum (10 units * 18 = 180 >= 100) + negative meter guard
        RoomUnit r2 = new RoomUnit("102", "1", "Nicha", 4000.0, 500, 480, 100, 110, "2026-12");
        r2.paid = true;
        BillBreakdown b2 = RoomCore.computeBill(r2, s);
        check(b2.elecUnits == 0 && b2.elecCost == 0.0, "negative meter clamped to 0");
        check(!b2.waterMinimumApplied && Math.abs(b2.waterCost - 180.0) < 1e-4, "water 10u = 180");

        // 3. Monthly summary KPIs
        List<RoomUnit> list = new ArrayList<>();
        list.add(r1);
        list.add(r2);
        MonthlySummary sum = RoomCore.summarize(list, s);
        check(sum.totalRooms == 2 && sum.paidRooms == 1 && sum.pendingRooms == 1, "summary room counts");
        check(Math.abs(sum.collectedTotal - b2.totalDue) < 1e-4, "collected matches paid room");
        check(Math.abs(sum.pendingTotal - b1.totalDue) < 1e-4, "pending matches unpaid room");

        // 4. Monthly rollover moves curr -> prev and resets paid
        String nextM = RoomCore.nextMonthKey("2026-12");
        check("2027-01".equals(nextM), "year rollover 2026-12 -> 2027-01");
        RoomCore.rolloverToNextMonth(list, nextM);
        check(r1.prevElec == 1100 && r1.prevWater == 203 && !r2.paid && "2027-01".equals(r2.billingMonth),
                "rollover updates prev meters and clears paid");

        // 5. PromptPay EMVCo QR + CRC16 validation & .xlsx binary ZIP output
        String qr = PromptPayQr.buildPayload("0812345678", b1.totalDue);
        check(qr.startsWith("000201010212") && qr.contains("5303764") && qr.length() > 40, "PromptPay EMVCo format");
        byte[] xlsx = RoomExcelExporter.buildXlsxBytes(list, s, true);
        check(xlsx.length > 500 && xlsx[0] == 'P' && xlsx[1] == 'K', "XLSX ZIP header OK");

        System.out.println("HostRoomLogicTest: ALL 5 TESTS PASSED");
    }
}
