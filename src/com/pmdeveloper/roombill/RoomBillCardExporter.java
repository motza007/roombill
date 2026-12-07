package com.pmdeveloper.roombill;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.pmdeveloper.roombill.RoomModels.BillBreakdown;
import com.pmdeveloper.roombill.RoomModels.DormSettings;
import com.pmdeveloper.roombill.RoomModels.RoomUnit;

import java.io.File;
import java.io.FileOutputStream;
import java.util.EnumMap;
import java.util.Map;

/**
 * Generates crisp 1080px LINE-ready Tenant Invoice PNG with itemized breakdown and PromptPay EMVCo QR.
 */
public final class RoomBillCardExporter {

    private RoomBillCardExporter() {}

    public static Bitmap generateQrBitmap(String payload, int sizePx) throws Exception {
        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.MARGIN, 1);
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
        BitMatrix matrix = new QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx, hints);
        Bitmap bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
        int dark = 0xFF0E2220;
        for (int y = 0; y < sizePx; y++) {
            for (int x = 0; x < sizePx; x++) {
                bmp.setPixel(x, y, matrix.get(x, y) ? dark : Color.WHITE);
            }
        }
        return bmp;
    }

    public static File exportInvoicePng(Context ctx, RoomUnit r, BillBreakdown b, DormSettings s, boolean thai)
            throws Exception {
        int W = 1080;
        int H = 1540;
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);

        Paint bg = new Paint();
        bg.setShader(new LinearGradient(0f, 0f, W, H,
                new int[]{0xFFEEF7F6, 0xFFE2F3F0, 0xFFFEF7EC}, null, Shader.TileMode.CLAMP));
        c.drawRect(0f, 0f, W, H, bg);

        Paint card = new Paint(Paint.ANTI_ALIAS_FLAG);
        card.setColor(0xEBFFFFFF);
        RectF cardRect = new RectF(56f, 64f, W - 56f, H - 64f);
        c.drawRoundRect(cardRect, 44f, 44f, card);

        Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeWidth(3f);
        rim.setColor(0xFFCCFBF1);
        c.drawRoundRect(cardRect, 44f, 44f, rim);

        Paint titleP = new Paint(Paint.ANTI_ALIAS_FLAG);
        titleP.setColor(0xFF0E2220);
        titleP.setTextSize(46f);
        titleP.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD));

        Paint subP = new Paint(Paint.ANTI_ALIAS_FLAG);
        subP.setColor(0xFF0F766E);
        subP.setTextSize(32f);
        subP.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD));

        Paint labelP = new Paint(Paint.ANTI_ALIAS_FLAG);
        labelP.setColor(0xFF475569);
        labelP.setTextSize(31f);

        Paint valP = new Paint(Paint.ANTI_ALIAS_FLAG);
        valP.setColor(0xFF0E2220);
        valP.setTextAlign(Paint.Align.RIGHT);
        valP.setTextSize(33f);
        valP.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD));

        String dorm = (s != null && !s.dormName.isEmpty()) ? s.dormName : "RoomBill Residence";
        c.drawText(dorm, 108f, 155f, titleP);
        c.drawText((thai ? "ใบแจ้งค่าเช่า • ห้อง " : "RENT INVOICE • ROOM ") + r.roomNo
                + (r.billingMonth.isEmpty() ? "" : (" (" + r.billingMonth + ")")), 108f, 212f, subP);

        if (!r.tenantName.isEmpty()) {
            c.drawText((thai ? "ผู้เช่า: " : "Tenant: ") + r.tenantName, 108f, 265f, labelP);
        }

        Paint divP = new Paint();
        divP.setColor(0xFFE2E8F0);
        divP.setStrokeWidth(2f);
        c.drawLine(108f, 300f, W - 108f, 300f, divP);

        float y = 372f;
        float gap = 74f;
        drawRow(c, labelP, valP, thai ? "ค่าห้องพักรายเดือน" : "Monthly Room Rent", RoomCore.fmtMoney(b.rent), y);
        y += gap;

        String elecLabel = thai
                ? ("ค่าไฟฟ้า (" + r.prevElec + "-" + r.currElec + " = " + b.elecUnits + " หน่วย)")
                : ("Electricity (" + r.prevElec + "-" + r.currElec + " = " + b.elecUnits + " u)");
        drawRow(c, labelP, valP, elecLabel, RoomCore.fmtMoney(b.elecCost), y);
        y += gap;

        String waterLabel = thai
                ? ("ค่าน้ำประปา (" + r.prevWater + "-" + r.currWater + " = " + b.waterUnits + " หน่วย" + (b.waterMinimumApplied ? " ขั้นต่ำ" : "") + ")")
                : ("Water (" + r.prevWater + "-" + r.currWater + " = " + b.waterUnits + " u" + (b.waterMinimumApplied ? " min" : "") + ")");
        drawRow(c, labelP, valP, waterLabel, RoomCore.fmtMoney(b.waterCost), y);
        y += gap;

        if (b.commonFee > 0.01) {
            drawRow(c, labelP, valP, thai ? "ค่าส่วนกลาง" : "Common Fee", RoomCore.fmtMoney(b.commonFee), y);
            y += gap;
        }
        if (b.extraFee > 0.01) {
            drawRow(c, labelP, valP, thai ? "ค่าใช้จ่ายเพิ่มเติม" : "Extra Charges", RoomCore.fmtMoney(b.extraFee), y);
            y += gap;
        }

        c.drawLine(108f, y - 16f, W - 108f, y - 16f, divP);
        y += 48f;

        Paint totalLbl = new Paint(Paint.ANTI_ALIAS_FLAG);
        totalLbl.setColor(0xFF0E2220);
        totalLbl.setTextSize(38f);
        totalLbl.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD));

        Paint totalVal = new Paint(Paint.ANTI_ALIAS_FLAG);
        totalVal.setColor(0xFF0D9488);
        totalVal.setTextAlign(Paint.Align.RIGHT);
        totalVal.setTextSize(54f);
        totalVal.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD));

        c.drawText(thai ? "ยอดชำระสุทธิ" : "TOTAL DUE (THB)", 108f, y, totalLbl);
        c.drawText("฿" + RoomCore.fmtMoney(b.totalDue), W - 108f, y + 6f, totalVal);

        // PromptPay QR Block
        String ppId = s != null ? s.promptPayId : "";
        String payload = PromptPayQr.buildPayload(ppId, b.totalDue);
        if (!payload.isEmpty()) {
            Bitmap qr = generateQrBitmap(payload, 410);
            float qrX = (W - 410f) * 0.5f;
            float qrY = 920f;
            Paint qrBox = new Paint(Paint.ANTI_ALIAS_FLAG);
            qrBox.setColor(Color.WHITE);
            c.drawRoundRect(new RectF(qrX - 24f, qrY - 24f, qrX + 434f, qrY + 434f), 28f, 28f, qrBox);
            c.drawBitmap(qr, qrX, qrY, null);
            qr.recycle();

            Paint qrCap = new Paint(Paint.ANTI_ALIAS_FLAG);
            qrCap.setColor(0xFF0F766E);
            qrCap.setTextAlign(Paint.Align.CENTER);
            qrCap.setTextSize(28f);
            qrCap.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD));
            c.drawText((thai ? "สแกนพร้อมเพย์: " : "Scan PromptPay: ") + PromptPayQr.normalizeDisplayId(ppId),
                    W * 0.5f, qrY + 472f, qrCap);
        }

        Paint footer = new Paint(Paint.ANTI_ALIAS_FLAG);
        footer.setColor(0xFF94A3B8);
        footer.setTextAlign(Paint.Align.CENTER);
        footer.setTextSize(22f);
        c.drawText("RoomBill • Offline Dorm Billing & PromptPay", W * 0.5f, H - 96f, footer);

        String fname = "roombill_" + r.roomNo.replaceAll("[^a-zA-Z0-9_-]", "_") + "_" + System.currentTimeMillis() + ".png";
        File out = new File(RoomShareProvider.getExportsDir(ctx), fname);
        try (FileOutputStream fos = new FileOutputStream(out)) {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.flush();
        } finally {
            bmp.recycle();
        }
        return out;
    }

    private static void drawRow(Canvas c, Paint lPaint, Paint vPaint, String label, String val, float y) {
        c.drawText(label, 108f, y, lPaint);
        c.drawText(val, 1080f - 108f, y, vPaint);
    }
}
