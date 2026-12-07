package com.pmdeveloper.roombill;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import com.android.billingclient.api.AcknowledgePurchaseParams;
import com.android.billingclient.api.BillingClient;
import com.android.billingclient.api.BillingClientStateListener;
import com.android.billingclient.api.BillingFlowParams;
import com.android.billingclient.api.BillingResult;
import com.android.billingclient.api.PendingPurchasesParams;
import com.android.billingclient.api.ProductDetails;
import com.android.billingclient.api.Purchase;
import com.android.billingclient.api.PurchasesUpdatedListener;
import com.android.billingclient.api.QueryProductDetailsParams;
import com.android.billingclient.api.QueryPurchasesParams;

import java.util.Collections;
import java.util.List;

/**
 * Google Play Billing 8.0.0 SUBS Manager for RoomBill (`roombill_pro_sub`: monthly ฿99 / yearly ฿590).
 */
public class ProEntitlementManager implements PurchasesUpdatedListener {

    public static final String SKU_PRO_SUB = "roombill_pro_sub";
    public static final String BASE_PLAN_MONTHLY = "monthly";
    public static final String BASE_PLAN_YEARLY = "yearly";

    private static final String PREFS = "roombill_pro";
    private static final String KEY_IS_PRO = "is_pro";
    private static final String KEY_XLSX_UNLOCK_UNTIL = "xlsx_unlock_until";

    public interface Callback {
        void onStateChanged(boolean isPro, String statusMessage);
    }

    private final SharedPreferences prefs;
    private final BillingClient billingClient;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private Callback callback;
    private ProductDetails cachedSubDetails;
    private String monthlyOfferToken = "";
    private String yearlyOfferToken = "";
    private String monthlyPrice = "";
    private String yearlyPrice = "";

    public ProEntitlementManager(Context context, Callback callback) {
        this.prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        this.callback = callback;
        this.billingClient = BillingClient.newBuilder(context.getApplicationContext())
                .setListener(this)
                .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
                .build();
        startConnection();
    }

    public boolean isPro() {
        return prefs.getBoolean(KEY_IS_PRO, false);
    }

    public boolean canExportXlsx() {
        return isPro() || System.currentTimeMillis() < prefs.getLong(KEY_XLSX_UNLOCK_UNTIL, 0L);
    }

    public void grant24hXlsxPass() {
        long until = System.currentTimeMillis() + 24L * 60L * 60L * 1000L;
        prefs.edit().putLong(KEY_XLSX_UNLOCK_UNTIL, until).apply();
    }

    public String getMonthlyLabel(boolean thai) {
        if (!monthlyPrice.isEmpty()) return monthlyPrice;
        return thai ? "฿99/ด." : "$3.99/mo";
    }

    public String getYearlyLabel(boolean thai) {
        if (!yearlyPrice.isEmpty()) return yearlyPrice;
        return thai ? "฿590/ปี" : "$19.99/yr";
    }

    private void setProCached(boolean pro) {
        prefs.edit().putBoolean(KEY_IS_PRO, pro).apply();
    }

