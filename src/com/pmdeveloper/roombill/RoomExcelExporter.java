package com.pmdeveloper.roombill;

import com.pmdeveloper.roombill.RoomModels.BillBreakdown;
import com.pmdeveloper.roombill.RoomModels.DormSettings;
import com.pmdeveloper.roombill.RoomModels.MonthlySummary;
import com.pmdeveloper.roombill.RoomModels.RoomUnit;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Pure-Java dependency-free OpenXML (.xlsx) workbook writer for RoomBill landlord accounting.
 */
public final class RoomExcelExporter {

    private RoomExcelExporter() {}

    public static byte[] buildXlsxBytes(List<RoomUnit> rooms, DormSettings settings, boolean thai) throws Exception {
        StringBuilder rows = new StringBuilder();
        int rowIdx = 1;

        String dorm = settings != null ? settings.dormName : "RoomBill";
        rows.append(rowXml(rowIdx++, new Object[]{
                dorm + " — " + (thai ? "บัญชีค่าเช่าและมิเตอร์น้ำ-ไฟ" : "Rent & Utility Ledger")
        }));

        MonthlySummary sum = RoomCore.summarize(rooms, settings);
        rows.append(rowXml(rowIdx++, new Object[]{
                thai ? "ยอดรวมคาดรับ" : "Expected Total", sum.expectedTotal,
                thai ? "เก็บเงินแล้ว" : "Collected", sum.collectedTotal,
                thai ? "ค้างชำระ" : "Pending", sum.pendingTotal
        }));
        rowIdx++;

        if (thai) {
            rows.append(rowXml(rowIdx++, new Object[]{
                    "ห้อง", "ชั้น", "ผู้เช่า", "เดือน", "ค่าห้อง",
                    "ไฟเดิม", "ไฟใหม่", "หน่วยไฟ", "ค่าไฟ",
                    "น้ำเดิม", "น้ำใหม่", "หน่วยน้ำ", "ค่าน้ำ",
                    "ส่วนกลาง+อื่น", "รวมสุทธิ", "สถานะ"
            }));
        } else {
            rows.append(rowXml(rowIdx++, new Object[]{
                    "Room", "Floor", "Tenant", "Month", "Rent",
                    "Elec Prev", "Elec Curr", "Elec Units", "Elec Cost",
                    "Water Prev", "Water Curr", "Water Units", "Water Cost",
                    "Common+Extra", "Total Due", "Status"
            }));
        }

        for (RoomUnit r : rooms) {
            BillBreakdown b = RoomCore.computeBill(r, settings);
            rows.append(rowXml(rowIdx++, new Object[]{
                    r.roomNo, r.floor, r.tenantName, r.billingMonth, b.rent,
                    r.prevElec, r.currElec, b.elecUnits, b.elecCost,
                    r.prevWater, r.currWater, b.waterUnits, b.waterCost,
                    RoomCore.round2(b.commonFee + b.extraFee), b.totalDue,
                    r.paid ? (thai ? "ชำระแล้ว" : "PAID") : (thai ? "รอชำระ" : "PENDING")
            }));
        }

        String sheetXml = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">"
                + "<sheetData>" + rows + "</sheetData></worksheet>";

        String contentTypes = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                + "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>"
                + "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
                + "</Types>";

        String rels = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>"
                + "</Relationships>";

        String workbook = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" "
                + "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">"
                + "<sheets><sheet name=\"RentLedger\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>";

        String wbRels = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/>"
                + "</Relationships>";

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            writeEntry(zos, "[Content_Types].xml", contentTypes);
            writeEntry(zos, "_rels/.rels", rels);
            writeEntry(zos, "xl/workbook.xml", workbook);
            writeEntry(zos, "xl/_rels/workbook.xml.rels", wbRels);
            writeEntry(zos, "xl/worksheets/sheet1.xml", sheetXml);
        }
        return baos.toByteArray();
    }

    public static File writeToFile(File outFile, List<RoomUnit> rooms, DormSettings settings, boolean thai) throws Exception {
        byte[] bytes = buildXlsxBytes(rooms, settings, thai);
        try (FileOutputStream fos = new FileOutputStream(outFile)) {
            fos.write(bytes);
            fos.flush();
        }
        return outFile;
    }

    private static void writeEntry(ZipOutputStream zos, String name, String xml) throws Exception {
        zos.putNextEntry(new ZipEntry(name));
        zos.write(xml.getBytes(StandardCharsets.UTF_8));
        zos.closeEntry();
    }

    private static String rowXml(int rowNum, Object[] vals) {
        StringBuilder sb = new StringBuilder();
        sb.append("<row r=\"").append(rowNum).append("\">");
        for (int i = 0; i < vals.length; i++) {
            String ref = colName(i) + rowNum;
            Object v = vals[i];
            if (v instanceof Number) {
                sb.append("<c r=\"").append(ref).append("\"><v>").append(String.format(Locale.US, "%.2f", ((Number) v).doubleValue())).append("</v></c>");
            } else {
                sb.append("<c r=\"").append(ref).append("\" t=\"inlineStr\"><is><t>").append(escXml(String.valueOf(v == null ? "" : v))).append("</t></is></c>");
            }
        }
        sb.append("</row>");
        return sb.toString();
    }

    private static String colName(int idx) {
        StringBuilder sb = new StringBuilder();
        int n = idx + 1;
        while (n > 0) {
            int rem = (n - 1) % 26;
            sb.insert(0, (char) ('A' + rem));
            n = (n - 1) / 26;
        }
        return sb.toString();
    }

    private static String escXml(String s) {
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}
