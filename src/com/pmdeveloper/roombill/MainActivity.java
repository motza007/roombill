package com.pmdeveloper.roombill;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.pmdeveloper.roombill.RoomCanvasViews.CollectionArcView;
import com.pmdeveloper.roombill.RoomCanvasViews.RoomBackdropView;
import com.pmdeveloper.roombill.RoomModels.BillBreakdown;
import com.pmdeveloper.roombill.RoomModels.DormSettings;
import com.pmdeveloper.roombill.RoomModels.MonthlySummary;
import com.pmdeveloper.roombill.RoomModels.RoomUnit;

import java.io.File;
import java.util.List;

public class MainActivity extends Activity {

    private enum FilterTab { ALL, PENDING, PAID }

    private RoomTheme theme;
    private boolean isThai;
    private DormSettings settings;
    private List<RoomUnit> rooms;
    private FilterTab activeFilter = FilterTab.ALL;

    private ProEntitlementManager proManager;
    private AdMobRewardedManager adManager;

    private TextView statusPill;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);

        settings = RoomRepository.loadSettings(this);
        rooms = RoomRepository.loadRooms(this);

        adManager = new AdMobRewardedManager(this);
        proManager = new ProEntitlementManager(this, (isPro, msg) -> {
            if (msg != null) Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
            refreshTopPill();
        });
        adManager.initAndRequestConsent(this);

        rebuildUi();
    }

    private void rebuildUi() {
        isThai = AppLang.isThai(this);
        boolean dark = AppLang.isDark(this);
        theme = new RoomTheme(dark);

        Window w = getWindow();
        w.setStatusBarColor(theme.surfaceBg);
        w.setNavigationBarColor(theme.surfaceBg);
        View decor = w.getDecorView();
        int flags = decor.getSystemUiVisibility();
        if (dark) {
            flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        } else {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        }
        decor.setSystemUiVisibility(flags);

        FrameLayout root = new FrameLayout(this);
        root.addView(new RoomBackdropView(this, dark),
                new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        int pad = RoomTheme.dp(this, 14f);
        outer.setPadding(pad, RoomTheme.dp(this, 12f), pad, RoomTheme.dp(this, 10f));

        outer.addView(buildTopBar());
        outer.addView(buildHeroCard());
        outer.addView(buildFilterRow());
        outer.addView(buildRoomListScroll(), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        root.addView(outer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);
        refreshTopPill();
    }

    private LinearLayout buildTopBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        barLp.bottomMargin = RoomTheme.dp(this, 10f);
        bar.setLayoutParams(barLp);

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.ic_app_logo_3d);
        LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(RoomTheme.dp(this, 36f), RoomTheme.dp(this, 36f));
        logoLp.rightMargin = RoomTheme.dp(this, 9f);
        bar.addView(logo, logoLp);

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(this);
        title.setText("RoomBill");
        title.setTextColor(theme.ink);
        title.setTextSize(18f);
        title.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD));
        titleCol.addView(title);

        TextView sub = new TextView(this);
        sub.setText(settings.dormName);
        sub.setTextColor(theme.muted);
        sub.setTextSize(11.5f);
        sub.setMaxLines(1);
        titleCol.addView(sub);
        bar.addView(titleCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        statusPill = new TextView(this);
        statusPill.setTextColor(theme.ink);
        statusPill.setTextSize(11.5f);
        statusPill.setBackground(theme.pillDrawable(this, false));
        statusPill.setPadding(RoomTheme.dp(this, 10f), RoomTheme.dp(this, 5f), RoomTheme.dp(this, 10f), RoomTheme.dp(this, 5f));
        statusPill.setOnClickListener(v -> showSubscriptionDialog());
        LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pLp.rightMargin = RoomTheme.dp(this, 8f);
        bar.addView(statusPill, pLp);

        FrameLayout menuBtn = new FrameLayout(this);
        menuBtn.setBackground(theme.pillDrawable(this, false));
        int sz = RoomTheme.dp(this, 42f);
        ImageView mIc = new ImageView(this);
        mIc.setImageResource(R.drawable.ic_menu);
        mIc.setColorFilter(theme.ink);
        menuBtn.addView(mIc, new FrameLayout.LayoutParams(RoomTheme.dp(this, 22f), RoomTheme.dp(this, 22f), Gravity.CENTER));
        menuBtn.setOnClickListener(this::openOverflowMenu);
        bar.addView(menuBtn, new LinearLayout.LayoutParams(sz, sz));
        return bar;
    }

    private LinearLayout buildHeroCard() {
        MonthlySummary sum = RoomCore.summarize(rooms, settings);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(theme.cardDrawable(this, 18f));
        int p = RoomTheme.dp(this, 12f);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cLp.bottomMargin = RoomTheme.dp(this, 9f);
        card.setLayoutParams(cLp);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        CollectionArcView arc = new CollectionArcView(this, theme.dark);
        arc.setProgress(sum.collectedTotal, sum.expectedTotal);
        int arcSz = RoomTheme.dp(this, 68f);
        LinearLayout.LayoutParams arcLp = new LinearLayout.LayoutParams(arcSz, arcSz);
        arcLp.rightMargin = RoomTheme.dp(this, 12f);
        top.addView(arc, arcLp);

        LinearLayout kpiCol = new LinearLayout(this);
        kpiCol.setOrientation(LinearLayout.VERTICAL);

        TextView kpiLbl = new TextView(this);
        kpiLbl.setText(AppLang.t(isThai,
                "ยอดเก็บเดือนนี้ (" + sum.paidRooms + "/" + sum.totalRooms + " ห้อง)",
                "Monthly Collection (" + sum.paidRooms + "/" + sum.totalRooms + " rooms)"));
        kpiLbl.setTextColor(theme.muted);
        kpiLbl.setTextSize(12f);
        kpiCol.addView(kpiLbl);

        TextView kpiVal = new TextView(this);
        kpiVal.setText("฿" + RoomCore.fmtMoney(sum.collectedTotal));
        kpiVal.setTextColor(theme.ink);
        kpiVal.setTextSize(22f);
        kpiVal.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD));
        kpiCol.addView(kpiVal);

        TextView kpiPending = new TextView(this);
        kpiPending.setText(AppLang.t(isThai,
                "รอชำระอีก ฿" + RoomCore.fmtMoney(sum.pendingTotal),
                "Pending: ฿" + RoomCore.fmtMoney(sum.pendingTotal)));
        kpiPending.setTextColor(sum.pendingTotal > 0.01 ? theme.pendingAmber : theme.paidGreen);
        kpiPending.setTextSize(12f);
        kpiCol.addView(kpiPending);

        top.addView(kpiCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(top);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams actLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        actLp.topMargin = RoomTheme.dp(this, 10f);

        LinearLayout walkBtn = theme.buildSatinButton(this, R.drawable.ic_edit,
                AppLang.t(isThai, "เดินจดมิเตอร์ไว", "Walk Mode Meter"), true);
        LinearLayout.LayoutParams b1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.15f);
        b1.rightMargin = RoomTheme.dp(this, 6f);
        walkBtn.setOnClickListener(v -> startWalkMode(0));
        actions.addView(walkBtn, b1);

        LinearLayout addBtn = theme.buildSatinButton(this, R.drawable.ic_plus,
                AppLang.t(isThai, "เพิ่มห้องพัก", "Add Room"), false);
        LinearLayout.LayoutParams b2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.9f);
        addBtn.setOnClickListener(v -> onAddRoomClicked());
        actions.addView(addBtn, b2);

        card.addView(actions, actLp);
        return card;
    }

    private LinearLayout buildFilterRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rLp.bottomMargin = RoomTheme.dp(this, 8f);
        row.setLayoutParams(rLp);

        addFilterPill(row, FilterTab.ALL, AppLang.t(isThai, "ทุกห้อง", "All"), 0);
        addFilterPill(row, FilterTab.PENDING, AppLang.t(isThai, "รอชำระ", "Pending"), 6);
        addFilterPill(row, FilterTab.PAID, AppLang.t(isThai, "จ่ายแล้ว", "Paid"), 6);
        return row;
    }

    private void addFilterPill(LinearLayout row, FilterTab tab, String label, int leftMarginDp) {
        TextView tv = new TextView(this);
        boolean active = activeFilter == tab;
        tv.setText(label);
        tv.setGravity(Gravity.CENTER);
        tv.setTextColor(active ? Color.WHITE : theme.ink);
        tv.setTextSize(12.5f);
        tv.setBackground(theme.pillDrawable(this, active));
        tv.setPadding(RoomTheme.dp(this, 14f), RoomTheme.dp(this, 7f), RoomTheme.dp(this, 14f), RoomTheme.dp(this, 7f));
        tv.setOnClickListener(v -> { activeFilter = tab; rebuildUi(); });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        if (leftMarginDp > 0) lp.leftMargin = RoomTheme.dp(this, leftMarginDp);
        row.addView(tv, lp);
    }

    private ScrollView buildRoomListScroll() {
        ScrollView sv = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);

        int shown = 0;
        for (int i = 0; i < rooms.size(); i++) {
            RoomUnit r = rooms.get(i);
            if (activeFilter == FilterTab.PENDING && r.paid) continue;
            if (activeFilter == FilterTab.PAID && !r.paid) continue;
            shown++;
            list.addView(buildRoomCard(r, i));
        }
        if (shown == 0) {
            TextView empty = new TextView(this);
            empty.setText(AppLang.t(isThai, "ยังไม่มีรายการห้องในหมวดนี้", "No rooms in this filter"));
            empty.setTextColor(theme.muted);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, RoomTheme.dp(this, 36f), 0, RoomTheme.dp(this, 36f));
            list.addView(empty);
        }
        sv.addView(list);
        return sv;
    }

    private LinearLayout buildRoomCard(RoomUnit r, int index) {
        BillBreakdown b = RoomCore.computeBill(r, settings);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(theme.cardDrawable(this, 16f));
        int p = RoomTheme.dp(this, 12f);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = RoomTheme.dp(this, 8f);
        card.setLayoutParams(lp);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView roomTitle = new TextView(this);
        roomTitle.setText(AppLang.t(isThai, "ห้อง " + r.roomNo, "Room " + r.roomNo)
                + (r.tenantName.isEmpty() ? "" : (" • " + r.tenantName)));
        roomTitle.setTextColor(theme.ink);
        roomTitle.setTextSize(15.5f);
        roomTitle.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD));
        top.addView(roomTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView statusBadge = new TextView(this);
        statusBadge.setText(r.paid ? AppLang.t(isThai, "จ่ายแล้ว", "PAID") : AppLang.t(isThai, "รอชำระ", "PENDING"));
        statusBadge.setTextColor(Color.WHITE);
        statusBadge.setTextSize(11f);
        statusBadge.setBackground(theme.badgeDrawable(this, r.paid ? theme.paidGreen : theme.pendingAmber));
        statusBadge.setPadding(RoomTheme.dp(this, 9f), RoomTheme.dp(this, 4f), RoomTheme.dp(this, 9f), RoomTheme.dp(this, 4f));
        statusBadge.setOnClickListener(v -> {
            r.paid = !r.paid;
            RoomRepository.saveRooms(this, rooms);
            rebuildUi();
        });
        top.addView(statusBadge);
        card.addView(top);

        TextView details = new TextView(this);
        details.setText(AppLang.t(isThai,
                "ค่าห้อง ฿" + RoomCore.fmtMoney(b.rent)
                        + "  |  ไฟ " + b.elecUnits + "u (฿" + RoomCore.fmtMoney(b.elecCost) + ")"
                        + "  |  น้ำ " + b.waterUnits + "u (฿" + RoomCore.fmtMoney(b.waterCost) + ")",
                "Rent ฿" + RoomCore.fmtMoney(b.rent)
                        + "  |  Elec " + b.elecUnits + "u"
                        + "  |  Water " + b.waterUnits + "u"));
        details.setTextColor(theme.muted);
        details.setTextSize(12f);
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dLp.topMargin = RoomTheme.dp(this, 5f);
        card.addView(details, dLp);

        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bLp.topMargin = RoomTheme.dp(this, 8f);

        TextView totalTv = new TextView(this);
        totalTv.setText("฿" + RoomCore.fmtMoney(b.totalDue));
        totalTv.setTextColor(theme.accentStart);
        totalTv.setTextSize(17.5f);
        totalTv.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD));
        bottom.addView(totalTv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout meterBtn = theme.buildSatinButton(this, R.drawable.ic_edit,
                AppLang.t(isThai, "จดมิเตอร์", "Meter"), false);
        LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mLp.rightMargin = RoomTheme.dp(this, 6f);
        meterBtn.setOnClickListener(v -> openMeterDialog(index, false));
        bottom.addView(meterBtn, mLp);

        LinearLayout shareBtn = theme.buildSatinButton(this, R.drawable.ic_share,
                AppLang.t(isThai, "บิล LINE", "LINE Bill"), true);
        shareBtn.setOnClickListener(v -> shareRoomBillPng(r, b));
        bottom.addView(shareBtn);

        card.addView(bottom, bLp);
        return card;
    }

    private void onAddRoomClicked() {
        if (!proManager.isPro() && rooms.size() >= RoomCore.FREE_ROOM_LIMIT) {
            showSubscriptionDialog();
            return;
        }
        openAddOrEditRoomDialog(null);
    }

    private void openAddOrEditRoomDialog(RoomUnit existing) {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        int p = RoomTheme.dp(this, 16f);
        form.setPadding(p, p, p, p);

        EditText roomNoEt = addLabeledField(form, AppLang.t(isThai, "เลขห้อง (เช่น 202)", "Room No"),
                existing != null ? existing.roomNo : String.valueOf(101 + rooms.size()), InputType.TYPE_CLASS_TEXT);
        EditText tenantEt = addLabeledField(form, AppLang.t(isThai, "ชื่อผู้เช่า", "Tenant Name"),
                existing != null ? existing.tenantName : "", InputType.TYPE_CLASS_TEXT);
        EditText rentEt = addLabeledField(form, AppLang.t(isThai, "ค่าเช่ารายเดือน (บาท)", "Monthly Rent (THB)"),
                existing != null ? String.valueOf((int) existing.monthlyRent) : "3800",
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle(existing == null
                        ? AppLang.t(isThai, "เพิ่มห้องพักใหม่", "Add New Room")
                        : AppLang.t(isThai, "แก้ไขข้อมูลห้อง", "Edit Room"))
                .setView(form)
                .setNegativeButton(AppLang.t(isThai, "ยกเลิก", "Cancel"), null)
                .setPositiveButton(AppLang.t(isThai, "บันทึก", "Save"), (d, w) -> {
                    String rno = roomNoEt.getText().toString().trim();
                    if (rno.isEmpty()) return;
                    String tname = tenantEt.getText().toString().trim();
                    double rent = parseDouble(rentEt.getText().toString(), 3500.0);
                    if (existing == null) {
                        rooms.add(new RoomUnit(rno, "1", tname, rent, 0, 0, 0, 0, RoomCore.currentMonthKey()));
                    } else {
                        existing.roomNo = rno;
                        existing.tenantName = tname;
                        existing.monthlyRent = rent;
                    }
                    RoomRepository.saveRooms(this, rooms);
                    rebuildUi();
                });
        if (existing != null) {
            b.setNeutralButton(AppLang.t(isThai, "ลบห้อง", "Delete"), (d, w) -> {
                rooms.remove(existing);
                RoomRepository.saveRooms(this, rooms);
                rebuildUi();
            });
        }
        b.show();
    }

    private void startWalkMode(int index) {
        if (rooms.isEmpty()) {
            onAddRoomClicked();
            return;
        }
        int safeIdx = Math.max(0, Math.min(rooms.size() - 1, index));
        openMeterDialog(safeIdx, true);
    }

    private void openMeterDialog(int roomIndex, boolean walkMode) {
        RoomUnit r = rooms.get(roomIndex);
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        int p = RoomTheme.dp(this, 16f);
        form.setPadding(p, p, p, p);

        EditText elecPrevEt = addLabeledField(form, AppLang.t(isThai, "มิเตอร์ไฟเดิม", "Prev Electric"),
                String.valueOf(r.prevElec), InputType.TYPE_CLASS_NUMBER);
        EditText elecCurrEt = addLabeledField(form, AppLang.t(isThai, "มิเตอร์ไฟล่าสุด", "Curr Electric"),
                String.valueOf(r.currElec), InputType.TYPE_CLASS_NUMBER);
        EditText waterPrevEt = addLabeledField(form, AppLang.t(isThai, "มิเตอร์น้ำเดิม", "Prev Water"),
                String.valueOf(r.prevWater), InputType.TYPE_CLASS_NUMBER);
        EditText waterCurrEt = addLabeledField(form, AppLang.t(isThai, "มิเตอร์น้ำล่าสุด", "Curr Water"),
                String.valueOf(r.currWater), InputType.TYPE_CLASS_NUMBER);
        EditText extraEt = addLabeledField(form, AppLang.t(isThai, "ค่าใช้จ่ายเพิ่มเติม (ถ้ามี)", "Extra Fee"),
                String.valueOf((int) r.extraFee), InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle(AppLang.t(isThai, "จดมิเตอร์ห้อง " + r.roomNo, "Meter Reading • Room " + r.roomNo))
                .setView(form)
                .setNegativeButton(AppLang.t(isThai, "ปิด", "Close"), null)
                .setNeutralButton(AppLang.t(isThai, "แก้ข้อมูลห้อง", "Edit Room"),
                        (d, w) -> openAddOrEditRoomDialog(r))
                .setPositiveButton(walkMode && roomIndex + 1 < rooms.size()
                        ? AppLang.t(isThai, "บันทึก & ห้องถัดไป", "Save & Next Room")
                        : AppLang.t(isThai, "บันทึกมิเตอร์", "Save Meter"), (d, w) -> {
                    r.prevElec = parseInt(elecPrevEt.getText().toString(), r.prevElec);
                    r.currElec = parseInt(elecCurrEt.getText().toString(), r.currElec);
                    r.prevWater = parseInt(waterPrevEt.getText().toString(), r.prevWater);
                    r.currWater = parseInt(waterCurrEt.getText().toString(), r.currWater);
                    r.extraFee = parseDouble(extraEt.getText().toString(), 0.0);
                    RoomRepository.saveRooms(this, rooms);
                    rebuildUi();
                    if (walkMode && roomIndex + 1 < rooms.size()) {
                        startWalkMode(roomIndex + 1);
                    }
                });
        b.show();
    }

    private void shareRoomBillPng(RoomUnit r, BillBreakdown b) {
        try {
            File png = RoomBillCardExporter.exportInvoicePng(this, r, b, settings, isThai);
            Uri uri = RoomShareProvider.buildUri(png.getName());
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("image/png");
            share.putExtra(Intent.EXTRA_STREAM, uri);
            share.putExtra(Intent.EXTRA_TEXT, RoomCore.formatLineTextInvoice(r, b, settings, isThai));
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(share, AppLang.t(isThai, "ส่งบิลค่าเช่าเข้า LINE", "Share Rent Bill PNG")));
        } catch (Exception ex) {
            Toast.makeText(this, "Export error: " + ex.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void exportMonthlyExcel() {
        if (!proManager.canExportXlsx()) {
            new AlertDialog.Builder(this)
                    .setTitle(AppLang.t(isThai, "ส่งออกบัญชี Excel (.xlsx)", "Export Accounting Excel (.xlsx)"))
                    .setMessage(AppLang.t(isThai,
                            "ดูวิดีโอสั้น 1 ครั้งเพื่อส่งออกไฟล์ Excel ฟรี 24 ชม. หรืออัปเกรด Pro เพื่อจัดการหอพักไม่จำกัดห้อง",
                            "Watch a short video to unlock 24h .xlsx accounting export, or subscribe to Pro for unlimited rooms."))
                    .setNegativeButton(AppLang.t(isThai, "ดูแพ็กเกจ Pro", "View Pro"), (d, w) -> showSubscriptionDialog())
                    .setPositiveButton(AppLang.t(isThai, "ดูโฆษณา 24 ชม.", "Unlock 24h via Ad"), (d, w) ->
                            adManager.showRewarded(this, new AdMobRewardedManager.RewardCallback() {
                                @Override
                                public void onRewardGranted() {
                                    proManager.grant24hXlsxPass();
                                    doActualExcelExport();
                                }

                                @Override
                                public void onAdUnavailable() {
                                    Toast.makeText(MainActivity.this,
                                            AppLang.t(isThai, "โฆษณายังไม่พร้อม โปรดลองอีกครั้งในครู่เดียว",
                                                    "Ad still loading, please retry shortly"),
                                            Toast.LENGTH_SHORT).show();
                                }
                            }))
                    .show();
            return;
        }
        doActualExcelExport();
    }

    private void doActualExcelExport() {
        try {
            File out = new File(RoomShareProvider.getExportsDir(this),
                    "roombill_ledger_" + System.currentTimeMillis() + ".xlsx");
            RoomExcelExporter.writeToFile(out, rooms, settings, isThai);
            Uri uri = RoomShareProvider.buildUri(out.getName());
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            share.putExtra(Intent.EXTRA_STREAM, uri);
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(share, AppLang.t(isThai, "แชร์บัญชี Excel", "Share Excel Ledger")));
        } catch (Exception ex) {
            Toast.makeText(this, "XLSX error: " + ex.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void openDormSettingsDialog() {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        int p = RoomTheme.dp(this, 16f);
        form.setPadding(p, p, p, p);

        EditText dormEt = addLabeledField(form, AppLang.t(isThai, "ชื่อหอพัก / อาคาร", "Dorm / Property Name"),
                settings.dormName, InputType.TYPE_CLASS_TEXT);
        EditText ppEt = addLabeledField(form, AppLang.t(isThai, "พร้อมเพย์ (เบอร์โทร/เลขบัตร)", "PromptPay Phone or Tax ID"),
                settings.promptPayId, InputType.TYPE_CLASS_NUMBER);
        EditText elecEt = addLabeledField(form, AppLang.t(isThai, "ค่าไฟต่อหน่วย (บาท)", "Electricity Rate / Unit"),
                String.valueOf(settings.elecRatePerUnit), InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText waterEt = addLabeledField(form, AppLang.t(isThai, "ค่าน้ำต่อหน่วย (บาท)", "Water Rate / Unit"),
                String.valueOf(settings.waterRatePerUnit), InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText waterMinEt = addLabeledField(form, AppLang.t(isThai, "ค่าน้ำขั้นต่ำ (บาท)", "Minimum Water Charge"),
                String.valueOf(settings.waterMinCharge), InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText commonEt = addLabeledField(form, AppLang.t(isThai, "ค่าส่วนกลางต่อห้อง (บาท)", "Common Fee / Room"),
                String.valueOf(settings.commonFeeDefault), InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        ScrollView sv = new ScrollView(this);
        sv.addView(form);

        new AlertDialog.Builder(this)
                .setTitle(AppLang.t(isThai, "ตั้งค่าหอพัก & เรทมิเตอร์", "Property Rates & PromptPay"))
                .setView(sv)
                .setNegativeButton(AppLang.t(isThai, "ยกเลิก", "Cancel"), null)
                .setPositiveButton(AppLang.t(isThai, "บันทึก", "Save"), (d, w) -> {
                    settings.dormName = dormEt.getText().toString().trim();
                    settings.promptPayId = ppEt.getText().toString().trim();
                    settings.elecRatePerUnit = parseDouble(elecEt.getText().toString(), 7.0);
                    settings.waterRatePerUnit = parseDouble(waterEt.getText().toString(), 18.0);
                    settings.waterMinCharge = parseDouble(waterMinEt.getText().toString(), 100.0);
                    settings.commonFeeDefault = parseDouble(commonEt.getText().toString(), 0.0);
                    RoomRepository.saveSettings(this, settings);
                    rebuildUi();
                })
                .show();
    }

    private void confirmMonthRollover() {
        String curr = rooms.isEmpty() ? RoomCore.currentMonthKey() : rooms.get(0).billingMonth;
        String next = RoomCore.nextMonthKey(curr.isEmpty() ? RoomCore.currentMonthKey() : curr);
        new AlertDialog.Builder(this)
                .setTitle(AppLang.t(isThai, "ขึ้นรอบบิลเดือนใหม่ (" + next + ")", "Start Next Billing Month (" + next + ")"))
                .setMessage(AppLang.t(isThai,
                        "ระบบจะย้ายเลขมิเตอร์ล่าสุดเป็นมิเตอร์เดิมของทุกห้อง และรีเซ็ตสถานะเป็นรอชำระ",
                        "Current meter readings will become previous readings for all rooms and reset status to Pending."))
                .setNegativeButton(AppLang.t(isThai, "ยกเลิก", "Cancel"), null)
                .setPositiveButton(AppLang.t(isThai, "ยืนยันเริ่มเดือนใหม่", "Rollover Month"), (d, w) -> {
                    RoomCore.rolloverToNextMonth(rooms, next);
                    RoomRepository.saveRooms(this, rooms);
                    rebuildUi();
                })
                .show();
    }

    private void openOverflowMenu(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenu().add(0, 1, 0, AppLang.t(isThai, "ตั้งค่าหอพัก & พร้อมเพย์", "Property Rates & PromptPay"));
        popup.getMenu().add(0, 2, 1, AppLang.t(isThai, "ส่งออกบัญชี Excel (.xlsx)", "Export Excel Ledger (.xlsx)"));
        popup.getMenu().add(0, 3, 2, AppLang.t(isThai, "ย้ายขึ้นรอบบิลเดือนใหม่", "Rollover Next Month"));
        popup.getMenu().add(0, 4, 3, AppLang.t(isThai, "เปลี่ยนภาษา: ไทย / EN", "Language: EN / ไทย"));
        popup.getMenu().add(0, 5, 4, AppLang.t(isThai, "สลับธีม: สว่าง / มืด", "Toggle Light / Dark"));
        popup.getMenu().add(0, 6, 5, AppLang.t(isThai, "อัปเกรด Pro ไม่จำกัดห้อง", "RoomBill Pro Subscription"));
        popup.getMenu().add(0, 7, 6, AppLang.t(isThai, "กู้คืนการซื้อ (Restore)", "Restore Subscription"));

        popup.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1: openDormSettingsDialog(); return true;
                case 2: exportMonthlyExcel(); return true;
                case 3: confirmMonthRollover(); return true;
                case 4: AppLang.toggleLang(this); rebuildUi(); return true;
                case 5: AppLang.toggleDark(this); rebuildUi(); return true;
                case 6: showSubscriptionDialog(); return true;
                case 7: proManager.restorePurchases(true); return true;
                default: return false;
            }
        });
        popup.show();
    }

    private void showSubscriptionDialog() {
        if (proManager.isPro()) {
            Toast.makeText(this, AppLang.t(isThai, "คุณใช้งาน RoomBill Pro อยู่แล้ว", "RoomBill Pro is active"),
                    Toast.LENGTH_SHORT).show();
            return;
        }
        String mo = proManager.getMonthlyLabel(isThai);
        String yr = proManager.getYearlyLabel(isThai);
        new AlertDialog.Builder(this)
                .setTitle(AppLang.t(isThai, "RoomBill Pro • หอพักไม่จำกัดห้อง", "RoomBill Pro • Unlimited Units"))
                .setMessage(AppLang.t(isThai,
                        "ฟรีสูงสุด " + RoomCore.FREE_ROOM_LIMIT + " ห้อง • สมัคร Pro เพื่อปลดล็อกไม่จำกัดห้อง ส่งออก Excel ทันที และใช้งานออฟไลน์เต็มรูปแบบ\nรายเดือน: " + mo + "  |  รายปี (คุ้มกว่า 50%): " + yr,
                        "Free up to " + RoomCore.FREE_ROOM_LIMIT + " rooms • Subscribe to unlock unlimited rooms and instant Excel accounting exports.\nMonthly: " + mo + "  |  Yearly (Save 50%): " + yr))
                .setNeutralButton(AppLang.t(isThai, "รายเดือน " + mo, "Monthly " + mo),
                        (d, w) -> proManager.launchSubscriptionFlow(this, false, isThai))
                .setPositiveButton(AppLang.t(isThai, "รายปี " + yr, "Yearly " + yr),
                        (d, w) -> proManager.launchSubscriptionFlow(this, true, isThai))
                .setNegativeButton(AppLang.t(isThai, "ปิด", "Close"), null)
                .show();
    }

    private void refreshTopPill() {
        if (statusPill == null) return;
        if (proManager.isPro()) {
            statusPill.setText("PRO");
        } else {
            statusPill.setText(rooms.size() + "/" + RoomCore.FREE_ROOM_LIMIT + (isThai ? " ห้อง" : " rms"));
        }
    }

    private EditText addLabeledField(LinearLayout parent, String label, String initial, int inputType) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(12f);
        parent.addView(tv);
        EditText et = new EditText(this);
        et.setText(initial);
        et.setInputType(inputType);
        et.setSingleLine(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = RoomTheme.dp(this, 6f);
        parent.addView(et, lp);
        return et;
    }

    private int parseInt(String s, int fallback) {
        try { return Math.max(0, Integer.parseInt(s.trim())); } catch (Throwable t) { return fallback; }
    }

    private double parseDouble(String s, double fallback) {
        try { return Math.max(0.0, Double.parseDouble(s.trim())); } catch (Throwable t) { return fallback; }
    }

    @Override
    protected void onDestroy() {
        if (proManager != null) proManager.destroy();
        super.onDestroy();
    }
}