    public void startConnection() {
        if (billingClient.isReady()) {
            querySubscriptionDetails();
            restorePurchases(false);
            return;
        }
        billingClient.startConnection(new BillingClientStateListener() {
            @Override
            public void onBillingSetupFinished(BillingResult billingResult) {
                if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK) {
                    querySubscriptionDetails();
                    restorePurchases(false);
                }
            }

            @Override
            public void onBillingServiceDisconnected() {
            }
        });
    }

    private void querySubscriptionDetails() {
        QueryProductDetailsParams params = QueryProductDetailsParams.newBuilder()
                .setProductList(Collections.singletonList(
                        QueryProductDetailsParams.Product.newBuilder()
                                .setProductId(SKU_PRO_SUB)
                                .setProductType(BillingClient.ProductType.SUBS)
                                .build()))
                .build();
        billingClient.queryProductDetailsAsync(params, (billingResult, result) -> {
            if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK && result != null) {
                List<ProductDetails> list = result.getProductDetailsList();
                if (list != null && !list.isEmpty()) {
                    cachedSubDetails = list.get(0);
                    List<ProductDetails.SubscriptionOfferDetails> offers = cachedSubDetails.getSubscriptionOfferDetails();
                    if (offers != null) {
                        for (ProductDetails.SubscriptionOfferDetails off : offers) {
                            String bp = off.getBasePlanId();
                            String formatted = "";
                            if (off.getPricingPhases() != null && !off.getPricingPhases().getPricingPhaseList().isEmpty()) {
                                formatted = off.getPricingPhases().getPricingPhaseList().get(0).getFormattedPrice();
                            }
                            if (BASE_PLAN_YEARLY.equals(bp)) {
                                yearlyOfferToken = off.getOfferToken();
                                if (!formatted.isEmpty()) yearlyPrice = formatted;
                            } else {
                                if (monthlyOfferToken.isEmpty() || BASE_PLAN_MONTHLY.equals(bp)) {
                                    monthlyOfferToken = off.getOfferToken();
                                    if (!formatted.isEmpty()) monthlyPrice = formatted;
                                }
                            }
                        }
                    }
                    notifyCallback(null);
                }
            }
        });
    }

    public void launchSubscriptionFlow(Activity activity, boolean preferYearly, boolean thai) {
        String token = preferYearly && !yearlyOfferToken.isEmpty() ? yearlyOfferToken : monthlyOfferToken;
        if (!billingClient.isReady() || cachedSubDetails == null || token.isEmpty()) {
            startConnection();
            notifyCallback(thai
                    ? "กำลังเชื่อมต่อ Google Play โปรดลองอีกครั้งในครู่เดียว"
                    : "Connecting to Google Play, please retry shortly.");
            return;
        }
        BillingFlowParams flowParams = BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(Collections.singletonList(
                        BillingFlowParams.ProductDetailsParams.newBuilder()
                                .setProductDetails(cachedSubDetails)
                                .setOfferToken(token)
                                .build()))
                .build();
        billingClient.launchBillingFlow(activity, flowParams);
    }

    public void restorePurchases(boolean notifyIfNone) {
        if (!billingClient.isReady()) {
            if (notifyIfNone) notifyCallback("Google Play unavailable");
            return;
        }
        billingClient.queryPurchasesAsync(
                QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build(),
                (billingResult, purchases) -> {
                    boolean active = false;
                    if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK && purchases != null) {
                        for (Purchase p : purchases) {
                            if (p.getPurchaseState() == Purchase.PurchaseState.PURCHASED
                                    && p.getProducts().contains(SKU_PRO_SUB)) {
                                active = true;
                                acknowledgeIfNeeded(p);
                            }
                        }
                    }
                    if (active) {
                        setProCached(true);
                        notifyCallback("Pro Subscription restored");
                    } else if (notifyIfNone) {
                        setProCached(false);
                        notifyCallback("No active Pro subscription found");
                    }
                });
    }

    private void acknowledgeIfNeeded(Purchase purchase) {
        if (purchase.isAcknowledged()) return;
        billingClient.acknowledgePurchase(
                AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchase.getPurchaseToken()).build(),
                r -> { });
    }

    @Override
    public void onPurchasesUpdated(BillingResult billingResult, List<Purchase> purchases) {
        if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK && purchases != null) {
            for (Purchase p : purchases) {
                if (p.getPurchaseState() == Purchase.PurchaseState.PURCHASED
                        && p.getProducts().contains(SKU_PRO_SUB)) {
                    acknowledgeIfNeeded(p);
                    setProCached(true);
                    notifyCallback("RoomBill Pro activated");
                }
            }
        }
    }

    private void notifyCallback(String msg) {
        if (callback == null) return;
        mainHandler.post(() -> callback.onStateChanged(isPro(), msg));
    }

    public void destroy() {
        callback = null;
        billingClient.endConnection();
    }
}
