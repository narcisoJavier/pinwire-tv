package com.tclclean.pinwire;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PinwireView extends View {

    interface Host {
        void onLaunchEntry(MainActivity.Entry entry);
        List<MainActivity.Entry> onLoadAllApps();
        void onClearRam();
    }

    private static final int COLOR_BG = Color.parseColor("#0A0B0E");
    private static final int COLOR_RIBBON_BOTTOM = Color.parseColor("#0D1017");
    private static final int[] COLOR_RIBBON_COLD = new int[] {
            Color.parseColor("#131720"),
            Color.parseColor("#161B25"),
            Color.parseColor("#11151D"),
            Color.parseColor("#141A21")
    };
    private static final int COLOR_DOCK_BASE = 0x990D1017;
    private static final int COLOR_DOCK_SHEEN = 0x1AFFFFFF;
    private static final int COLOR_DOCK_RIM = 0x3DFFFFFF;
    private static final int COLOR_TILE_COLD = 0x12FFFFFF;
    private static final int COLOR_TILE_HOT = 0x33FFFFFF;
    private static final int COLOR_TILE_RIM_HOT = 0xECFFFFFF;
    private static final int COLOR_PILL_FILL = 0x22FFFFFF;
    private static final int COLOR_PILL_RIM = 0x38FFFFFF;
    private static final int COLOR_PILL_HOT_FILL = 0xFFF4F6FA;
    private static final int COLOR_PILL_HOT_TEXT = 0xFF10131A;
    private static final int COLOR_TEXT_LIGHT = 0xFFF5F7FA;
    private static final int COLOR_TEXT_MUTED = 0xFFB8C1D0;
    private static final int COLOR_OVERLAY_BG = 0xEA0C0E13;
    private static final int COLOR_OVERLAY_ROW_HOT = 0xFF1E232D;

    private final float dp;
    private final float sp;
    private final Host host;

    private List<MainActivity.Entry> dockEntries = new ArrayList<>();
    private List<MainActivity.Entry> sysEntries = new ArrayList<>();

    // Focus zones: 0 = dock, 1 = top-right system pills
    private int focusZone = 0;
    private int dockFocus = 0;
    private int sysFocus = 0;

    // Animated values
    private float[] ribbonWeight = new float[0];
    private float[] ribbonFocus = new float[0];
    private float[] tileFocus = new float[0];
    private float[] sysPillFocus = new float[0];
    private LinearGradient[] ribbonGradients = new LinearGradient[0];

    private boolean overlayOpen = false;
    private List<MainActivity.Entry> overlayEntries = new ArrayList<>();
    private int overlayIndex = 0;
    private int overlayScroll = 0;

    private static final int COLOR_RAM_DONE_FILL = 0x3816C79A;
    private static final int COLOR_RAM_DONE_RIM = 0xFF16C79A;
    private static final int COLOR_RAM_DONE_TEXT = 0xFF7AF2D2;

    private String timeStr = "00:00";
    private String dateStr = "MON 01 JAN";
    private String statusPillText = "ADGUARD \u00B7 RAM -- \u00B7 APPS";
    private String clearRamLabel = "CLEAR RAM";
    private int clearRamState = 0; // 0=idle, 1=clearing, 2=done

    private long lastFrameMs = 0L;
    private boolean animating = false;

    // Layout rects for hit-testing & drawing
    private RectF[] sysPillRects = new RectF[0];
    private final RectF dockRect = new RectF();
    private RectF[] tileRects = new RectF[0];
    private final RectF tmpRect = new RectF();

    private final Path ribbonPath = new Path();
    private final Path iconPath = new Path();

    private final Paint ribbonPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint clockPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint datePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint calloutPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint watermarkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tileTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pillTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glyphPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint monoPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Typeface sansLight = Typeface.create("sans-serif-light", Typeface.NORMAL);
    private final Typeface sansBold = Typeface.create("sans-serif", Typeface.BOLD);
    private final Typeface sansMedium = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    private final Typeface monoNormal = Typeface.create("monospace", Typeface.NORMAL);

    public PinwireView(Context context, List<MainActivity.Entry> dock, List<MainActivity.Entry> sys, Host host) {
        super(context);
        this.dp = getResources().getDisplayMetrics().density;
        this.sp = getResources().getDisplayMetrics().scaledDensity;
        this.host = host;

        setFocusable(true);
        setFocusableInTouchMode(true);
        setBackgroundColor(COLOR_BG);

        strokePaint.setStyle(Paint.Style.STROKE);
        fillPaint.setStyle(Paint.Style.FILL);
        ribbonPaint.setStyle(Paint.Style.FILL);

        clockPaint.setTypeface(sansLight);
        clockPaint.setColor(0xFFF7F9FC);
        clockPaint.setTextSize(82f * sp);
        clockPaint.setTextAlign(Paint.Align.CENTER);
        clockPaint.setLetterSpacing(-0.02f);

        datePaint.setTypeface(sansMedium);
        datePaint.setColor(0xFFD2D8E4);
        datePaint.setTextSize(13f * sp);
        datePaint.setTextAlign(Paint.Align.CENTER);
        datePaint.setLetterSpacing(0.22f);

        calloutPaint.setTypeface(monoNormal);
        calloutPaint.setColor(0xFFC2CAD8);
        calloutPaint.setTextSize(11.5f * sp);
        calloutPaint.setTextAlign(Paint.Align.CENTER);
        calloutPaint.setLetterSpacing(0.16f);

        watermarkPaint.setTypeface(sansBold);
        watermarkPaint.setTextSize(128f * sp);
        watermarkPaint.setTextAlign(Paint.Align.CENTER);
        watermarkPaint.setLetterSpacing(-0.04f);

        tileTextPaint.setTypeface(sansBold);
        tileTextPaint.setTextSize(13f * sp);
        tileTextPaint.setTextAlign(Paint.Align.CENTER);
        tileTextPaint.setLetterSpacing(0.03f);

        pillTextPaint.setTypeface(sansBold);
        pillTextPaint.setTextSize(11f * sp);
        pillTextPaint.setTextAlign(Paint.Align.CENTER);
        pillTextPaint.setLetterSpacing(0.10f);

        monoPaint.setTypeface(monoNormal);
        monoPaint.setTextSize(10.5f * sp);
        monoPaint.setLetterSpacing(0.08f);

        setEntries(dock, sys);
    }

    void setEntries(List<MainActivity.Entry> dock, List<MainActivity.Entry> sys) {
        String prevDockPkg = (dockEntries != null && dockFocus >= 0 && dockFocus < dockEntries.size())
                ? dockEntries.get(dockFocus).pkg : null;
        this.dockEntries = dock != null ? dock : new ArrayList<MainActivity.Entry>();
        this.sysEntries = sys != null ? sys : new ArrayList<MainActivity.Entry>();

        int nd = dockEntries.size();
        int ns = sysEntries.size();

        if (prevDockPkg != null) {
            for (int i = 0; i < nd; i++) {
                if (prevDockPkg.equals(dockEntries.get(i).pkg)) {
                    dockFocus = i;
                    break;
                }
            }
        }
        if (dockFocus >= nd) dockFocus = Math.max(0, nd - 1);
        if (sysFocus >= ns) sysFocus = Math.max(0, ns - 1);

        ribbonWeight = new float[nd];
        ribbonFocus = new float[nd];
        tileFocus = new float[nd];
        tileRects = new RectF[nd];
        for (int i = 0; i < nd; i++) {
            boolean hot = (focusZone == 0 && i == dockFocus);
            ribbonWeight[i] = hot ? 3.4f : 1.0f;
            ribbonFocus[i] = hot ? 1.0f : 0.0f;
            tileFocus[i] = hot ? 1.0f : 0.0f;
            tileRects[i] = new RectF();
        }

        sysPillFocus = new float[ns];
        sysPillRects = new RectF[ns];
        for (int i = 0; i < ns; i++) {
            sysPillFocus[i] = (focusZone == 1 && i == sysFocus) ? 1.0f : 0.0f;
            sysPillRects[i] = new RectF();
        }

        rebuildGradients(getHeight());
        computeLayout(getWidth(), getHeight());
        invalidate();
    }

    void setStatus(String time, String date, String statusText) {
        this.timeStr = time;
        this.dateStr = date;
        this.statusPillText = statusText;
        computeLayout(getWidth(), getHeight());
        invalidate();
    }

    void setClearRamState(String label, int state) {
        this.clearRamLabel = label;
        this.clearRamState = state;
        computeLayout(getWidth(), getHeight());
        invalidate();
    }

    boolean isOverlayOpen() {
        return overlayOpen;
    }

    void openOverlay() {
        overlayEntries = host.onLoadAllApps();
        overlayIndex = 0;
        overlayScroll = 0;
        overlayOpen = true;
        invalidate();
    }

    void closeOverlay() {
        if (overlayOpen) {
            overlayOpen = false;
            invalidate();
        }
    }

    boolean handleKeyEvent(KeyEvent event) {
        if (event.getAction() != KeyEvent.ACTION_DOWN) return false;
        int code = event.getKeyCode();

        if (overlayOpen) {
            int n = overlayEntries.size();
            if (code == KeyEvent.KEYCODE_DPAD_UP) {
                if (n > 0) {
                    overlayIndex = (overlayIndex - 1 + n) % n;
                    adjustOverlayScroll();
                    invalidate();
                }
                return true;
            } else if (code == KeyEvent.KEYCODE_DPAD_DOWN) {
                if (n > 0) {
                    overlayIndex = (overlayIndex + 1) % n;
                    adjustOverlayScroll();
                    invalidate();
                }
                return true;
            } else if (code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER
                    || code == KeyEvent.KEYCODE_NUMPAD_ENTER) {
                if (n > 0) {
                    MainActivity.Entry target = overlayEntries.get(overlayIndex);
                    closeOverlay();
                    host.onLaunchEntry(target);
                }
                return true;
            } else if (code == KeyEvent.KEYCODE_BACK || code == KeyEvent.KEYCODE_MENU
                    || code == KeyEvent.KEYCODE_ESCAPE) {
                closeOverlay();
                return true;
            }
            return true;
        }

        if (code == KeyEvent.KEYCODE_MENU) {
            openOverlay();
            return true;
        }
        if (code == KeyEvent.KEYCODE_BACK) {
            return true;
        }

        int nd = dockEntries.size();
        int ns = sysEntries.size();

        if (focusZone == 0) {
            if (code == KeyEvent.KEYCODE_DPAD_LEFT) {
                if (nd > 0) {
                    dockFocus = (dockFocus - 1 + nd) % nd;
                    kickAnim();
                }
                return true;
            } else if (code == KeyEvent.KEYCODE_DPAD_RIGHT) {
                if (nd > 0) {
                    dockFocus = (dockFocus + 1) % nd;
                    kickAnim();
                }
                return true;
            } else if (code == KeyEvent.KEYCODE_DPAD_UP) {
                if (ns > 0) {
                    focusZone = 1;
                    if (ns >= 4) {
                        sysFocus = (dockFocus <= 1) ? 1 : 2;
                    }
                    kickAnim();
                }
                return true;
            } else if (code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER
                    || code == KeyEvent.KEYCODE_NUMPAD_ENTER) {
                if (nd > 0) {
                    host.onLaunchEntry(dockEntries.get(dockFocus));
                }
                return true;
            }
        } else {
            if (code == KeyEvent.KEYCODE_DPAD_LEFT) {
                if (ns > 0) {
                    sysFocus = (sysFocus - 1 + ns) % ns;
                    kickAnim();
                }
                return true;
            } else if (code == KeyEvent.KEYCODE_DPAD_RIGHT) {
                if (ns > 0) {
                    sysFocus = (sysFocus + 1) % ns;
                    kickAnim();
                }
                return true;
            } else if (code == KeyEvent.KEYCODE_DPAD_DOWN) {
                focusZone = 0;
                kickAnim();
                return true;
            } else if (code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER
                    || code == KeyEvent.KEYCODE_NUMPAD_ENTER) {
                if (ns > 0) {
                    activateTopPill(sysFocus);
                }
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() != MotionEvent.ACTION_UP) return true;
        float x = event.getX();
        float y = event.getY();

        if (overlayOpen) {
            int visible = maxOverlayVisible();
            float top = 110f * dp;
            float rowH = 46f * dp;
            float listL = getWidth() * 0.20f;
            float listR = getWidth() * 0.80f;
            if (x < listL || x > listR) {
                closeOverlay();
                return true;
            }
            int idx = overlayScroll + (int) ((y - top) / rowH);
            if (y >= top && idx >= overlayScroll && idx < Math.min(overlayEntries.size(), overlayScroll + visible)) {
                overlayIndex = idx;
                MainActivity.Entry target = overlayEntries.get(idx);
                closeOverlay();
                host.onLaunchEntry(target);
            }
            return true;
        }

        for (int i = 0; i < sysPillRects.length; i++) {
            if (sysPillRects[i].contains(x, y)) {
                focusZone = 1;
                sysFocus = i;
                kickAnim();
                activateTopPill(i);
                return true;
            }
        }
        for (int i = 0; i < tileRects.length; i++) {
            if (tileRects[i].contains(x, y)) {
                focusZone = 0;
                dockFocus = i;
                kickAnim();
                host.onLaunchEntry(dockEntries.get(i));
                return true;
            }
        }
        return true;
    }

    private void activateTopPill(int idx) {
        if (idx < 0 || idx >= sysEntries.size()) return;
        MainActivity.Entry e = sysEntries.get(idx);
        if (e.actionKind == MainActivity.ACTION_ALL_APPS) {
            openOverlay();
        } else if (e.actionKind == MainActivity.ACTION_CLEAR_RAM) {
            host.onClearRam();
        } else {
            host.onLaunchEntry(e);
        }
    }

    private void kickAnim() {
        lastFrameMs = SystemClock.uptimeMillis();
        if (!animating) {
            animating = true;
            postInvalidateOnAnimation();
        }
    }

    private int maxOverlayVisible() {
        int h = getHeight();
        if (h <= 0) return 7;
        return Math.max(4, (int) ((h - 168f * dp) / (46f * dp)));
    }

    private void adjustOverlayScroll() {
        int visible = maxOverlayVisible();
        if (overlayIndex < overlayScroll) {
            overlayScroll = overlayIndex;
        } else if (overlayIndex >= overlayScroll + visible) {
            overlayScroll = overlayIndex - visible + 1;
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        rebuildGradients(h);
        computeLayout(w, h);
    }

    private void rebuildGradients(int h) {
        int nd = dockEntries.size();
        ribbonGradients = new LinearGradient[nd];
        if (h <= 0) return;
        for (int i = 0; i < nd; i++) {
            MainActivity.Entry e = dockEntries.get(i);
            ribbonGradients[i] = new LinearGradient(
                    0f, 0f, 0f, h,
                    new int[] { e.ribbonTopColor, blendColor(e.ribbonTopColor, COLOR_RIBBON_BOTTOM, 0.72f), COLOR_RIBBON_BOTTOM },
                    new float[] { 0f, 0.56f, 1f },
                    Shader.TileMode.CLAMP
            );
        }
    }

    private void computeLayout(int w, int h) {
        if (w <= 0 || h <= 0) return;

        // Top bar pills: [0]=Status/Apps (left), [1]=Clear RAM (next to status), [2]=Inputs & [3]=Settings (right)
        float topY = 28f * dp;
        float pillH = 32f * dp;
        float marginX = 44f * dp;
        float leftCursor = marginX;
        float rightCursor = w - marginX;

        if (sysEntries.size() > 0) {
            float statusW = monoPaint.measureText(statusPillText + "  \u25BE") + 28f * dp;
            sysPillRects[0].set(leftCursor, topY, leftCursor + statusW, topY + pillH);
            leftCursor += statusW + 10f * dp;
        }
        if (sysEntries.size() > 1) {
            float ramW = Math.max(98f * dp, pillTextPaint.measureText(clearRamLabel) + 28f * dp);
            sysPillRects[1].set(leftCursor, topY, leftCursor + ramW, topY + pillH);
        }
        for (int i = sysEntries.size() - 1; i >= 2; i--) {
            String lbl = sysEntries.get(i).title.toUpperCase(Locale.US);
            float pw = Math.max(88f * dp, pillTextPaint.measureText(lbl) + 32f * dp);
            sysPillRects[i].set(rightCursor - pw, topY, rightCursor, topY + pillH);
            rightCursor -= pw + 10f * dp;
        }

        // Bottom floating Glass Dock
        int nd = dockEntries.size();
        float tileW = 132f * dp;
        float tileH = 100f * dp;
        float tileGap = 14f * dp;
        float dockPadX = 16f * dp;
        float dockPadY = 16f * dp;
        float dockW = nd * tileW + Math.max(0, nd - 1) * tileGap + dockPadX * 2f;
        float dockH = tileH + dockPadY * 2f;
        float dockLeft = (w - dockW) * 0.5f;
        float dockBottom = h - 38f * dp;
        float dockTop = dockBottom - dockH;
        dockRect.set(dockLeft, dockTop, dockLeft + dockW, dockBottom);

        float tx = dockLeft + dockPadX;
        for (int i = 0; i < nd; i++) {
            tileRects[i].set(tx, dockTop + dockPadY, tx + tileW, dockTop + dockPadY + tileH);
            tx += tileW + tileGap;
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        stepAnimation();

        drawKineticRibbons(canvas, w, h);
        drawTopBar(canvas);
        drawCenterClockAndCallout(canvas, w, h);
        drawGlassDock(canvas);

        if (overlayOpen) {
            drawOverlay(canvas, w, h);
        }
    }

    private void stepAnimation() {
        if (!animating) return;
        long now = SystemClock.uptimeMillis();
        float dt = Math.min(50f, Math.max(1f, now - lastFrameMs));
        lastFrameMs = now;
        float ease = 1f - (float) Math.exp(-dt / 48f);
        boolean moving = false;

        for (int i = 0; i < dockEntries.size(); i++) {
            boolean hot = (focusZone == 0 && i == dockFocus);
            float tW = hot ? 3.4f : 1.0f;
            float tF = hot ? 1.0f : 0.0f;
            ribbonWeight[i] = approach(ribbonWeight[i], tW, ease);
            ribbonFocus[i] = approach(ribbonFocus[i], tF, ease);
            tileFocus[i] = approach(tileFocus[i], tF, ease);
            if (Math.abs(ribbonWeight[i] - tW) > 0.015f
                    || Math.abs(ribbonFocus[i] - tF) > 0.015f
                    || Math.abs(tileFocus[i] - tF) > 0.015f) {
                moving = true;
            } else {
                ribbonWeight[i] = tW;
                ribbonFocus[i] = tF;
                tileFocus[i] = tF;
            }
        }

        for (int i = 0; i < sysEntries.size(); i++) {
            float tS = (focusZone == 1 && i == sysFocus) ? 1.0f : 0.0f;
            sysPillFocus[i] = approach(sysPillFocus[i], tS, ease);
            if (Math.abs(sysPillFocus[i] - tS) > 0.015f) {
                moving = true;
            } else {
                sysPillFocus[i] = tS;
            }
        }

        if (moving) {
            postInvalidateOnAnimation();
        } else {
            animating = false;
        }
    }

    private static float approach(float cur, float target, float factor) {
        return cur + (target - cur) * Math.min(1f, factor);
    }

    private void drawKineticRibbons(Canvas canvas, int w, int h) {
        int nd = dockEntries.size();
        if (nd == 0) return;

        float totalW = 0f;
        for (int i = 0; i < nd; i++) totalW += ribbonWeight[i];
        if (totalW <= 0f) totalW = nd;

        float skewDx = 92f * dp;
        float halfSkew = skewDx * 0.5f;

        float cursor = 0f;
        for (int i = 0; i < nd; i++) {
            MainActivity.Entry e = dockEntries.get(i);
            float sliceW = (ribbonWeight[i] / totalW) * w;
            float leftMid = cursor;
            float rightMid = cursor + sliceW;
            cursor = rightMid;

            float tl = (i == 0) ? -skewDx * 1.6f : leftMid + halfSkew;
            float tr = (i == nd - 1) ? w + skewDx * 1.6f : rightMid + halfSkew;
            float br = (i == nd - 1) ? w + skewDx * 1.6f : rightMid - halfSkew;
            float bl = (i == 0) ? -skewDx * 1.6f : leftMid - halfSkew;

            ribbonPath.reset();
            ribbonPath.moveTo(tl, 0f);
            ribbonPath.lineTo(tr, 0f);
            ribbonPath.lineTo(br, h);
            ribbonPath.lineTo(bl, h);
            ribbonPath.close();

            float f = ribbonFocus[i];
            int cold = COLOR_RIBBON_COLD[i % COLOR_RIBBON_COLD.length];
            ribbonPaint.setAlpha(255);
            if (f < 0.02f) {
                // Single-pass opaque matte slate ribbon
                ribbonPaint.setShader(null);
                ribbonPaint.setColor(cold);
            } else if (f >= 0.98f && i < ribbonGradients.length && ribbonGradients[i] != null) {
                // Single-pass opaque brand gradient on settled active ribbon
                ribbonPaint.setShader(ribbonGradients[i]);
            } else {
                // Single-pass opaque interpolated fill during brief transition (no double overdraw)
                int midBrand = blendColor(e.ribbonTopColor, COLOR_RIBBON_BOTTOM, 0.35f);
                ribbonPaint.setShader(null);
                ribbonPaint.setColor(blendColor(cold, midBrand, f));
            }
            canvas.drawPath(ribbonPath, ribbonPaint);

            // Clean diagonal seam divider (replaces full-screen background drawColor)
            if (i > 0) {
                strokePaint.setColor(COLOR_BG);
                strokePaint.setStrokeWidth(4f * dp);
                canvas.drawLine(tl, 0f, bl, h, strokePaint);
            }

            // Active ribbon watermark (zero clipPath!) + crisp diagonal accent edges
            if (f > 0.25f) {
                float wmAlpha = 0.075f * ((f - 0.25f) / 0.75f);
                watermarkPaint.setColor(Color.argb((int) (255f * wmAlpha), 255, 255, 255));
                canvas.drawText(e.index, (leftMid + rightMid) * 0.5f, h * 0.62f, watermarkPaint);
            }
            if (f > 0.04f) {
                if (i > 0) {
                    strokePaint.setColor(Color.argb((int) (210f * f),
                            Color.red(e.accentColor), Color.green(e.accentColor), Color.blue(e.accentColor)));
                    strokePaint.setStrokeWidth(1.6f * dp);
                    canvas.drawLine(tl, 0f, bl, h, strokePaint);
                }
                if (i < nd - 1) {
                    strokePaint.setColor(Color.argb((int) (130f * f),
                            Color.red(e.accentColor), Color.green(e.accentColor), Color.blue(e.accentColor)));
                    strokePaint.setStrokeWidth(1.1f * dp);
                    canvas.drawLine(tr, 0f, br, h, strokePaint);
                }
            }
        }
    }

    private void drawTopBar(Canvas canvas) {
        float r = 16f * dp;

        for (int i = 0; i < sysEntries.size(); i++) {
            MainActivity.Entry e = sysEntries.get(i);
            RectF rect = sysPillRects[i];
            float f = sysPillFocus[i];
            float scale = 1f + 0.055f * f;

            canvas.save();
            canvas.scale(scale, scale, rect.centerX(), rect.centerY());

            if (e.actionKind == MainActivity.ACTION_ALL_APPS) {
                fillPaint.setColor(blendColor(COLOR_PILL_FILL, COLOR_PILL_HOT_FILL, f));
                canvas.drawRoundRect(rect, r, r, fillPaint);
                strokePaint.setColor(blendColor(COLOR_PILL_RIM, COLOR_PILL_HOT_FILL, f));
                strokePaint.setStrokeWidth((1f + 0.5f * f) * dp);
                canvas.drawRoundRect(rect, r, r, strokePaint);

                monoPaint.setColor(blendColor(0xFFD5DCE8, COLOR_PILL_HOT_TEXT, f));
                monoPaint.setTextSize(10.5f * sp);
                monoPaint.setTextAlign(Paint.Align.CENTER);
                float sBase = rect.centerY() - (monoPaint.ascent() + monoPaint.descent()) * 0.5f;
                canvas.drawText(statusPillText + "  \u25BE", rect.centerX(), sBase, monoPaint);
                monoPaint.setTextAlign(Paint.Align.LEFT);
            } else if (e.actionKind == MainActivity.ACTION_CLEAR_RAM) {
                int baseFill = (clearRamState == 2) ? COLOR_RAM_DONE_FILL : COLOR_PILL_FILL;
                int baseRim = (clearRamState == 2) ? COLOR_RAM_DONE_RIM : COLOR_PILL_RIM;
                int baseTxt = (clearRamState == 2) ? COLOR_RAM_DONE_TEXT : 0xFFE2E7F0;
                int hotFill = (clearRamState == 2) ? 0xFF16C79A : COLOR_PILL_HOT_FILL;
                int hotTxt = (clearRamState == 2) ? 0xFF061612 : COLOR_PILL_HOT_TEXT;

                fillPaint.setColor(blendColor(baseFill, hotFill, f));
                canvas.drawRoundRect(rect, r, r, fillPaint);
                strokePaint.setColor(blendColor(baseRim, hotFill, f));
                strokePaint.setStrokeWidth((1f + 0.5f * f) * dp);
                canvas.drawRoundRect(rect, r, r, strokePaint);

                pillTextPaint.setColor(blendColor(baseTxt, hotTxt, f));
                float pBase = rect.centerY() - (pillTextPaint.ascent() + pillTextPaint.descent()) * 0.5f;
                canvas.drawText(clearRamLabel, rect.centerX(), pBase, pillTextPaint);
            } else {
                fillPaint.setColor(blendColor(COLOR_PILL_FILL, COLOR_PILL_HOT_FILL, f));
                canvas.drawRoundRect(rect, r, r, fillPaint);
                strokePaint.setColor(blendColor(COLOR_PILL_RIM, COLOR_PILL_HOT_FILL, f));
                strokePaint.setStrokeWidth((1f + 0.5f * f) * dp);
                canvas.drawRoundRect(rect, r, r, strokePaint);

                pillTextPaint.setColor(blendColor(0xFFE2E7F0, COLOR_PILL_HOT_TEXT, f));
                float pBase = rect.centerY() - (pillTextPaint.ascent() + pillTextPaint.descent()) * 0.5f;
                canvas.drawText(e.title.toUpperCase(Locale.US), rect.centerX(), pBase, pillTextPaint);
            }

            canvas.restore();
        }
    }

    private void drawCenterClockAndCallout(Canvas canvas, int w, int h) {
        float cx = w * 0.5f;
        float clockBase = h * 0.365f;
        float dx = 1.5f * dp;
        float dy = 2.0f * dp;

        // Crisp zero-blur 1-pass drop offset shadow (replaces expensive Gaussian shadowLayer)
        clockPaint.setColor(0x55000000);
        canvas.drawText(timeStr, cx + dx, clockBase + dy, clockPaint);
        clockPaint.setColor(0xFFF7F9FC);
        canvas.drawText(timeStr, cx, clockBase, clockPaint);

        datePaint.setColor(0x4D000000);
        canvas.drawText(dateStr, cx + 1f * dp, clockBase + 30f * dp + 1.5f * dp, datePaint);
        datePaint.setColor(0xFFD2D8E4);
        canvas.drawText(dateStr, cx, clockBase + 30f * dp, datePaint);

        MainActivity.Entry active = null;
        if (focusZone == 0 && dockFocus >= 0 && dockFocus < dockEntries.size()) {
            active = dockEntries.get(dockFocus);
        } else if (focusZone == 1 && sysFocus >= 0 && sysFocus < sysEntries.size()) {
            active = sysEntries.get(sysFocus);
        }
        if (active != null) {
            String line = active.title.toUpperCase(Locale.US) + "  \u00B7  " + active.subtitle;
            float calloutY = dockRect.top - 22f * dp;
            calloutPaint.setColor(0xFFD0D8E6);
            canvas.drawText(line, cx, calloutY, calloutPaint);
        }
    }

    private void drawGlassDock(Canvas canvas) {
        float dockR = 22f * dp;

        // Dock dark frosted container + crisp rim
        fillPaint.setColor(COLOR_DOCK_BASE);
        canvas.drawRoundRect(dockRect, dockR, dockR, fillPaint);
        fillPaint.setColor(COLOR_DOCK_SHEEN);
        canvas.drawRoundRect(dockRect, dockR, dockR, fillPaint);
        strokePaint.setColor(COLOR_DOCK_RIM);
        strokePaint.setStrokeWidth(1f * dp);
        canvas.drawRoundRect(dockRect, dockR, dockR, strokePaint);

        float tileR = 15f * dp;
        float iconSize = 44f * dp;
        float iconR = 11f * dp;

        for (int i = 0; i < dockEntries.size(); i++) {
            MainActivity.Entry e = dockEntries.get(i);
            RectF baseRect = tileRects[i];
            float f = tileFocus[i];
            float lift = -6f * dp * f;
            float scale = 1f + 0.055f * f;

            canvas.save();
            canvas.translate(0f, lift);
            canvas.scale(scale, scale, baseRect.centerX(), baseRect.centerY());

            // Tile glass fill & focus border
            fillPaint.setColor(blendColor(COLOR_TILE_COLD, COLOR_TILE_HOT, f));
            canvas.drawRoundRect(baseRect, tileR, tileR, fillPaint);

            strokePaint.setColor(blendColor(0x18FFFFFF, COLOR_TILE_RIM_HOT, f));
            strokePaint.setStrokeWidth((1f + 0.8f * f) * dp);
            canvas.drawRoundRect(baseRect, tileR, tileR, strokePaint);

            // Bottom accent bar inside focused tile
            if (f > 0.04f) {
                fillPaint.setColor(Color.argb((int) (240f * f),
                        Color.red(e.accentColor), Color.green(e.accentColor), Color.blue(e.accentColor)));
                float barW = 46f * dp * f;
                float barH = 2.6f * dp;
                float bx = baseRect.centerX() - barW * 0.5f;
                float by = baseRect.bottom - 5.5f * dp;
                tmpRect.set(bx, by, bx + barW, by + barH);
                canvas.drawRoundRect(tmpRect, barH, barH, fillPaint);
            }

            // Icon rounded square
            float ix = baseRect.centerX() - iconSize * 0.5f;
            float iy = baseRect.top + 15f * dp;
            tmpRect.set(ix, iy, ix + iconSize, iy + iconSize);
            fillPaint.setColor(e.accentColor);
            canvas.drawRoundRect(tmpRect, iconR, iconR, fillPaint);
            drawBrandGlyph(canvas, e.iconKind, tmpRect);

            // App title (use iy + iconSize, NOT tmpRect.bottom, since drawBrandGlyph mutates tmpRect)
            tileTextPaint.setColor(blendColor(0xFFD5DCE8, COLOR_TEXT_LIGHT, f));
            float tBase = iy + iconSize + 24f * dp;
            canvas.drawText(e.title, baseRect.centerX(), tBase, tileTextPaint);

            canvas.restore();
        }
    }

    private void drawBrandGlyph(Canvas canvas, int kind, RectF box) {
        float cx = box.centerX();
        float cy = box.centerY();
        float s = box.width() * 0.25f;

        if (kind == MainActivity.ICON_NETFLIX) {
            glyphPaint.setStyle(Paint.Style.FILL);
            glyphPaint.setColor(Color.WHITE);
            glyphPaint.setTypeface(sansBold);
            glyphPaint.setTextAlign(Paint.Align.CENTER);
            glyphPaint.setTextSize(box.height() * 0.62f);
            float base = cy - (glyphPaint.ascent() + glyphPaint.descent()) * 0.5f;
            canvas.drawText("N", cx, base, glyphPaint);
        } else if (kind == MainActivity.ICON_YOUTUBE) {
            iconPath.reset();
            iconPath.moveTo(cx - s * 0.72f, cy - s * 0.92f);
            iconPath.lineTo(cx + s * 1.0f, cy);
            iconPath.lineTo(cx - s * 0.72f, cy + s * 0.92f);
            iconPath.close();
            glyphPaint.setStyle(Paint.Style.FILL);
            glyphPaint.setColor(Color.WHITE);
            canvas.drawPath(iconPath, glyphPaint);
        } else if (kind == MainActivity.ICON_BRAVE) {
            iconPath.reset();
            iconPath.moveTo(cx, cy - s * 1.05f);
            iconPath.lineTo(cx + s * 0.9f, cy - s * 0.68f);
            iconPath.lineTo(cx + s * 0.74f, cy + s * 0.28f);
            iconPath.lineTo(cx, cy + s * 1.08f);
            iconPath.lineTo(cx - s * 0.74f, cy + s * 0.28f);
            iconPath.lineTo(cx - s * 0.9f, cy - s * 0.68f);
            iconPath.close();
            glyphPaint.setStyle(Paint.Style.STROKE);
            glyphPaint.setStrokeWidth(2.4f * dp);
            glyphPaint.setStrokeJoin(Paint.Join.ROUND);
            glyphPaint.setColor(Color.WHITE);
            canvas.drawPath(iconPath, glyphPaint);
        } else if (kind == MainActivity.ICON_LIVETV) {
            glyphPaint.setStyle(Paint.Style.STROKE);
            glyphPaint.setStrokeWidth(2.2f * dp);
            glyphPaint.setStrokeCap(Paint.Cap.ROUND);
            glyphPaint.setStrokeJoin(Paint.Join.ROUND);
            glyphPaint.setColor(Color.WHITE);
            tmpRect.set(cx - s * 1.0f, cy - s * 0.42f, cx + s * 1.0f, cy + s * 0.95f);
            canvas.drawRoundRect(tmpRect, 3f * dp, 3f * dp, glyphPaint);
            canvas.drawLine(cx - s * 0.52f, cy - s * 0.95f, cx, cy - s * 0.42f, glyphPaint);
            canvas.drawLine(cx + s * 0.52f, cy - s * 0.95f, cx, cy - s * 0.42f, glyphPaint);
        }
    }

    private void drawOverlay(Canvas canvas, int w, int h) {
        fillPaint.setColor(COLOR_OVERLAY_BG);
        canvas.drawRect(0f, 0f, w, h, fillPaint);

        float listL = w * 0.20f;
        float listR = w * 0.80f;

        pillTextPaint.setTextAlign(Paint.Align.LEFT);
        pillTextPaint.setTextSize(22f * sp);
        pillTextPaint.setColor(COLOR_TEXT_LIGHT);
        canvas.drawText("ALL APPS", listL, 74f * dp, pillTextPaint);

        monoPaint.setColor(COLOR_TEXT_MUTED);
        monoPaint.setTextSize(11f * sp);
        monoPaint.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText(overlayEntries.size() + " INSTALLED  \u00B7  BACK TO CLOSE", listR, 74f * dp, monoPaint);
        monoPaint.setTextAlign(Paint.Align.LEFT);

        strokePaint.setColor(0x28FFFFFF);
        strokePaint.setStrokeWidth(1f * dp);
        canvas.drawLine(listL, 92f * dp, listR, 92f * dp, strokePaint);

        int visible = maxOverlayVisible();
        float top = 110f * dp;
        float rowH = 46f * dp;
        int end = Math.min(overlayEntries.size(), overlayScroll + visible);

        for (int i = overlayScroll; i < end; i++) {
            MainActivity.Entry e = overlayEntries.get(i);
            int slot = i - overlayScroll;
            float ry = top + slot * rowH;
            boolean focus = (i == overlayIndex);

            tmpRect.set(listL, ry + 3f * dp, listR, ry + rowH - 3f * dp);
            if (focus) {
                fillPaint.setColor(COLOR_OVERLAY_ROW_HOT);
                canvas.drawRoundRect(tmpRect, 10f * dp, 10f * dp, fillPaint);
                strokePaint.setColor(0x88FFFFFF);
                strokePaint.setStrokeWidth(1.2f * dp);
                canvas.drawRoundRect(tmpRect, 10f * dp, 10f * dp, strokePaint);
            }

            monoPaint.setColor(focus ? 0xFFFB542B : 0xFF7B8392);
            monoPaint.setTextSize(11f * sp);
            float base = tmpRect.centerY() - (monoPaint.ascent() + monoPaint.descent()) * 0.5f;
            canvas.drawText(e.index, listL + 18f * dp, base, monoPaint);

            tileTextPaint.setTextAlign(Paint.Align.LEFT);
            tileTextPaint.setTextSize(14f * sp);
            tileTextPaint.setColor(focus ? COLOR_TEXT_LIGHT : COLOR_TEXT_MUTED);
            float tBase = tmpRect.centerY() - (tileTextPaint.ascent() + tileTextPaint.descent()) * 0.5f;
            canvas.drawText(e.title, listL + 60f * dp, tBase, tileTextPaint);
            tileTextPaint.setTextAlign(Paint.Align.CENTER);

            if (focus) {
                monoPaint.setTextAlign(Paint.Align.RIGHT);
                monoPaint.setColor(0xFFF5F7FA);
                canvas.drawText("OPEN \u25B8", listR - 18f * dp, base, monoPaint);
                monoPaint.setTextAlign(Paint.Align.LEFT);
            }
        }

        // Restore pillTextPaint defaults
        pillTextPaint.setTextSize(11f * sp);
        pillTextPaint.setTextAlign(Paint.Align.CENTER);
    }

    private static int blendColor(int c0, int c1, float t) {
        float inv = 1f - t;
        int a = (int) (Color.alpha(c0) * inv + Color.alpha(c1) * t);
        int r = (int) (Color.red(c0) * inv + Color.red(c1) * t);
        int g = (int) (Color.green(c0) * inv + Color.green(c1) * t);
        int b = (int) (Color.blue(c0) * inv + Color.blue(c1) * t);
        return Color.argb(a, r, g, b);
    }
}
